package com.teamsync.service;

import com.teamsync.dto.TaskDto.*;
import com.teamsync.entity.*;
import com.teamsync.exception.BadRequestException;
import com.teamsync.exception.ForbiddenException;
import com.teamsync.exception.ResourceNotFoundException;
import com.teamsync.repository.*;
import com.teamsync.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class TaskService {

    private static final Map<TaskStatus, Set<TaskStatus>> VALID_TRANSITIONS = new EnumMap<>(TaskStatus.class);

    static {
        VALID_TRANSITIONS.put(TaskStatus.TO_DO, EnumSet.of(
                TaskStatus.ASSIGNED, TaskStatus.IN_PROGRESS, TaskStatus.SUBMITTED_FOR_REVIEW, TaskStatus.CANCELLED));
        VALID_TRANSITIONS.put(TaskStatus.ASSIGNED, EnumSet.of(
                TaskStatus.TO_DO, TaskStatus.IN_PROGRESS, TaskStatus.SUBMITTED_FOR_REVIEW, TaskStatus.CANCELLED));
        VALID_TRANSITIONS.put(TaskStatus.IN_PROGRESS, EnumSet.of(
                TaskStatus.TO_DO, TaskStatus.ASSIGNED, TaskStatus.SUBMITTED_FOR_REVIEW, TaskStatus.CANCELLED));
        VALID_TRANSITIONS.put(TaskStatus.SUBMITTED_FOR_REVIEW, EnumSet.of(
                TaskStatus.IN_PROGRESS, TaskStatus.UNDER_REVIEW, TaskStatus.REVISION_REQUESTED, TaskStatus.APPROVED, TaskStatus.DONE));
        VALID_TRANSITIONS.put(TaskStatus.UNDER_REVIEW, EnumSet.of(
                TaskStatus.REVISION_REQUESTED, TaskStatus.APPROVED, TaskStatus.DONE));
        VALID_TRANSITIONS.put(TaskStatus.REVISION_REQUESTED, EnumSet.of(
                TaskStatus.IN_PROGRESS, TaskStatus.SUBMITTED_FOR_REVIEW, TaskStatus.CANCELLED));
        VALID_TRANSITIONS.put(TaskStatus.APPROVED, EnumSet.of(
                TaskStatus.DONE, TaskStatus.REVISION_REQUESTED));
        VALID_TRANSITIONS.put(TaskStatus.DONE, EnumSet.of(
                TaskStatus.IN_PROGRESS));
        VALID_TRANSITIONS.put(TaskStatus.CANCELLED, EnumSet.of(
                TaskStatus.TO_DO, TaskStatus.ASSIGNED));
    }

    private final TaskRepository taskRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final EvidenceRepository evidenceRepository;
    private final ReviewRepository reviewRepository;
    private final ActivityHistoryRepository activityHistoryRepository;
    private final AccessControlService accessControlService;
    private final ActivityNotificationService activityNotificationService;
    private final SecurityUtil securityUtil;

    public TaskService(
            TaskRepository taskRepository,
            MembershipRepository membershipRepository,
            UserRepository userRepository,
            EvidenceRepository evidenceRepository,
            ReviewRepository reviewRepository,
            ActivityHistoryRepository activityHistoryRepository,
            AccessControlService accessControlService,
            ActivityNotificationService activityNotificationService,
            SecurityUtil securityUtil) {
        this.taskRepository = taskRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.evidenceRepository = evidenceRepository;
        this.reviewRepository = reviewRepository;
        this.activityHistoryRepository = activityHistoryRepository;
        this.accessControlService = accessControlService;
        this.activityNotificationService = activityNotificationService;
        this.securityUtil = securityUtil;
    }

    @Transactional
    public TaskResponse createTask(TaskRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Membership actorMembership = accessControlService.requireReviewerOrOwner(
                req.getProjectId(), currentUser.getUserId());
        Project project = actorMembership.getProject();

        User assignee = resolveAndValidateAssignee(project.getProjectId(), req.getAssigneeId());

        Task task = new Task();
        task.setProject(project);
        task.setAssignee(assignee);
        task.setTitle(req.getTitle().trim());
        task.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        task.setPriority(req.getPriority() != null ? req.getPriority() : TaskPriority.MEDIUM);
        task.setDueDate(req.getDueDate());

        if (req.getStatus() != null) {
            if (req.getStatus() != TaskStatus.TO_DO && req.getStatus() != TaskStatus.ASSIGNED) {
                throw new BadRequestException("New tasks must start in TO_DO or ASSIGNED status");
            }
            task.setStatus(req.getStatus());
        } else {
            task.setStatus(assignee != null ? TaskStatus.ASSIGNED : TaskStatus.TO_DO);
        }

        if (Boolean.TRUE.equals(req.getBlocked())) {
            if (req.getBlockerReason() == null || req.getBlockerReason().trim().isEmpty()) {
                throw new BadRequestException("Blocker explanation is required when marking a task as blocked");
            }
            task.setBlocked(true);
            task.setBlockerReason(req.getBlockerReason().trim());
        }

        Task saved = taskRepository.save(task);

        activityNotificationService.recordActivity(
                currentUser,
                project,
                saved,
                "TASK_CREATED",
                currentUser.getFullName() + " created task \"" + saved.getTitle() + "\""
        );

        if (assignee != null) {
            activityNotificationService.recordActivity(
                    currentUser,
                    project,
                    saved,
                    "TASK_ASSIGNED",
                    currentUser.getFullName() + " assigned \"" + saved.getTitle() + "\" to " + assignee.getFullName()
            );
            if (!assignee.getUserId().equals(currentUser.getUserId())) {
                activityNotificationService.sendNotification(
                        assignee,
                        project,
                        saved,
                        "TASK_ASSIGNED",
                        "You were assigned task \"" + saved.getTitle() + "\" in project \"" + project.getTitle() + "\"" +
                                (saved.getDueDate() != null ? " (due " + saved.getDueDate() + ")." : ".")
                );
            }
        }

        return toTaskResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasks(
            Long projectId,
            TaskStatus status,
            Long assigneeId,
            TaskPriority priority,
            Boolean overdueOnly,
            Boolean blockedOnly,
            LocalDate dueBefore,
            String search) {

        User currentUser = securityUtil.getCurrentUser();
        List<Task> tasks;
        if (projectId != null) {
            accessControlService.requireActiveMembership(projectId, currentUser.getUserId());
            tasks = taskRepository.findByProjectProjectIdOrderByDueDateAscCreatedAtDesc(projectId);
        } else {
            tasks = taskRepository.findAllAccessibleByUser(currentUser.getUserId());
        }

        LocalDate today = LocalDate.now();
        String query = search != null ? search.trim().toLowerCase() : null;

        return tasks.stream()
                .filter(t -> status == null || matchesStatusFilter(t.getStatus(), status))
                .filter(t -> assigneeId == null || (t.getAssignee() != null && t.getAssignee().getUserId().equals(assigneeId)))
                .filter(t -> priority == null || t.getPriority() == priority)
                .filter(t -> !Boolean.TRUE.equals(overdueOnly) || isOverdue(t, today))
                .filter(t -> !Boolean.TRUE.equals(blockedOnly) || t.isBlocked())
                .filter(t -> dueBefore == null || (t.getDueDate() != null && !t.getDueDate().isAfter(dueBefore)))
                .filter(t -> query == null || query.isEmpty()
                        || t.getTitle().toLowerCase().contains(query)
                        || (t.getDescription() != null && t.getDescription().toLowerCase().contains(query)))
                .map(this::toTaskResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long taskId) {
        User currentUser = securityUtil.getCurrentUser();
        Task task = getTaskOrThrow(taskId);
        accessControlService.requireActiveMembership(task.getProject().getProjectId(), currentUser.getUserId());
        return toTaskResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(Long taskId, TaskRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Task task = getTaskOrThrow(taskId);
        Long projectId = task.getProject().getProjectId();
        accessControlService.requireReviewerOrOwner(projectId, currentUser.getUserId());

        Long previousAssigneeId = task.getAssignee() != null ? task.getAssignee().getUserId() : null;
        User newAssignee = resolveAndValidateAssignee(projectId, req.getAssigneeId());

        task.setTitle(req.getTitle().trim());
        task.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        if (req.getPriority() != null) {
            task.setPriority(req.getPriority());
        }
        task.setDueDate(req.getDueDate());
        task.setAssignee(newAssignee);

        if (newAssignee != null && task.getStatus() == TaskStatus.TO_DO) {
            task.setStatus(TaskStatus.ASSIGNED);
        } else if (newAssignee == null && task.getStatus() == TaskStatus.ASSIGNED) {
            task.setStatus(TaskStatus.TO_DO);
        }

        if (req.getBlocked() != null) {
            applyBlockerUpdate(task, req.getBlocked(), req.getBlockerReason(), currentUser);
        }

        Task saved = taskRepository.save(task);

        if (newAssignee != null && !newAssignee.getUserId().equals(previousAssigneeId)) {
            activityNotificationService.recordActivity(
                    currentUser,
                    task.getProject(),
                    saved,
                    "TASK_ASSIGNED",
                    currentUser.getFullName() + " assigned \"" + saved.getTitle() + "\" to " + newAssignee.getFullName()
            );
            if (!newAssignee.getUserId().equals(currentUser.getUserId())) {
                activityNotificationService.sendNotification(
                        newAssignee,
                        task.getProject(),
                        saved,
                        "TASK_ASSIGNED",
                        "You were assigned task \"" + saved.getTitle() + "\" in project \"" + task.getProject().getTitle() + "\"."
                );
            }
        } else {
            activityNotificationService.recordActivity(
                    currentUser,
                    task.getProject(),
                    saved,
                    "TASK_UPDATED",
                    currentUser.getFullName() + " updated task \"" + saved.getTitle() + "\""
            );
        }

        return toTaskResponse(saved);
    }

    @Transactional
    public void deleteTask(Long taskId) {
        User currentUser = securityUtil.getCurrentUser();
        Task task = getTaskOrThrow(taskId);
        Project project = task.getProject();
        accessControlService.requireOwner(project.getProjectId(), currentUser.getUserId());

        String taskTitle = task.getTitle();
        List<ActivityHistory> linkedActivities = activityHistoryRepository.findByProjectProjectIdOrderByTimestampDesc(project.getProjectId());
        for (ActivityHistory act : linkedActivities) {
            if (act.getTask() != null && act.getTask().getTaskId().equals(taskId)) {
                act.setTask(null);
                activityHistoryRepository.save(act);
            }
        }
        taskRepository.delete(task);

        activityNotificationService.recordActivity(
                currentUser,
                project,
                null,
                "TASK_DELETED",
                currentUser.getFullName() + " deleted task \"" + taskTitle + "\""
        );
    }

    @Transactional
    public TaskResponse updateTaskStatus(Long taskId, TaskStatusRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Task task = getTaskOrThrow(taskId);
        Project project = task.getProject();
        Membership membership = accessControlService.requireActiveMembership(
                project.getProjectId(), currentUser.getUserId());

        boolean isOwnerOrReviewer = membership.getRole() == ProjectRole.PROJECT_OWNER
                || membership.getRole() == ProjectRole.REVIEWER;
        boolean isAssignee = task.getAssignee() != null
                && task.getAssignee().getUserId().equals(currentUser.getUserId());

        if (!isOwnerOrReviewer && !isAssignee) {
            throw new ForbiddenException("Only the assigned member, Reviewer, or Project Owner can update this task's status");
        }

        if (req.getStatus() == null && req.getBlocked() == null) {
            throw new BadRequestException("Provide a status update or blocker update");
        }

        if (req.getStatus() != null && req.getStatus() != task.getStatus()) {
            TaskStatus from = task.getStatus();
            TaskStatus to = req.getStatus();

            Set<TaskStatus> allowed = VALID_TRANSITIONS.getOrDefault(from, EnumSet.noneOf(TaskStatus.class));
            if (!allowed.contains(to)) {
                throw new BadRequestException("Invalid task status transition from " + from + " to " + to);
            }

            if ((to == TaskStatus.UNDER_REVIEW || to == TaskStatus.APPROVED || to == TaskStatus.DONE || to == TaskStatus.REVISION_REQUESTED)
                    && !isOwnerOrReviewer) {
                throw new ForbiddenException("Only a Reviewer or Project Owner can move a task to " + to);
            }

            if (to == TaskStatus.CANCELLED && membership.getRole() != ProjectRole.PROJECT_OWNER) {
                throw new ForbiddenException("Only a Project Owner can cancel a task");
            }

            task.setStatus(to);
            if (to.isCompleted() || to == TaskStatus.SUBMITTED_FOR_REVIEW) {
                task.setBlocked(false);
                task.setBlockerReason(null);
            }

            activityNotificationService.recordActivity(
                    currentUser,
                    project,
                    task,
                    "TASK_STATUS_CHANGED",
                    currentUser.getFullName() + " changed \"" + task.getTitle() + "\" status from " + from + " to " + to
            );
        }

        if (req.getBlocked() != null) {
            applyBlockerUpdate(task, req.getBlocked(), req.getBlockerReason(), currentUser);
        }

        Task saved = taskRepository.save(task);
        return toTaskResponse(saved);
    }

    private void applyBlockerUpdate(Task task, boolean blocked, String reason, User actor) {
        if (blocked) {
            if (reason == null || reason.trim().isEmpty()) {
                throw new BadRequestException("Please provide an explanation for why the task is blocked");
            }
            task.setBlocked(true);
            task.setBlockerReason(reason.trim());
            activityNotificationService.recordActivity(
                    actor,
                    task.getProject(),
                    task,
                    "TASK_BLOCKED",
                    actor.getFullName() + " marked \"" + task.getTitle() + "\" as blocked: " + reason.trim()
            );
        } else {
            if (task.isBlocked()) {
                activityNotificationService.recordActivity(
                        actor,
                        task.getProject(),
                        task,
                        "TASK_UNBLOCKED",
                        actor.getFullName() + " cleared the blocker on \"" + task.getTitle() + "\""
                );
            }
            task.setBlocked(false);
            task.setBlockerReason(null);
        }
    }

    public Task getTaskOrThrow(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with ID: " + taskId));
    }

    private User resolveAndValidateAssignee(Long projectId, Long assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignee user not found with ID: " + assigneeId));
        if (!membershipRepository.existsByProjectProjectIdAndUserUserIdAndMemberStatus(
                projectId, assigneeId, MemberStatus.ACTIVE)) {
            throw new BadRequestException("Task assignee must be an active member of the project");
        }
        return assignee;
    }

    private boolean matchesStatusFilter(TaskStatus actual, TaskStatus filter) {
        if (filter == TaskStatus.TO_DO) {
            return actual == TaskStatus.TO_DO || actual == TaskStatus.ASSIGNED;
        }
        if (filter == TaskStatus.DONE) {
            return actual == TaskStatus.DONE || actual == TaskStatus.APPROVED;
        }
        return actual == filter;
    }

    private boolean isOverdue(Task t, LocalDate today) {
        return !t.getStatus().isTerminal()
                && !t.getStatus().isCompleted()
                && t.getDueDate() != null
                && t.getDueDate().isBefore(today);
    }

    public TaskResponse toTaskResponse(Task task) {
        LocalDate today = LocalDate.now();
        long evidenceCount = evidenceRepository.countByTaskTaskId(task.getTaskId());
        List<Review> reviews = reviewRepository.findByEvidenceTaskTaskIdOrderByReviewedAtDesc(task.getTaskId());
        ReviewDecision latestDecision = reviews.isEmpty() ? null : reviews.get(0).getDecision();

        TaskResponse res = new TaskResponse();
        res.setTaskId(task.getTaskId());
        res.setProjectId(task.getProject().getProjectId());
        res.setProjectTitle(task.getProject().getTitle());
        if (task.getAssignee() != null) {
            res.setAssigneeId(task.getAssignee().getUserId());
            res.setAssigneeName(task.getAssignee().getFullName());
            res.setAssigneeEmail(task.getAssignee().getEmail());
        }
        res.setTitle(task.getTitle());
        res.setDescription(task.getDescription());
        res.setPriority(task.getPriority());
        res.setStatus(task.getStatus());
        res.setBlocked(task.isBlocked());
        res.setBlockerReason(task.getBlockerReason());
        res.setDueDate(task.getDueDate());
        res.setOverdue(isOverdue(task, today));
        res.setEvidenceCount(evidenceCount);
        res.setLatestReviewDecision(latestDecision);
        res.setCreatedAt(task.getCreatedAt());
        res.setUpdatedAt(task.getUpdatedAt());
        return res;
    }
}
