package com.teamsync.repository;

import com.teamsync.entity.MemberStatus;
import com.teamsync.entity.Membership;
import com.teamsync.entity.ProjectRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembershipRepository extends JpaRepository<Membership, Long> {
    Optional<Membership> findByProjectProjectIdAndUserUserId(Long projectId, Long userId);
    Optional<Membership> findByProjectProjectIdAndUserUserIdAndMemberStatus(Long projectId, Long userId, MemberStatus status);
    List<Membership> findByProjectProjectIdAndMemberStatusOrderByJoinedAtAsc(Long projectId, MemberStatus status);
    List<Membership> findByProjectProjectIdAndRoleInAndMemberStatus(Long projectId, List<ProjectRole> roles, MemberStatus status);
    List<Membership> findByUserUserIdAndMemberStatus(Long userId, MemberStatus status);
    boolean existsByProjectProjectIdAndUserUserIdAndMemberStatus(Long projectId, Long userId, MemberStatus status);
}
