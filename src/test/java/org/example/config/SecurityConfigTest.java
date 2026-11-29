package org.example.config;

import org.example.controller.WorkOrderController;
import org.example.security.SecurityAccessDeniedHandler;
import org.example.security.SecurityAuthenticationEntryPoint;
import org.example.services.WorkOrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WorkOrderController.class)
@Import({
        SecurityConfig.class,
        SecurityAuthenticationEntryPoint.class,
        SecurityAccessDeniedHandler.class
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WorkOrderService workOrderService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {

        mockMvc.perform(get("/api/work-orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail")
                        .value("Authentication required or invalid token"));

        verifyNoInteractions(workOrderService);
    }

    @Test
    void shouldAllowAuthenticatedRequest() throws Exception {

        when(workOrderService.findAllWorkOrders())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/work-orders")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_USER")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(workOrderService).findAllWorkOrders();
    }

    @Test
    void shouldRejectInvalidToken() throws Exception {

        when(jwtDecoder.decode("invalid-token"))
                .thenThrow(new BadJwtException("Simulated invalid token"));

        mockMvc.perform(get("/api/work-orders")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        "WWW-Authenticate",
                        "Bearer error=\"invalid_token\""))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail")
                        .value("Authentication required or invalid token"));

        verifyNoInteractions(workOrderService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER", "SUPERVISOR", "ADMIN"})
    void shouldAllowAllRolesToReadWorkOrders(String role)
            throws Exception {

        when(workOrderService.findAllWorkOrders())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/work-orders")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_" + role))))
                .andExpect(status().isOk());

        verify(workOrderService).findAllWorkOrders();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "assignment",
            "close",
            "cancel",
            "reopen"
    })
    void shouldRejectRestrictedOperationsForUser(String operation)
            throws Exception {

        UUID id = UUID.randomUUID();

        mockMvc.perform(patch("/api/work-orders/" + id + "/" + operation)
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(
                        "application/problem+json"))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value(
                        "You do not have permission to perform this operation"));

        verifyNoInteractions(workOrderService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SUPERVISOR", "ADMIN"})
    void shouldAllowPrivilegedRolesToAssignWorkOrders(String role)
            throws Exception {

        UUID id = UUID.randomUUID();

        when(workOrderService.assignWorkOrder(id, "Technician 01"))
                .thenReturn(Optional.empty());

        mockMvc.perform(patch("/api/work-orders/" + id + "/assignment")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_" + role)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "assignedTo": "Technician 01"
                            }
                            """))
                .andExpect(status().isNotFound());

        verify(workOrderService).assignWorkOrder(id, "Technician 01");
    }

    @Test
    void shouldRejectUnknownRole() throws Exception {

        mockMvc.perform(get("/api/work-orders")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_UNKNOWN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(workOrderService);
    }

    @Test
    void shouldDenyUnconfiguredEndpoints() throws Exception {

        mockMvc.perform(get("/api/unknown")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(workOrderService);
    }
}