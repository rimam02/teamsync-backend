package com.teamsync.controller;

import com.teamsync.dto.TaskDto.*;
import com.teamsync.service.EvidenceReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class EvidenceReviewController {

    private final EvidenceReviewService evidenceReviewService;

    public EvidenceReviewController(EvidenceReviewService evidenceReviewService) {
        this.evidenceReviewService = evidenceReviewService;
    }

    @PostMapping("/tasks/{id}/evidence")
    public ResponseEntity<EvidenceResponse> submitEvidence(
            @PathVariable Long id,
            @Valid @RequestBody EvidenceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(evidenceReviewService.submitEvidence(id, request));
    }

    @GetMapping("/tasks/{id}/evidence")
    public ResponseEntity<List<EvidenceResponse>> getTaskEvidence(@PathVariable Long id) {
        return ResponseEntity.ok(evidenceReviewService.getTaskEvidence(id));
    }

    @PutMapping("/evidence/{id}")
    public ResponseEntity<EvidenceResponse> updateEvidence(
            @PathVariable Long id,
            @Valid @RequestBody EvidenceRequest request) {
        return ResponseEntity.ok(evidenceReviewService.updateEvidence(id, request));
    }

    @PostMapping("/evidence/{id}/reviews")
    public ResponseEntity<ReviewResponse> submitReview(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(evidenceReviewService.submitReview(id, request));
    }

    @GetMapping("/evidence/{id}/reviews")
    public ResponseEntity<List<ReviewResponse>> getEvidenceReviews(@PathVariable Long id) {
        return ResponseEntity.ok(evidenceReviewService.getEvidenceReviews(id));
    }
}
