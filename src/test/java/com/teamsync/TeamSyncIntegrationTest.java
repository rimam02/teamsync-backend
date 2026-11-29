package com.teamsync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TeamSyncIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAndGetToken(String name, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", name,
                                "email", email,
                                "password", password,
                                "course", "B.Tech CSE",
                                "semester", 5,
                                "department", "Computer Science"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email.toLowerCase()))
                .andReturn();

        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    private Long registerAndGetUserId(String name, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", name,
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("user").get("userId").asLong();
    }

    @Test
    void testAuthLoginAndInvalidLogin() throws Exception {
        registerAndGetToken("Alice Student", "alice.auth@teamsync.edu", "secret123");

        // Valid login
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "alice.auth@teamsync.edu",
                                "password", "secret123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.fullName").value("Alice Student"));

        // Invalid login
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "alice.auth@teamsync.edu",
                                "password", "wrongpass"
                        ))))
                .andExpect(status().isUnauthorized());

        // Duplicate email registration rejected
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Alice Clone",
                                "email", "alice.auth@teamsync.edu",
                                "password", "secret123"
                        ))))
                .andExpect(status().isConflict());
    }

    @Test
    void testFullProjectTaskEvidenceReviewDashboardAndAccessControl() throws Exception {
        String ownerToken = registerAndGetToken("Owner Rima", "owner.flow@teamsync.edu", "pass123");
        String studentToken = registerAndGetToken("Student Bob", "bob.flow@teamsync.edu", "pass123");
        String reviewerToken = registerAndGetToken("Reviewer Priya", "priya.flow@teamsync.edu", "pass123");
        String outsiderToken = registerAndGetToken("Outsider Eve", "eve.flow@teamsync.edu", "pass123");

        // Lookup Bob & Priya IDs via login
        Long bobId = objectMapper.readTree(mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "bob.flow@teamsync.edu", "password", "pass123"))))
                .andReturn().getResponse().getContentAsString()).get("user").get("userId").asLong();

        Long priyaId = objectMapper.readTree(mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "priya.flow@teamsync.edu", "password", "pass123"))))
                .andReturn().getResponse().getContentAsString()).get("user").get("userId").asLong();

        // 1. Project Creation
        MvcResult projRes = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "SEPM Capstone",
                                "description", "Build TeamSync",
                                "startDate", LocalDate.now().toString(),
                                "dueDate", LocalDate.now().plusDays(14).toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("SEPM Capstone"))
                .andExpect(jsonPath("$.currentUserRole").value("PROJECT_OWNER"))
                .andReturn();
        Long projectId = objectMapper.readTree(projRes.getResponse().getContentAsString()).get("projectId").asLong();

        // 2. Access restriction: Outsider cannot access private project
        mockMvc.perform(get("/api/projects/" + projectId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        // 3. Add team members (Bob as TEAM_MEMBER, Priya as REVIEWER)
        mockMvc.perform(post("/api/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "userId", bobId,
                                "role", "TEAM_MEMBER"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("TEAM_MEMBER"));

        mockMvc.perform(post("/api/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "priya.flow@teamsync.edu",
                                "role", "REVIEWER"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("REVIEWER"));

        // Non-owner cannot add members
        mockMvc.perform(post("/api/projects/" + projectId + "/members")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "eve.flow@teamsync.edu",
                                "role", "TEAM_MEMBER"
                        ))))
                .andExpect(status().isForbidden());

        // 4. Create and assign task to Bob
        MvcResult taskRes = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", projectId,
                                "assigneeId", bobId,
                                "title", "Implement REST APIs",
                                "description", "Build Spring Boot controllers",
                                "priority", "HIGH",
                                "dueDate", LocalDate.now().plusDays(1).toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assigneeName").value("Student Bob"))
                .andReturn();
        Long taskId = objectMapper.readTree(taskRes.getResponse().getContentAsString()).get("taskId").asLong();

        // Also create an overdue task for dashboard stats verification
        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", projectId,
                                "assigneeId", bobId,
                                "title", "Overdue Literature Review",
                                "priority", "MEDIUM",
                                "dueDate", LocalDate.now().minusDays(2).toString()
                        ))))
                .andExpect(status().isCreated());

        // 5. Bob updates status to IN_PROGRESS and records a blocker, then clears it
        mockMvc.perform(patch("/api/tasks/" + taskId + "/status")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "IN_PROGRESS",
                                "blocked", true,
                                "blockerReason", "Waiting for DB credentials"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.blocked").value(true));

        // 6. Bob submits work evidence -> status becomes SUBMITTED_FOR_REVIEW
        MvcResult evRes = mockMvc.perform(post("/api/tasks/" + taskId + "/evidence")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "description", "Implemented auth and project endpoints",
                                "supportingUrl", "https://github.com/example/teamsync/pull/1"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.submitterName").value("Student Bob"))
                .andReturn();
        Long evidenceId = objectMapper.readTree(evRes.getResponse().getContentAsString()).get("evidenceId").asLong();

        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED_FOR_REVIEW"))
                .andExpect(jsonPath("$.blocked").value(false));

        // 7. Team member cannot review submissions (RBAC check)
        mockMvc.perform(post("/api/evidence/" + evidenceId + "/reviews")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "decision", "APPROVED",
                                "comment", "Self approve attempt"
                        ))))
                .andExpect(status().isForbidden());

        // 8. Reviewer requests revisions
        mockMvc.perform(post("/api/evidence/" + evidenceId + "/reviews")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "decision", "CHANGES_REQUESTED",
                                "comment", "Please add validation tests"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.decision").value("CHANGES_REQUESTED"));

        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVISION_REQUESTED"));

        // 9. Bob updates and resubmits evidence -> back to SUBMITTED_FOR_REVIEW
        mockMvc.perform(put("/api/evidence/" + evidenceId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "description", "Added validation tests and updated PR",
                                "supportingUrl", "https://github.com/example/teamsync/pull/2"
                        ))))
                .andExpect(status().isOk());

        // 10. Reviewer approves submission -> task becomes DONE
        mockMvc.perform(post("/api/evidence/" + evidenceId + "/reviews")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "decision", "APPROVED",
                                "comment", "Looks great!"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.decision").value("APPROVED"));

        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));

        // 11. Dashboard statistics match stored task statuses
        mockMvc.perform(get("/api/dashboard").param("projectId", String.valueOf(projectId))
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjects").value(1))
                .andExpect(jsonPath("$.totalTasks").value(2))
                .andExpect(jsonPath("$.completedTasks").value(1))
                .andExpect(jsonPath("$.pendingTasks").value(1))
                .andExpect(jsonPath("$.overdueTasks").value(1))
                .andExpect(jsonPath("$.completionRate").value(50));

        // 12. Activity history recorded full lifecycle
        mockMvc.perform(get("/api/projects/" + projectId + "/activities")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(6))));

        // 13. Bob received notifications (assignment, review decisions, approaching deadline)
        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        // 14. Profile update and password change
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Student Bob Updated",
                                "course", "B.Tech CSE",
                                "semester", 6,
                                "department", "CSE"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Student Bob Updated"));

        mockMvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "pass123",
                                "newPassword", "newpass456"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "bob.flow@teamsync.edu",
                                "password", "newpass456"
                        ))))
                .andExpect(status().isOk());
    }
}
