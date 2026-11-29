package com.teamsync.controller;

import com.teamsync.dto.ProjectDto.*;
import com.teamsync.dto.WorkspaceDto.ActivityResponse;
import com.teamsync.service.DashboardService;
import com.teamsync.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final DashboardService dashboardService;

    public ProjectController(ProjectService projectService, DashboardService dashboardService) {
        this.projectService = projectService;
        this.dashboardService = dashboardService;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.createProject(request));
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getProjects(
            @RequestParam(defaultValue = "true") boolean includeArchived) {
        return ResponseEntity.ok(projectService.getMyProjects(includeArchived));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProject(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.getProjectById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponse> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody ProjectRequest request) {
        return ResponseEntity.ok(projectService.updateProject(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.ok(Map.of("message", "Project deleted successfully"));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<MembershipResponse> addMember(
            @PathVariable Long id,
            @Valid @RequestBody AddMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.addMember(id, request));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<List<MembershipResponse>> getMembers(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.getMembers(id));
    }

    @PatchMapping("/{id}/members/{userId}")
    public ResponseEntity<MembershipResponse> updateMemberRole(
            @PathVariable Long id,
            @PathVariable Long userId,
            @Valid @RequestBody UpdateMemberRoleRequest request) {
        return ResponseEntity.ok(projectService.updateMemberRole(id, userId, request));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<Map<String, String>> removeMember(
            @PathVariable Long id,
            @PathVariable Long userId) {
        projectService.removeMember(id, userId);
        return ResponseEntity.ok(Map.of("message", "Team member removed successfully"));
    }

    @GetMapping("/{id}/activities")
    public ResponseEntity<List<ActivityResponse>> getProjectActivities(@PathVariable Long id) {
        return ResponseEntity.ok(dashboardService.getProjectActivities(id));
    }
}
