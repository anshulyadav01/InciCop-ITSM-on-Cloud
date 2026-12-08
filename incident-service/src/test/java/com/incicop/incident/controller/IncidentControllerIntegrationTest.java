package com.incicop.incident.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incicop.incident.event.IncidentEventPublisher;
import com.incicop.incident.repository.IncidentActivityRepository;
import com.incicop.incident.repository.IncidentCommentRepository;
import com.incicop.incident.repository.IncidentRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IncidentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private IncidentRepository incidentRepository;
    @Autowired
    private IncidentCommentRepository commentRepository;
    @Autowired
    private IncidentActivityRepository activityRepository;

    @MockBean
    private IncidentEventPublisher eventPublisher;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private String userToken;
    private String otherUserToken;
    private String engineerToken;
    private String secondEngineerToken;

    @BeforeEach
    void setUp() {
        activityRepository.deleteAll();
        commentRepository.deleteAll();
        incidentRepository.deleteAll();

        userToken = issueToken(101L, "alice@incicop.io", "Alice User", "USER");
        otherUserToken = issueToken(102L, "eve@incicop.io", "Eve User", "USER");
        engineerToken = issueToken(201L, "bob@incicop.io", "Bob Engineer", "ENGINEER");
        secondEngineerToken = issueToken(202L, "carl@incicop.io", "Carl Engineer", "ENGINEER");
    }

    @Test
    void fullIncidentLifecycleAndGuardrails() throws Exception {
        // 1. Engineer cannot create an incident
        String createPayload = """
                {
                  "title": "Checkout API returning 502",
                  "description": "Production checkout gateway fails intermittently under load",
                  "priority": "CRITICAL",
                  "initialComment": "Observed in us-east-1 since 10:15 UTC"
                }
                """;

        mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + engineerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isForbidden());

        // 2. User creates incident -> OPEN and unassigned
        MvcResult createResult = mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.incident.status").value("OPEN"))
                .andExpect(jsonPath("$.incident.assignedEngineerId").isEmpty())
                .andExpect(jsonPath("$.comments[0].content").value("Observed in us-east-1 since 10:15 UTC"))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long incidentId = createdJson.get("incident").get("id").asLong();

        // 3. Another user cannot view Alice's incident
        mockMvc.perform(get("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isForbidden());

        // 4. Engineer sees incident in unassigned list
        mockMvc.perform(get("/api/incidents?scope=unassigned")
                        .header("Authorization", "Bearer " + engineerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(incidentId));

        // 5. Engineer picks up incident -> ASSIGNED
        mockMvc.perform(post("/api/incidents/" + incidentId + "/pickup")
                        .header("Authorization", "Bearer " + engineerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incident.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.incident.assignedEngineerId").value(201));
        verify(eventPublisher).publishIncidentAssigned(any());

        // 6. Second engineer attempting to pick up already assigned incident gets 409 Conflict
        mockMvc.perform(post("/api/incidents/" + incidentId + "/pickup")
                        .header("Authorization", "Bearer " + secondEngineerToken))
                .andExpect(status().isConflict());

        // 7. Invalid transition ASSIGNED -> RESOLVED is rejected
        mockMvc.perform(post("/api/incidents/" + incidentId + "/resolve")
                        .header("Authorization", "Bearer " + engineerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionComment\": \"Skipping progress\"}"))
                .andExpect(status().isConflict());

        // 8. Assigned engineer starts investigation -> IN_PROGRESS
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + engineerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incident.status").value("IN_PROGRESS"));

        // 9. User adds a follow-up comment
        mockMvc.perform(post("/api/incidents/" + incidentId + "/comments")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"Any update on root cause?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorRole").value("USER"));

        // 10. Engineer resolves incident with mandatory resolution comment -> RESOLVED
        mockMvc.perform(post("/api/incidents/" + incidentId + "/resolve")
                        .header("Authorization", "Bearer " + engineerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionComment\": \"Increased upstream keepalive timeout and verified 200 OK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incident.status").value("RESOLVED"))
                .andExpect(jsonPath("$.incident.resolvedAt").isNotEmpty());
        verify(eventPublisher).publishIncidentResolved(any());

        // 11. Invalid transition RESOLVED -> IN_PROGRESS is rejected
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + engineerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"IN_PROGRESS\"}"))
                .andExpect(status().isConflict());

        // 12. User sees resolved status, comments, and full activity history
        mockMvc.perform(get("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incident.status").value("RESOLVED"))
                .andExpect(jsonPath("$.incident.assignedEngineerName").value("Bob Engineer"))
                .andExpect(jsonPath("$.comments.length()").value(3))
                .andExpect(jsonPath("$.activities.length()").value(5));
    }

    private String issueToken(Long userId, String email, String fullName, String role) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("userId", userId)
                .claim("email", email)
                .claim("fullName", fullName)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000L))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
