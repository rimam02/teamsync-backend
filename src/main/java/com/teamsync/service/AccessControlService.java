package com.teamsync.service;

import com.teamsync.entity.*;
import com.teamsync.exception.ForbiddenException;
import com.teamsync.exception.ResourceNotFoundException;
import com.teamsync.repository.MembershipRepository;
import com.teamsync.repository.ProjectRepository;
import org.springframework.stereotype.Service;

@Service
public class AccessControlService {

    private final ProjectRepository projectRepository;
    private final MembershipRepository membershipRepository;

    public AccessControlService(ProjectRepository projectRepository, MembershipRepository membershipRepository) {
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
    }

    public Project getProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with ID: " + projectId));
    }

    public Membership requireActiveMembership(Long projectId, Long userId) {
        getProjectOrThrow(projectId);
        return membershipRepository.findByProjectProjectIdAndUserUserIdAndMemberStatus(
                        projectId, userId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("Access denied: you are not an active member of this project"));
    }

    public Membership requireOwner(Long projectId, Long userId) {
        Membership membership = requireActiveMembership(projectId, userId);
        if (membership.getRole() != ProjectRole.PROJECT_OWNER) {
            throw new ForbiddenException("Access denied: only a Project Owner can perform this action");
        }
        return membership;
    }

    public Membership requireReviewerOrOwner(Long projectId, Long userId) {
        Membership membership = requireActiveMembership(projectId, userId);
        if (membership.getRole() != ProjectRole.PROJECT_OWNER && membership.getRole() != ProjectRole.REVIEWER) {
            throw new ForbiddenException("Access denied: only a Project Owner or Reviewer can perform this action");
        }
        return membership;
    }
}
