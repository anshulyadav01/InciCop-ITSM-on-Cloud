package com.incicop.notification.controller;

import com.incicop.notification.event.IncidentAssignedEvent;
import com.incicop.notification.event.IncidentResolvedEvent;
import com.incicop.notification.repository.NotificationRepository;
import com.incicop.notification.service.NotificationService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private NotificationRepository notificationRepository;
    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private String reporterToken;
    private String engineerToken;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
        reporterToken = issueToken(10L, "alice@incicop.io", "Alice", "USER");
        engineerToken = issueToken(20L, "bob@incicop.io", "Bob", "ENGINEER");
    }

    @Test
    void notificationsAreCreatedIdempotentlyAndReadableByRecipient() throws Exception {
        IncidentAssignedEvent assigned = new IncidentAssignedEvent(
                "evt-100", "INCIDENT_ASSIGNED", 1L, "API 500", "CRITICAL", 10L, "Alice", 20L, "Bob", Instant.now()
        );
        notificationService.handleIncidentAssigned(assigned);
        notificationService.handleIncidentAssigned(assigned); // duplicate ignored

        notificationService.handleIncidentResolved(new IncidentResolvedEvent(
                "evt-101", "INCIDENT_RESOLVED", 1L, "API 500", "CRITICAL", 10L, 20L, "Bob", "Resolved", Instant.now()
        ));

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.unreadCount").value(2));

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + engineerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.unreadCount").value(1));

        mockMvc.perform(patch("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(2));

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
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
