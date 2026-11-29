package com.teamsync.repository;

import com.teamsync.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("SELECT DISTINCT p FROM Project p JOIN Membership m ON m.project = p " +
           "WHERE m.user.userId = :userId AND m.memberStatus = 'ACTIVE' " +
           "ORDER BY p.createdAt DESC")
    List<Project> findAllActiveMemberProjects(@Param("userId") Long userId);
}
