package com.teamsync.service;

import com.teamsync.dto.ProjectDto.ProjectResponse;
import com.teamsync.dto.TaskDto.TaskResponse;
import com.teamsync.dto.WorkspaceDto.*;
import com.teamsync.entity.*;
import com.teamsync.exception.ForbiddenException;
import com.teamsync.exception.ResourceNotFoundException;
import com.teamsync.repository.*;
import com.teamsync.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private final ProjectRepository projectRepository;
    private final MembershipRepository membershipRepository;
    private final TaskRepository taskRepository;
    private final ActivityHistoryRepository activityHistoryRepository;
    private final NotificationRepository notificationRepository;
    private final AccessControlService accessControlService;
    private final ActivityNotificationService activityNotificationService;
    private final ProjectService projectService;
    private final TaskService taskService;
    private final SecurityUtil securityUtil;

    public DashboardService(
            ProjectRepository projectRepository,
            MembershipRepository membershipRepository,
            TaskRepository taskRepository,
            ActivityHistoryRepository activityHistoryRepository,
            NotificationRepository notificationRepository,
            AccessControlService accessControlService,
            ActivityNotificationService activityNotificationService,
            ProjectService projectService,
            TaskService taskService,
            SecurityUtil securityUtil) {
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.taskRepository = taskRepository;
        this.activityHistoryRepository = activityHistoryRepository;
        this.notificationRepository = notificationRepository;
        this.accessControlService = accessControlService;
        this.activityNotificationService = activityNotificationService;
        this.projectService = projectService;
        this.taskService = taskService;
        this.securityUtil = securityUtil;
    }

    @Transactional
    public DashboardResponse getDashboard(Long projectId) {
        User currentUser = securityUtil.getCurrentUser();
        List<Project> allMemberProjects = projectRepository.findAllActiveMemberProjects(currentUser.getUserId());

        List<Project> scopedProjects;
        List<Task> scopedTasks;
        List<ActivityHistory> scopedActivities;

        if (projectId != null) {
            Membership m = accessControlService.requireActiveMembership(projectId, currentUser.getUserId());
            scopedProjects = List.of(m.getProject());
            scopedTasks = taskRepository.findByProjectProjectIdOrderByDueDateAscCreatedAtDesc(projectId);
            scopedActivities = activityHistoryRepository.findByProjectProjectIdOrderByTimestampDesc(projectId);
        } else {
            scopedProjects = allMemberProjects.stream()
                    .filter(p -> p.getStatus() != ProjectStatus.ARCHIVED)
                    .toList();
            scopedTasks = taskRepository.findAllAccessibleByUser(currentUser.getUserId());
            scopedActivities = activityHistoryRepository.findRecentByUserProjects(currentUser.getUserId());
        }

        LocalDate today = LocalDate.now();
        LocalDate soonThreshold = today.plusDays(2);
        LocalDate upcomingThreshold = today.plusDays(14);

        // Trigger approaching deadline notifications for the current user's assigned tasks due within 48 hours
        for (Task t : scopedTasks) {
            if (t.getAssignee() != null
                    && t.getAssignee().getUserId().equals(currentUser.getUserId())
                    && !t.getStatus().isTerminal()
                    && !t.getStatus().isCompleted()
                    && t.getDueDate() != null
                    && !t.getDueDate().isBefore(today)
                    && !t.getDueDate().isAfter(soonThreshold)) {
                activityNotificationService.sendApproachingDeadlineIfNeeded(currentUser, t);
            }
        }

        List<Task> nonCancelled = scopedTasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.CANCELLED)
                .toList();

        long totalTasks = nonCancelled.size();
        long completedTasks = nonCancelled.stream().filter(t -> t.getStatus().isCompleted()).count();
        long inProgressTasks = nonCancelled.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
        long submittedTasks = nonCancelled.stream()
                .filter(t -> t.getStatus() == TaskStatus.SUBMITTED_FOR_REVIEW || t.getStatus() == TaskStatus.UNDER_REVIEW)
                .count();
        long pendingTasks = Math.max(0, totalTasks - completedTasks);
        long overdueTasks = nonCancelled.stream()
                .filter(t -> !t.getStatus().isCompleted() && t.getDueDate() != null && t.getDueDate().isBefore(today))
                .count();
        long blockedTasks = nonCancelled.stream().filter(Task::isBlocked).count();
        int completionRate = totalTasks == 0 ? 0 : (int) Math.round((completedTasks * 100.0) / totalTasks);

        List<ProjectResponse> projectProgress = scopedProjects.stream()
                .map(p -> {
                    Membership m = membershipRepository.findByProjectProjectIdAndUserUserIdAndMemberStatus(
                            p.getProjectId(), currentUser.getUserId(), MemberStatus.ACTIVE).orElse(null);
                    return projectService.toProjectResponse(p, m != null ? m.getRole() : ProjectRole.TEAM_MEMBER);
                })
                .toList();

        List<TaskResponse> upcomingDeadlines = nonCancelled.stream()
                .filter(t -> !t.getStatus().isCompleted() && t.getDueDate() != null && !t.getDueDate().isAfter(upcomingThreshold))
                .sorted(Comparator.comparing(Task::getDueDate))
                .limit(10)
                .map(taskService::toTaskResponse)
                .toList();

        List<ActivityResponse> recentActivities = scopedActivities.stream()
                .limit(15)
                .map(this::toActivityResponse)
                .toList();

        DashboardResponse res = new DashboardResponse();
        res.setTotalProjects(scopedProjects.size());
        res.setActiveProjects(scopedProjects.stream().filter(p -> p.getStatus() == ProjectStatus.ACTIVE).count());
        res.setTotalTasks(totalTasks);
        res.setCompletedTasks(completedTasks);
        res.setPendingTasks(pendingTasks);
        res.setInProgressTasks(inProgressTasks);
        res.setSubmittedTasks(submittedTasks);
        res.setOverdueTasks(overdueTasks);
        res.setBlockedTasks(blockedTasks);
        res.setCompletionRate(completionRate);
        res.setUnreadNotifications(notificationRepository.countByUserUserIdAndReadFalse(currentUser.getUserId()));
        res.setProjectProgress(projectProgress);
        res.setUpcomingDeadlines(upcomingDeadlines);
        res.setRecentActivities(recentActivities);
        return res;
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> getProjectActivities(Long projectId) {
        User currentUser = securityUtil.getCurrentUser();
        accessControlService.requireActiveMembership(projectId, currentUser.getUserId());
        return activityHistoryRepository.findByProjectProjectIdOrderByTimestampDesc(projectId)
                .stream()
                .map(this::toActivityResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications() {
        User currentUser = securityUtil.getCurrentUser();
        return notificationRepository.findByUserUserIdOrderByCreatedAtDesc(currentUser.getUserId())
                .stream()
                .map(this::toNotificationResponse)
                .toList();
    }

    @Transactional
    public NotificationResponse markNotificationRead(Long notificationId) {
        User currentUser = securityUtil.getCurrentUser();
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getUserId().equals(currentUser.getUserId())) {
            throw new ForbiddenException("Access denied to this notification");
        }
        notification.setRead(true);
        return toNotificationResponse(notificationRepository.save(notification));
    }

    @Transactional
    public void markAllNotificationsRead() {
        User currentUser = securityUtil.getCurrentUser();
        List<Notification> list = notificationRepository.findByUserUserIdOrderByCreatedAtDesc(currentUser.getUserId());
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        }
    }

    private ActivityResponse toActivityResponse(ActivityHistory a) {
        ActivityResponse res = new ActivityResponse();
        res.setActivityId(a.getActivityId());
        res.setActorId(a.getActor().getUserId());
        res.setActorName(a.getActor().getFullName());
        res.setProjectId(a.getProject().getProjectId());
        res.setProjectTitle(a.getProject().getTitle());
        if (a.getTask() != null) {
            res.setTaskId(a.getTask().getTaskId());
            res.setTaskTitle(a.getTask().getTitle());
        }
        res.setActionType(a.getActionType());
        res.setAction(a.getAction());
        res.setTimestamp(a.getTimestamp());
        return res;
    }

    private NotificationResponse toNotificationResponse(Notification n) {
        NotificationResponse res = new NotificationResponse();
        res.setNotificationId(n.getNotificationId());
        if (n.getProject() != null) {
            res.setProjectId(n.getProject().getProjectId());
            res.setProjectTitle(n.getProject().getTitle());
        }
        if (n.getTask() != null) {
            res.setTaskId(n.getTask().getTaskId());
        }
        res.setType(n.getType());
        res.setMessage(n.getMessage());
        res.setRead(n.isRead());
        res.setCreatedAt(n.getCreatedAt());
        return res;
    }
}
