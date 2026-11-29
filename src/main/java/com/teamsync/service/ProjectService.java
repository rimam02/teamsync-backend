package com.teamsync.service;

import com.teamsync.dto.ProjectDto.*;
import com.teamsync.entity.*;
import com.teamsync.exception.BadRequestException;
import com.teamsync.exception.ConflictException;
import com.teamsync.exception.ResourceNotFoundException;
import com.teamsync.repository.*;
import com.teamsync.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final EvidenceRepository evidenceRepository;
    private final AccessControlService accessControlService;
    private final ActivityNotificationService activityNotificationService;
    private final SecurityUtil securityUtil;

    public ProjectService(
            ProjectRepository projectRepository,
            MembershipRepository membershipRepository,
            UserRepository userRepository,
            TaskRepository taskRepository,
            EvidenceRepository evidenceRepository,
            AccessControlService accessControlService,
            ActivityNotificationService activityNotificationService,
            SecurityUtil securityUtil) {
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.evidenceRepository = evidenceRepository;
        this.accessControlService = accessControlService;
        this.activityNotificationService = activityNotificationService;
        this.securityUtil = securityUtil;
    }

    @Transactional
    public ProjectResponse createProject(ProjectRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        validateProjectDates(req.getStartDate(), req.getDueDate());

        Project project = new Project();
        project.setOwner(currentUser);
        project.setTitle(req.getTitle().trim());
        project.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        project.setStartDate(req.getStartDate());
        project.setDueDate(req.getDueDate());
        project.setStatus(req.getStatus() != null ? req.getStatus() : ProjectStatus.ACTIVE);

        Project saved = projectRepository.save(project);

        Membership ownerMembership = new Membership();
        ownerMembership.setProject(saved);
        ownerMembership.setUser(currentUser);
        ownerMembership.setRole(ProjectRole.PROJECT_OWNER);
        ownerMembership.setMemberStatus(MemberStatus.ACTIVE);
        membershipRepository.save(ownerMembership);

        activityNotificationService.recordActivity(
                currentUser,
                saved,
                null,
                "PROJECT_CREATED",
                currentUser.getFullName() + " created project \"" + saved.getTitle() + "\""
        );

        return toProjectResponse(saved, ProjectRole.PROJECT_OWNER);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getMyProjects(boolean includeArchived) {
        User currentUser = securityUtil.getCurrentUser();
        List<Project> projects = projectRepository.findAllActiveMemberProjects(currentUser.getUserId());
        return projects.stream()
                .filter(p -> includeArchived || p.getStatus() != ProjectStatus.ARCHIVED)
                .map(p -> {
                    Membership m = membershipRepository.findByProjectProjectIdAndUserUserIdAndMemberStatus(
                            p.getProjectId(), currentUser.getUserId(), MemberStatus.ACTIVE).orElse(null);
                    ProjectRole role = m != null ? m.getRole() : ProjectRole.TEAM_MEMBER;
                    return toProjectResponse(p, role);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long projectId) {
        User currentUser = securityUtil.getCurrentUser();
        Membership membership = accessControlService.requireActiveMembership(projectId, currentUser.getUserId());
        return toProjectResponse(membership.getProject(), membership.getRole());
    }

    @Transactional
    public ProjectResponse updateProject(Long projectId, ProjectRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Membership membership = accessControlService.requireOwner(projectId, currentUser.getUserId());
        validateProjectDates(req.getStartDate(), req.getDueDate());

        Project project = membership.getProject();
        project.setTitle(req.getTitle().trim());
        project.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        project.setStartDate(req.getStartDate());
        project.setDueDate(req.getDueDate());
        if (req.getStatus() != null) {
            project.setStatus(req.getStatus());
        }

        Project saved = projectRepository.save(project);
        activityNotificationService.recordActivity(
                currentUser,
                saved,
                null,
                "PROJECT_UPDATED",
                currentUser.getFullName() + " updated project details" +
                        (req.getStatus() == ProjectStatus.ARCHIVED ? " (Archived)" : "")
        );

        return toProjectResponse(saved, membership.getRole());
    }

    @Transactional
    public void deleteProject(Long projectId) {
        User currentUser = securityUtil.getCurrentUser();
        Membership membership = accessControlService.requireOwner(projectId, currentUser.getUserId());
        Project project = membership.getProject();
        projectRepository.delete(project);
    }

    @Transactional
    public MembershipResponse addMember(Long projectId, AddMemberRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Membership ownerMembership = accessControlService.requireOwner(projectId, currentUser.getUserId());
        Project project = ownerMembership.getProject();

        User targetUser;
        if (req.getUserId() != null) {
            targetUser = userRepository.findById(req.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + req.getUserId()));
        } else if (req.getEmail() != null && !req.getEmail().trim().isEmpty()) {
            targetUser = userRepository.findByEmailIgnoreCase(req.getEmail().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("No registered user found with email: " + req.getEmail().trim()));
        } else {
            throw new BadRequestException("Provide either userId or email to add a team member");
        }

        Optional<Membership> existingOpt = membershipRepository.findByProjectProjectIdAndUserUserId(
                projectId, targetUser.getUserId());
        Membership saved;
        if (existingOpt.isPresent()) {
            Membership existing = existingOpt.get();
            if (existing.getMemberStatus() == MemberStatus.ACTIVE) {
                throw new ConflictException(targetUser.getFullName() + " is already an active member of this project");
            }
            existing.setMemberStatus(MemberStatus.ACTIVE);
            existing.setRole(req.getRole() != null ? req.getRole() : ProjectRole.TEAM_MEMBER);
            saved = membershipRepository.save(existing);
        } else {
            Membership m = new Membership();
            m.setProject(project);
            m.setUser(targetUser);
            m.setRole(req.getRole() != null ? req.getRole() : ProjectRole.TEAM_MEMBER);
            m.setMemberStatus(MemberStatus.ACTIVE);
            saved = membershipRepository.save(m);
        }

        activityNotificationService.recordActivity(
                currentUser,
                project,
                null,
                "MEMBER_ADDED",
                currentUser.getFullName() + " added " + targetUser.getFullName() + " as " + saved.getRole()
        );

        activityNotificationService.sendNotification(
                targetUser,
                project,
                null,
                "MEMBER_ADDED",
                "You were added to project \"" + project.getTitle() + "\" as " + formatRole(saved.getRole()) + "."
        );

        return toMembershipResponse(saved, projectId);
    }

    @Transactional(readOnly = true)
    public List<MembershipResponse> getMembers(Long projectId) {
        User currentUser = securityUtil.getCurrentUser();
        accessControlService.requireActiveMembership(projectId, currentUser.getUserId());
        return membershipRepository.findByProjectProjectIdAndMemberStatusOrderByJoinedAtAsc(projectId, MemberStatus.ACTIVE)
                .stream()
                .map(m -> toMembershipResponse(m, projectId))
                .toList();
    }

    @Transactional
    public MembershipResponse updateMemberRole(Long projectId, Long userId, UpdateMemberRoleRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Membership ownerMembership = accessControlService.requireOwner(projectId, currentUser.getUserId());
        Project project = ownerMembership.getProject();

        if (project.getOwner().getUserId().equals(userId) && req.getRole() != ProjectRole.PROJECT_OWNER) {
            throw new BadRequestException("Cannot change the role of the primary Project Owner");
        }

        Membership target = membershipRepository.findByProjectProjectIdAndUserUserIdAndMemberStatus(
                        projectId, userId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active project member not found"));

        target.setRole(req.getRole());
        Membership saved = membershipRepository.save(target);

        activityNotificationService.recordActivity(
                currentUser,
                project,
                null,
                "MEMBER_ROLE_CHANGED",
                currentUser.getFullName() + " changed " + target.getUser().getFullName() + "'s role to " + req.getRole()
        );

        return toMembershipResponse(saved, projectId);
    }

    @Transactional
    public void removeMember(Long projectId, Long userId) {
        User currentUser = securityUtil.getCurrentUser();
        Membership ownerMembership = accessControlService.requireOwner(projectId, currentUser.getUserId());
        Project project = ownerMembership.getProject();

        if (project.getOwner().getUserId().equals(userId)) {
            throw new BadRequestException("Cannot remove the primary Project Owner from the project");
        }

        Membership target = membershipRepository.findByProjectProjectIdAndUserUserIdAndMemberStatus(
                        projectId, userId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active project member not found"));

        target.setMemberStatus(MemberStatus.REMOVED);
        membershipRepository.save(target);

        // Unassign open tasks from the removed member so tasks do not remain assigned to a non-member
        List<Task> projectTasks = taskRepository.findByProjectProjectIdOrderByDueDateAscCreatedAtDesc(projectId);
        for (Task task : projectTasks) {
            if (task.getAssignee() != null
                    && task.getAssignee().getUserId().equals(userId)
                    && !task.getStatus().isTerminal()) {
                task.setAssignee(null);
                if (task.getStatus() == TaskStatus.ASSIGNED) {
                    task.setStatus(TaskStatus.TO_DO);
                }
                taskRepository.save(task);
            }
        }

        activityNotificationService.recordActivity(
                currentUser,
                project,
                null,
                "MEMBER_REMOVED",
                currentUser.getFullName() + " removed " + target.getUser().getFullName() + " from the project"
        );
    }

    public ProjectResponse toProjectResponse(Project project, ProjectRole currentUserRole) {
        List<Task> tasks = taskRepository.findByProjectProjectIdOrderByDueDateAscCreatedAtDesc(project.getProjectId());
        int memberCount = membershipRepository.findByProjectProjectIdAndMemberStatusOrderByJoinedAtAsc(
                project.getProjectId(), MemberStatus.ACTIVE).size();

        LocalDate today = LocalDate.now();
        long total = tasks.stream().filter(t -> t.getStatus() != TaskStatus.CANCELLED).count();
        long completed = tasks.stream().filter(t -> t.getStatus().isCompleted()).count();
        long pending = Math.max(0, total - completed);
        long overdue = tasks.stream()
                .filter(t -> !t.getStatus().isTerminal() && !t.getStatus().isCompleted()
                        && t.getDueDate() != null && t.getDueDate().isBefore(today))
                .count();
        int progress = total == 0 ? 0 : (int) Math.round((completed * 100.0) / total);

        ProjectResponse res = new ProjectResponse();
        res.setProjectId(project.getProjectId());
        res.setTitle(project.getTitle());
        res.setDescription(project.getDescription());
        res.setStartDate(project.getStartDate());
        res.setDueDate(project.getDueDate());
        res.setStatus(project.getStatus());
        res.setOwnerId(project.getOwner().getUserId());
        res.setOwnerName(project.getOwner().getFullName());
        res.setOwnerEmail(project.getOwner().getEmail());
        res.setCurrentUserRole(currentUserRole);
        res.setMemberCount(memberCount);
        res.setTotalTasks(total);
        res.setCompletedTasks(completed);
        res.setPendingTasks(pending);
        res.setOverdueTasks(overdue);
        res.setProgressPercent(progress);
        res.setCreatedAt(project.getCreatedAt());
        return res;
    }

    private MembershipResponse toMembershipResponse(Membership m, Long projectId) {
        User u = m.getUser();
        List<Task> projectTasks = taskRepository.findByProjectProjectIdOrderByDueDateAscCreatedAtDesc(projectId);
        long assignedCount = projectTasks.stream()
                .filter(t -> t.getAssignee() != null && t.getAssignee().getUserId().equals(u.getUserId()))
                .count();
        long completedCount = projectTasks.stream()
                .filter(t -> t.getAssignee() != null && t.getAssignee().getUserId().equals(u.getUserId())
                        && t.getStatus().isCompleted())
                .count();
        long evidenceCount = evidenceRepository.countBySubmitterUserIdAndTaskProjectProjectId(u.getUserId(), projectId);

        MembershipResponse res = new MembershipResponse();
        res.setMembershipId(m.getMembershipId());
        res.setProjectId(projectId);
        res.setUserId(u.getUserId());
        res.setFullName(u.getFullName());
        res.setEmail(u.getEmail());
        res.setCourse(u.getCourse());
        res.setSemester(u.getSemester());
        res.setDepartment(u.getDepartment());
        res.setRole(m.getRole());
        res.setMemberStatus(m.getMemberStatus());
        res.setJoinedAt(m.getJoinedAt());
        res.setAssignedTaskCount(assignedCount);
        res.setCompletedTaskCount(completedCount);
        res.setEvidenceCount(evidenceCount);
        return res;
    }

    private void validateProjectDates(LocalDate start, LocalDate due) {
        if (start != null && due != null && due.isBefore(start)) {
            throw new BadRequestException("Project due date cannot be earlier than start date");
        }
    }

    private String formatRole(ProjectRole role) {
        return switch (role) {
            case PROJECT_OWNER -> "Project Owner";
            case REVIEWER -> "Reviewer";
            case TEAM_MEMBER -> "Team Member";
        };
    }
}
