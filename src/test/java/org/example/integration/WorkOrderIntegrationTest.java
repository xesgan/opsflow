package org.example.integration;

import org.example.models.User;
import org.example.models.UserRole;
import org.example.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.docker.compose.enabled=false",
        "spring.profiles.active=test",
        "opsflow.jwt.secret=" +
                "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
})
@AutoConfigureMockMvc
@Testcontainers
class WorkOrderIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {

        if (!userRepository.existsByUsername("integration-admin")) {

            userRepository.save(new User(
                    "integration-admin",
                    passwordEncoder.encode("test-password"),
                    UserRole.ADMIN
            ));
        }
    }

    private String login() throws Exception {

        String response = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "integration-admin",
                                            "password": "test-password"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response)
                .get("accessToken")
                .asText();
    }

    @Test
    void shouldCreateAndRetrievePersistedWorkOrder() throws Exception {

        String token = login();

        String response = mockMvc.perform(
                        post("/api/work-orders")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "title": "Integration test",
                                            "description": "Verify PostgreSQL persistence"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = objectMapper.readTree(response)
                .get("id")
                .asText();

        mockMvc.perform(
                        get("/api/work-orders/" + id)
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Integration test"))
                .andExpect(jsonPath("$.description")
                        .value("Verify PostgreSQL persistence"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {

        mockMvc.perform(get("/api/work-orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnNotFoundForMissingWorkOrder() throws Exception {

        String token = login();
        UUID id = UUID.randomUUID();

        mockMvc.perform(
                        get("/api/work-orders/" + id)
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldAuthenticatePersistedUser() throws Exception {

        String token = login();

        assertFalse(token.isBlank());
    }

    @Test
    void shouldCompleteWorkOrderLifecycle() throws Exception {

        String token = login();
        String authorization = "Bearer " + token;

        // Create
        String response = mockMvc.perform(
                        post("/api/work-orders")
                                .header("Authorization", authorization)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "title": "Lifecycle integration test",
                                        "description": "Verify complete workflow"
                                    }
                                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = objectMapper.readTree(response)
                .get("id")
                .asText();

        String url = "/api/work-orders/" + id;

        // Assign
        mockMvc.perform(
                        patch(url + "/assignment")
                                .header("Authorization", authorization)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "assignedTo": "Technician 01"
                                    }
                                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedTo").value("Technician 01"));

        // Start
        mockMvc.perform(
                        patch(url + "/inprogress")
                                .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        // Resolve
        mockMvc.perform(
                        patch(url + "/resolve")
                                .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Close
        mockMvc.perform(
                        patch(url + "/close")
                                .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        // Verify persisted final state
        mockMvc.perform(
                        get(url)
                                .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.assignedTo").value("Technician 01"));
    }

    @Test
    void shouldPreserveStateWhenTransitionIsInvalid() throws Exception {

        String authorization = "Bearer " + login();

        String response = mockMvc.perform(
                        post("/api/work-orders")
                                .header("Authorization", authorization)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "title": "Transaction test",
                                        "description": "Verify state consistency"
                                    }
                                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = objectMapper.readTree(response)
                .get("id")
                .asText();

        String url = "/api/work-orders/" + id;

        // Attempt an invalid transition: OPEN -> CLOSED
        mockMvc.perform(
                        patch(url + "/close")
                                .header("Authorization", authorization))
                .andExpect(status().isConflict());

        // Verify that the persisted state remains unchanged
        mockMvc.perform(
                        get(url)
                                .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.assignedTo").isEmpty());
    }

    @Test
    void shouldExposeHealthWithoutAuthentication() throws Exception {

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void shouldReportApplicationLiveness() throws Exception {

        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldReportApplicationReadiness() throws Exception {

        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldRejectAccessToSensitiveActuatorEndpoint() throws Exception {

        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isUnauthorized());
    }
}