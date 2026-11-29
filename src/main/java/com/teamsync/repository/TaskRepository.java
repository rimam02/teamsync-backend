package com.teamsync.repository;

import com.teamsync.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByProjectProjectIdOrderByDueDateAscCreatedAtDesc(Long projectId);

    @Query("SELECT t FROM Task t WHERE t.project.projectId IN " +
           "(SELECT m.project.projectId FROM Membership m WHERE m.user.userId = :userId AND m.memberStatus = 'ACTIVE') " +
           "ORDER BY t.dueDate ASC, t.createdAt DESC")
    List<Task> findAllAccessibleByUser(@Param("userId") Long userId);

    List<Task> findByAssigneeUserId(Long userId);
}
