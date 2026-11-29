package com.teamsync.dto;

import java.time.LocalDateTime;
import java.util.List;

public class WorkspaceDto {

    public static class ActivityResponse {
        private Long activityId;
        private Long actorId;
        private String actorName;
        private Long projectId;
        private String projectTitle;
        private Long taskId;
        private String taskTitle;
        private String actionType;
        private String action;
        private LocalDateTime timestamp;

        public Long getActivityId() { return activityId; }
        public void setActivityId(Long activityId) { this.activityId = activityId; }
        public Long getActorId() { return actorId; }
        public void setActorId(Long actorId) { this.actorId = actorId; }
        public String getActorName() { return actorName; }
        public void setActorName(String actorName) { this.actorName = actorName; }
        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public String getProjectTitle() { return projectTitle; }
        public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
        public Long getTaskId() { return taskId; }
        public void setTaskId(Long taskId) { this.taskId = taskId; }
        public String getTaskTitle() { return taskTitle; }
        public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }
        public String getActionType() { return actionType; }
        public void setActionType(String actionType) { this.actionType = actionType; }
        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    }

    public static class NotificationResponse {
        private Long notificationId;
        private Long projectId;
        private String projectTitle;
        private Long taskId;
        private String type;
        private String message;
        private boolean read;
        private LocalDateTime createdAt;

        public Long getNotificationId() { return notificationId; }
        public void setNotificationId(Long notificationId) { this.notificationId = notificationId; }
        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public String getProjectTitle() { return projectTitle; }
        public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
        public Long getTaskId() { return taskId; }
        public void setTaskId(Long taskId) { this.taskId = taskId; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public boolean isRead() { return read; }
        public void setRead(boolean read) { this.read = read; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class DashboardResponse {
        private long totalProjects;
        private long activeProjects;
        private long totalTasks;
        private long completedTasks;
        private long pendingTasks;
        private long inProgressTasks;
        private long submittedTasks;
        private long overdueTasks;
        private long blockedTasks;
        private int completionRate;
        private long unreadNotifications;
        private List<ProjectDto.ProjectResponse> projectProgress;
        private List<TaskDto.TaskResponse> upcomingDeadlines;
        private List<ActivityResponse> recentActivities;

        public long getTotalProjects() { return totalProjects; }
        public void setTotalProjects(long totalProjects) { this.totalProjects = totalProjects; }
        public long getActiveProjects() { return activeProjects; }
        public void setActiveProjects(long activeProjects) { this.activeProjects = activeProjects; }
        public long getTotalTasks() { return totalTasks; }
        public void setTotalTasks(long totalTasks) { this.totalTasks = totalTasks; }
        public long getCompletedTasks() { return completedTasks; }
        public void setCompletedTasks(long completedTasks) { this.completedTasks = completedTasks; }
        public long getPendingTasks() { return pendingTasks; }
        public void setPendingTasks(long pendingTasks) { this.pendingTasks = pendingTasks; }
        public long getInProgressTasks() { return inProgressTasks; }
        public void setInProgressTasks(long inProgressTasks) { this.inProgressTasks = inProgressTasks; }
        public long getSubmittedTasks() { return submittedTasks; }
        public void setSubmittedTasks(long submittedTasks) { this.submittedTasks = submittedTasks; }
        public long getOverdueTasks() { return overdueTasks; }
        public void setOverdueTasks(long overdueTasks) { this.overdueTasks = overdueTasks; }
        public long getBlockedTasks() { return blockedTasks; }
        public void setBlockedTasks(long blockedTasks) { this.blockedTasks = blockedTasks; }
        public int getCompletionRate() { return completionRate; }
        public void setCompletionRate(int completionRate) { this.completionRate = completionRate; }
        public long getUnreadNotifications() { return unreadNotifications; }
        public void setUnreadNotifications(long unreadNotifications) { this.unreadNotifications = unreadNotifications; }
        public List<ProjectDto.ProjectResponse> getProjectProgress() { return projectProgress; }
        public void setProjectProgress(List<ProjectDto.ProjectResponse> projectProgress) { this.projectProgress = projectProgress; }
        public List<TaskDto.TaskResponse> getUpcomingDeadlines() { return upcomingDeadlines; }
        public void setUpcomingDeadlines(List<TaskDto.TaskResponse> upcomingDeadlines) { this.upcomingDeadlines = upcomingDeadlines; }
        public List<ActivityResponse> getRecentActivities() { return recentActivities; }
        public void setRecentActivities(List<ActivityResponse> recentActivities) { this.recentActivities = recentActivities; }
    }
}
