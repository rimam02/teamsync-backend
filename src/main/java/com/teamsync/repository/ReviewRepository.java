package com.teamsync.repository;

import com.teamsync.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByEvidenceEvidenceIdOrderByReviewedAtDesc(Long evidenceId);
    List<Review> findByEvidenceTaskTaskIdOrderByReviewedAtDesc(Long taskId);
}
