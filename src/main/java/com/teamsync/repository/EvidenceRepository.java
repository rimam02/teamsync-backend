package com.teamsync.repository;

import com.teamsync.entity.Evidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvidenceRepository extends JpaRepository<Evidence, Long> {
    List<Evidence> findByTaskTaskIdOrderBySubmittedAtDesc(Long taskId);
    long countByTaskTaskId(Long taskId);
    long countBySubmitterUserIdAndTaskProjectProjectId(Long submitterId, Long projectId);
}
