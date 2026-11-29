package com.teamsync.dto;

import com.teamsync.entity.ReviewDecision;
import com.teamsync.entity.TaskPriority;
import com.teamsync.entity.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class TaskDto {

    public static class TaskRequest {
        @NotNull(message = "Project ID is required")
        private Long projectId;

        private Long assigneeId;

        @NotBlank(message = "Task title is required")
        @Size(max = 200, message = "Task title cannot exceed 200 characters")
        private String title;

        private String description;
        private TaskPriority priority = TaskPriority.MEDIUM;
        private LocalDate dueDate;
        private TaskStatus status;
        private Boolean blocked;
        private String blockerReason;

        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public Long getAssigneeId() { return assigneeId; }
        public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public TaskPriority getPriority() { return priority; }
        public void setPriority(TaskPriority priority) { this.priority = priority; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public TaskStatus getStatus() { return status; }
        public void setStatus(TaskStatus status) { this.status = status; }
        public Boolean getBlocked() { return blocked; }
        public void setBlocked(Boolean blocked) { this.blocked = blocked; }
        public String getBlockerReason() { return blockerReason; }
        public void setBlockerReason(String blockerReason) { this.blockerReason = blockerReason; }
    }

    public static class TaskStatusRequest {
        private TaskStatus status;
        private Boolean blocked;
        private String blockerReason;

        public TaskStatus getStatus() { return status; }
        public void setStatus(TaskStatus status) { this.status = status; }
        public Boolean getBlocked() { return blocked; }
        public void setBlocked(Boolean blocked) { this.blocked = blocked; }
        public String getBlockerReason() { return blockerReason; }
        public void setBlockerReason(String blockerReason) { this.blockerReason = blockerReason; }
    }

    public static class TaskResponse {
        private Long taskId;
        private Long projectId;
        private String projectTitle;
        private Long assigneeId;
        private String assigneeName;
        private String assigneeEmail;
        private String title;
        private String description;
        private TaskPriority priority;
        private TaskStatus status;
        private boolean blocked;
        private String blockerReason;
        private LocalDate dueDate;
        private boolean overdue;
        private long evidenceCount;
        private ReviewDecision latestReviewDecision;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Long getTaskId() { return taskId; }
        public void setTaskId(Long taskId) { this.taskId = taskId; }
        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public String getProjectTitle() { return projectTitle; }
        public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
        public Long getAssigneeId() { return assigneeId; }
        public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
        public String getAssigneeName() { return assigneeName; }
        public void setAssigneeName(String assigneeName) { this.assigneeName = assigneeName; }
        public String getAssigneeEmail() { return assigneeEmail; }
        public void setAssigneeEmail(String assigneeEmail) { this.assigneeEmail = assigneeEmail; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public TaskPriority getPriority() { return priority; }
        public void setPriority(TaskPriority priority) { this.priority = priority; }
        public TaskStatus getStatus() { return status; }
        public void setStatus(TaskStatus status) { this.status = status; }
        public boolean isBlocked() { return blocked; }
        public void setBlocked(boolean blocked) { this.blocked = blocked; }
        public String getBlockerReason() { return blockerReason; }
        public void setBlockerReason(String blockerReason) { this.blockerReason = blockerReason; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public boolean isOverdue() { return overdue; }
        public void setOverdue(boolean overdue) { this.overdue = overdue; }
        public long getEvidenceCount() { return evidenceCount; }
        public void setEvidenceCount(long evidenceCount) { this.evidenceCount = evidenceCount; }
        public ReviewDecision getLatestReviewDecision() { return latestReviewDecision; }
        public void setLatestReviewDecision(ReviewDecision latestReviewDecision) { this.latestReviewDecision = latestReviewDecision; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class EvidenceRequest {
        @NotBlank(message = "Work description is required")
        private String description;

        @Size(max = 500, message = "Supporting URL cannot exceed 500 characters")
        private String supportingUrl;

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getSupportingUrl() { return supportingUrl; }
        public void setSupportingUrl(String supportingUrl) { this.supportingUrl = supportingUrl; }
    }

    public static class EvidenceResponse {
        private Long evidenceId;
        private Long taskId;
        private String taskTitle;
        private Long submitterId;
        private String submitterName;
        private String description;
        private String supportingUrl;
        private LocalDateTime submittedAt;
        private LocalDateTime updatedAt;
        private List<ReviewResponse> reviews;

        public Long getEvidenceId() { return evidenceId; }
        public void setEvidenceId(Long evidenceId) { this.evidenceId = evidenceId; }
        public Long getTaskId() { return taskId; }
        public void setTaskId(Long taskId) { this.taskId = taskId; }
        public String getTaskTitle() { return taskTitle; }
        public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }
        public Long getSubmitterId() { return submitterId; }
        public void setSubmitterId(Long submitterId) { this.submitterId = submitterId; }
        public String getSubmitterName() { return submitterName; }
        public void setSubmitterName(String submitterName) { this.submitterName = submitterName; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getSupportingUrl() { return supportingUrl; }
        public void setSupportingUrl(String supportingUrl) { this.supportingUrl = supportingUrl; }
        public LocalDateTime getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
        public List<ReviewResponse> getReviews() { return reviews; }
        public void setReviews(List<ReviewResponse> reviews) { this.reviews = reviews; }
    }

    public static class ReviewRequest {
        @NotNull(message = "Review decision is required")
        private ReviewDecision decision;

        private String comment;

        public ReviewDecision getDecision() { return decision; }
        public void setDecision(ReviewDecision decision) { this.decision = decision; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }

    public static class ReviewResponse {
        private Long reviewId;
        private Long evidenceId;
        private Long reviewerId;
        private String reviewerName;
        private ReviewDecision decision;
        private String comment;
        private LocalDateTime reviewedAt;

        public Long getReviewId() { return reviewId; }
        public void setReviewId(Long reviewId) { this.reviewId = reviewId; }
        public Long getEvidenceId() { return evidenceId; }
        public void setEvidenceId(Long evidenceId) { this.evidenceId = evidenceId; }
        public Long getReviewerId() { return reviewerId; }
        public void setReviewerId(Long reviewerId) { this.reviewerId = reviewerId; }
        public String getReviewerName() { return reviewerName; }
        public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }
        public ReviewDecision getDecision() { return decision; }
        public void setDecision(ReviewDecision decision) { this.decision = decision; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        public LocalDateTime getReviewedAt() { return reviewedAt; }
        public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
    }
}
