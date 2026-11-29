package com.teamsync.service;

import com.teamsync.dto.TaskDto.*;
import com.teamsync.entity.*;
import com.teamsync.exception.BadRequestException;
import com.teamsync.exception.ForbiddenException;
import com.teamsync.exception.ResourceNotFoundException;
import com.teamsync.repository.EvidenceRepository;
import com.teamsync.repository.MembershipRepository;
import com.teamsync.repository.ReviewRepository;
import com.teamsync.repository.TaskRepository;
import com.teamsync.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.List;

@Service
public class EvidenceReviewService {

    private final EvidenceRepository evidenceRepository;
    private final ReviewRepository reviewRepository;
    private final TaskRepository taskRepository;
    private final MembershipRepository membershipRepository;
    private final AccessControlService accessControlService;
    private final ActivityNotificationService activityNotificationService;
    private final SecurityUtil securityUtil;

    public EvidenceReviewService(
            EvidenceRepository evidenceRepository,
            ReviewRepository reviewRepository,
            TaskRepository taskRepository,
            MembershipRepository membershipRepository,
            AccessControlService accessControlService,
            ActivityNotificationService activityNotificationService,
            SecurityUtil securityUtil) {
        this.evidenceRepository = evidenceRepository;
        this.reviewRepository = reviewRepository;
        this.taskRepository = taskRepository;
        this.membershipRepository = membershipRepository;
        this.accessControlService = accessControlService;
        this.activityNotificationService = activityNotificationService;
        this.securityUtil = securityUtil;
    }

    @Transactional
    public EvidenceResponse submitEvidence(Long taskId, EvidenceRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with ID: " + taskId));
        Project project = task.getProject();

        Membership membership = accessControlService.requireActiveMembership(project.getProjectId(), currentUser.getUserId());
        boolean isOwner = membership.getRole() == ProjectRole.PROJECT_OWNER;
        boolean isAssignee = task.getAssignee() != null && task.getAssignee().getUserId().equals(currentUser.getUserId());

        if (!isOwner && !isAssignee) {
            throw new ForbiddenException("Only the assigned team member or Project Owner can submit evidence for this task");
        }
        if (task.getStatus() == TaskStatus.DONE || task.getStatus() == TaskStatus.CANCELLED) {
            throw new BadRequestException("Cannot submit evidence for a completed or cancelled task");
        }

        String normalizedUrl = validateAndNormalizeUrl(req.getSupportingUrl());

        Evidence evidence = new Evidence();
        evidence.setTask(task);
        evidence.setSubmitter(currentUser);
        evidence.setDescription(req.getDescription().trim());
        evidence.setSupportingUrl(normalizedUrl);
        Evidence saved = evidenceRepository.save(evidence);

        task.setStatus(TaskStatus.SUBMITTED_FOR_REVIEW);
        task.setBlocked(false);
        task.setBlockerReason(null);
        taskRepository.save(task);

        activityNotificationService.recordActivity(
                currentUser,
                project,
                task,
                "EVIDENCE_SUBMITTED",
                currentUser.getFullName() + " submitted evidence for task \"" + task.getTitle() + "\""
        );

        notifyReviewers(project, task, currentUser,
                currentUser.getFullName() + " submitted work evidence for \"" + task.getTitle() + "\" for review.");

        return toEvidenceResponse(saved);
    }

    @Transactional
    public EvidenceResponse updateEvidence(Long evidenceId, EvidenceRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Evidence evidence = evidenceRepository.findById(evidenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Evidence not found with ID: " + evidenceId));
        Task task = evidence.getTask();
        Project project = task.getProject();

        Membership membership = accessControlService.requireActiveMembership(project.getProjectId(), currentUser.getUserId());
        boolean isOwner = membership.getRole() == ProjectRole.PROJECT_OWNER;
        boolean isSubmitter = evidence.getSubmitter().getUserId().equals(currentUser.getUserId());

        if (!isOwner && !isSubmitter) {
            throw new ForbiddenException("You can only edit your own evidence submission");
        }
        if (task.getStatus() == TaskStatus.DONE || task.getStatus() == TaskStatus.CANCELLED) {
            throw new BadRequestException("Cannot edit evidence after the task has been closed");
        }

        evidence.setDescription(req.getDescription().trim());
        evidence.setSupportingUrl(validateAndNormalizeUrl(req.getSupportingUrl()));
        Evidence saved = evidenceRepository.save(evidence);

        if (task.getStatus() == TaskStatus.REVISION_REQUESTED || task.getStatus() == TaskStatus.IN_PROGRESS) {
            task.setStatus(TaskStatus.SUBMITTED_FOR_REVIEW);
            taskRepository.save(task);
            notifyReviewers(project, task, currentUser,
                    currentUser.getFullName() + " revised and resubmitted evidence for \"" + task.getTitle() + "\".");
        }

        activityNotificationService.recordActivity(
                currentUser,
                project,
                task,
                "EVIDENCE_UPDATED",
                currentUser.getFullName() + " updated evidence for task \"" + task.getTitle() + "\""
        );

        return toEvidenceResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EvidenceResponse> getTaskEvidence(Long taskId) {
        User currentUser = securityUtil.getCurrentUser();
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with ID: " + taskId));
        accessControlService.requireActiveMembership(task.getProject().getProjectId(), currentUser.getUserId());

        return evidenceRepository.findByTaskTaskIdOrderBySubmittedAtDesc(taskId)
                .stream()
                .map(this::toEvidenceResponse)
                .toList();
    }

    @Transactional
    public ReviewResponse submitReview(Long evidenceId, ReviewRequest req) {
        User currentUser = securityUtil.getCurrentUser();
        Evidence evidence = evidenceRepository.findById(evidenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Evidence not found with ID: " + evidenceId));
        Task task = evidence.getTask();
        Project project = task.getProject();

        accessControlService.requireReviewerOrOwner(project.getProjectId(), currentUser.getUserId());

        if (task.getStatus() == TaskStatus.CANCELLED) {
            throw new BadRequestException("Cannot review a cancelled task");
        }
        if (req.getDecision() == ReviewDecision.CHANGES_REQUESTED
                && (req.getComment() == null || req.getComment().trim().isEmpty())) {
            throw new BadRequestException("Please provide review comments explaining the requested changes");
        }

        Review review = new Review();
        review.setEvidence(evidence);
        review.setReviewer(currentUser);
        review.setDecision(req.getDecision());
        review.setComment(req.getComment() != null ? req.getComment().trim() : null);
        Review savedReview = reviewRepository.save(review);

        if (req.getDecision() == ReviewDecision.APPROVED) {
            task.setStatus(TaskStatus.DONE);
            task.setBlocked(false);
            task.setBlockerReason(null);
            activityNotificationService.recordActivity(
                    currentUser,
                    project,
                    task,
                    "REVIEW_APPROVED",
                    currentUser.getFullName() + " approved submission for \"" + task.getTitle() + "\" (marked Done)"
            );
            notifySubmissionDecision(evidence, task, currentUser,
                    "Your submission for \"" + task.getTitle() + "\" was approved by " + currentUser.getFullName() + ".");
        } else {
            task.setStatus(TaskStatus.REVISION_REQUESTED);
            activityNotificationService.recordActivity(
                    currentUser,
                    project,
                    task,
                    "REVIEW_CHANGES_REQUESTED",
                    currentUser.getFullName() + " requested changes on \"" + task.getTitle() + "\""
            );
            notifySubmissionDecision(evidence, task, currentUser,
                    currentUser.getFullName() + " requested changes on \"" + task.getTitle() + "\": " + review.getComment());
        }
        taskRepository.save(task);

        return toReviewResponse(savedReview);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getEvidenceReviews(Long evidenceId) {
        User currentUser = securityUtil.getCurrentUser();
        Evidence evidence = evidenceRepository.findById(evidenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Evidence not found with ID: " + evidenceId));
        accessControlService.requireActiveMembership(evidence.getTask().getProject().getProjectId(), currentUser.getUserId());

        return reviewRepository.findByEvidenceEvidenceIdOrderByReviewedAtDesc(evidenceId)
                .stream()
                .map(this::toReviewResponse)
                .toList();
    }

    private void notifyReviewers(Project project, Task task, User actor, String message) {
        List<Membership> reviewers = membershipRepository.findByProjectProjectIdAndRoleInAndMemberStatus(
                project.getProjectId(),
                List.of(ProjectRole.PROJECT_OWNER, ProjectRole.REVIEWER),
                MemberStatus.ACTIVE
        );
        for (Membership m : reviewers) {
            if (!m.getUser().getUserId().equals(actor.getUserId())) {
                activityNotificationService.sendNotification(
                        m.getUser(),
                        project,
                        task,
                        "EVIDENCE_SUBMITTED",
                        message
                );
            }
        }
    }

    private void notifySubmissionDecision(Evidence evidence, Task task, User reviewer, String message) {
        User submitter = evidence.getSubmitter();
        if (!submitter.getUserId().equals(reviewer.getUserId())) {
            activityNotificationService.sendNotification(
                    submitter,
                    task.getProject(),
                    task,
                    "REVIEW_DECISION",
                    message
            );
        }
        if (task.getAssignee() != null
                && !task.getAssignee().getUserId().equals(submitter.getUserId())
                && !task.getAssignee().getUserId().equals(reviewer.getUserId())) {
            activityNotificationService.sendNotification(
                    task.getAssignee(),
                    task.getProject(),
                    task,
                    "REVIEW_DECISION",
                    message
            );
        }
    }

    private String validateAndNormalizeUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return null;
        }
        String trimmed = url.trim();
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null) {
                throw new BadRequestException("Supporting URL must be a valid http:// or https:// URL");
            }
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Supporting URL format is invalid");
        }
        return trimmed;
    }

    private EvidenceResponse toEvidenceResponse(Evidence e) {
        EvidenceResponse res = new EvidenceResponse();
        res.setEvidenceId(e.getEvidenceId());
        res.setTaskId(e.getTask().getTaskId());
        res.setTaskTitle(e.getTask().getTitle());
        res.setSubmitterId(e.getSubmitter().getUserId());
        res.setSubmitterName(e.getSubmitter().getFullName());
        res.setDescription(e.getDescription());
        res.setSupportingUrl(e.getSupportingUrl());
        res.setSubmittedAt(e.getSubmittedAt());
        res.setUpdatedAt(e.getUpdatedAt());
        res.setReviews(reviewRepository.findByEvidenceEvidenceIdOrderByReviewedAtDesc(e.getEvidenceId())
                .stream()
                .map(this::toReviewResponse)
                .toList());
        return res;
    }

    private ReviewResponse toReviewResponse(Review r) {
        ReviewResponse res = new ReviewResponse();
        res.setReviewId(r.getReviewId());
        res.setEvidenceId(r.getEvidence().getEvidenceId());
        res.setReviewerId(r.getReviewer().getUserId());
        res.setReviewerName(r.getReviewer().getFullName());
        res.setDecision(r.getDecision());
        res.setComment(r.getComment());
        res.setReviewedAt(r.getReviewedAt());
        return res;
    }
}
