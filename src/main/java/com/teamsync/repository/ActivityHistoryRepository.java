package com.teamsync.repository;

import com.teamsync.entity.ActivityHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ActivityHistoryRepository extends JpaRepository<ActivityHistory, Long> {
    List<ActivityHistory> findByProjectProjectIdOrderByTimestampDesc(Long projectId);

    @Query("SELECT a FROM ActivityHistory a WHERE a.project.projectId IN " +
           "(SELECT m.project.projectId FROM Membership m WHERE m.user.userId = :userId AND m.memberStatus = 'ACTIVE') " +
           "ORDER BY a.timestamp DESC")
    List<ActivityHistory> findRecentByUserProjects(@Param("userId") Long userId);
}
