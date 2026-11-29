package com.teamsync.dto;

import com.teamsync.entity.MemberStatus;
import com.teamsync.entity.ProjectRole;
import com.teamsync.entity.ProjectStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ProjectDto {

    public static class ProjectRequest {
        @NotBlank(message = "Project title is required")
        @Size(max = 180, message = "Project title cannot exceed 180 characters")
        private String title;

        private String description;
        private LocalDate startDate;
        private LocalDate dueDate;
        private ProjectStatus status;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public ProjectStatus getStatus() { return status; }
        public void setStatus(ProjectStatus status) { this.status = status; }
    }

    public static class ProjectResponse {
        private Long projectId;
        private String title;
        private String description;
        private LocalDate startDate;
        private LocalDate dueDate;
        private ProjectStatus status;
        private Long ownerId;
        private String ownerName;
        private String ownerEmail;
        private ProjectRole currentUserRole;
        private int memberCount;
        private long totalTasks;
        private long completedTasks;
        private long pendingTasks;
        private long overdueTasks;
        private int progressPercent;
        private LocalDateTime createdAt;

        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public ProjectStatus getStatus() { return status; }
        public void setStatus(ProjectStatus status) { this.status = status; }
        public Long getOwnerId() { return ownerId; }
        public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        public String getOwnerEmail() { return ownerEmail; }
        public void setOwnerEmail(String ownerEmail) { this.ownerEmail = ownerEmail; }
        public ProjectRole getCurrentUserRole() { return currentUserRole; }
        public void setCurrentUserRole(ProjectRole currentUserRole) { this.currentUserRole = currentUserRole; }
        public int getMemberCount() { return memberCount; }
        public void setMemberCount(int memberCount) { this.memberCount = memberCount; }
        public long getTotalTasks() { return totalTasks; }
        public void setTotalTasks(long totalTasks) { this.totalTasks = totalTasks; }
        public long getCompletedTasks() { return completedTasks; }
        public void setCompletedTasks(long completedTasks) { this.completedTasks = completedTasks; }
        public long getPendingTasks() { return pendingTasks; }
        public void setPendingTasks(long pendingTasks) { this.pendingTasks = pendingTasks; }
        public long getOverdueTasks() { return overdueTasks; }
        public void setOverdueTasks(long overdueTasks) { this.overdueTasks = overdueTasks; }
        public int getProgressPercent() { return progressPercent; }
        public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class AddMemberRequest {
        private Long userId;
        private String email;

        @NotNull(message = "Member role is required")
        private ProjectRole role = ProjectRole.TEAM_MEMBER;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public ProjectRole getRole() { return role; }
        public void setRole(ProjectRole role) { this.role = role; }
    }

    public static class UpdateMemberRoleRequest {
        @NotNull(message = "Role is required")
        private ProjectRole role;

        public ProjectRole getRole() { return role; }
        public void setRole(ProjectRole role) { this.role = role; }
    }

    public static class MembershipResponse {
        private Long membershipId;
        private Long projectId;
        private Long userId;
        private String fullName;
        private String email;
        private String course;
        private Integer semester;
        private String department;
        private ProjectRole role;
        private MemberStatus memberStatus;
        private LocalDateTime joinedAt;
        private long assignedTaskCount;
        private long completedTaskCount;
        private long evidenceCount;

        public Long getMembershipId() { return membershipId; }
        public void setMembershipId(Long membershipId) { this.membershipId = membershipId; }
        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getCourse() { return course; }
        public void setCourse(String course) { this.course = course; }
        public Integer getSemester() { return semester; }
        public void setSemester(Integer semester) { this.semester = semester; }
        public String getDepartment() { return department; }
        public void setDepartment(String department) { this.department = department; }
        public ProjectRole getRole() { return role; }
        public void setRole(ProjectRole role) { this.role = role; }
        public MemberStatus getMemberStatus() { return memberStatus; }
        public void setMemberStatus(MemberStatus memberStatus) { this.memberStatus = memberStatus; }
        public LocalDateTime getJoinedAt() { return joinedAt; }
        public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }
        public long getAssignedTaskCount() { return assignedTaskCount; }
        public void setAssignedTaskCount(long assignedTaskCount) { this.assignedTaskCount = assignedTaskCount; }
        public long getCompletedTaskCount() { return completedTaskCount; }
        public void setCompletedTaskCount(long completedTaskCount) { this.completedTaskCount = completedTaskCount; }
        public long getEvidenceCount() { return evidenceCount; }
        public void setEvidenceCount(long evidenceCount) { this.evidenceCount = evidenceCount; }
    }
}
