package org.example.controller;

import org.example.exceptions.InvalidWorkOrderArgumentException;
import org.example.exceptions.InvalidWorkOrderStateException;
import org.example.models.WorkOrder;
import org.example.services.WorkOrderService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WorkOrderController.class)
@AutoConfigureMockMvc(addFilters = false)
public class WorkOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WorkOrderService workOrderService;

    @Test
    void shouldReturnBadRequestWhenUuidIsInvalid() throws Exception {
        mockMvc.perform(get("/api/work-orders/1234"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Invalid request parameter type"));
    }

    @Test
    void shouldReturnNotFoundWhenWorkOrderDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();

        Mockito.when(workOrderService.findWorkOrder(id))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/work-orders/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail")
                        .value("Work order with ID " + id + " not found"));
    }

    @Test
    void shouldReturnBadRequestWhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Test\", \"description\": }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Malformed or unreadable request body"));
    }

    @Test
    void shouldReturnBadRequestWhenTitleIsBlank() throws Exception {
        mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"\", \"description\": \"Testing validation\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Request validation failed"))
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").doesNotExist());
    }

    @Test
    void shouldReturnMultipleValidationErrors() throws Exception {
        mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"\", \"description\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Request validation failed"))
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists());
    }

    @Test
    void shouldReturnMethodNotAllowed() throws Exception {
        mockMvc.perform(put("/api/work-orders"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.detail")
                        .value("Method 'PUT' is not supported."));
    }

    @Test
    void shouldReturnUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("This is not JSON"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status")
                        .value(415))
                .andExpect(jsonPath("$.title")
                        .value("Unsupported Media Type"));
    }

    @Test
    void shouldReturnWorkOrderWhenCreationIsSuccessful() throws Exception {

        String title = "Testing creation";
        String description = "Testing successful creation";

        WorkOrder workOrder = new WorkOrder(title, description);

        Mockito.when(workOrderService.crearWorkOrder(title, description))
                .thenReturn(workOrder);

        mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Testing creation",
                                    "description": "Testing successful creation"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(workOrder.getId().toString()))
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.description").value(description))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.assignedTo").hasJsonPath());

        Mockito.verify(workOrderService).crearWorkOrder(title, description);
    }

    @Test
    void shouldReturnConflictWhenStateTransitionIsInvalid() throws Exception {

        UUID id = UUID.randomUUID();

        String message = "Solo se pueden cerrar las órdenes resueltas";

        Mockito.when(workOrderService.closeOrder(id))
                .thenThrow(new InvalidWorkOrderStateException(message));

        mockMvc.perform(patch("/api/work-orders/{id}/close", id))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));

        Mockito.verify(workOrderService).closeOrder(id);
    }

    @Test
    void shouldReturnBadRequestWhenDomainArgumentIsInvalid() throws Exception {

        UUID id = UUID.randomUUID();

        String assignedTo = "John";
        String message = "El responsable no es válido";

        Mockito.when(workOrderService.assignWorkOrder(id, assignedTo))
                .thenThrow(new InvalidWorkOrderArgumentException(message));

        mockMvc.perform(patch("/api/work-orders/{id}/assignment", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "assignedTo": "John"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(message));

        Mockito.verify(workOrderService).assignWorkOrder(id, assignedTo);
    }

    @Test
    void shouldReturnInternalServerErrorWithoutExposingInternalDetails() throws Exception {

        UUID id = UUID.randomUUID();

        String internalMessage = "Simulated internal database failure";

        Mockito.when(workOrderService.findWorkOrder(id))
                .thenThrow(new IllegalStateException(internalMessage));

        mockMvc.perform(get("/api/work-orders/{id}", id))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
                .andExpect(jsonPath("$.stackTrace").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.exception").doesNotHaveJsonPath())
                .andExpect(content().string(
                        org.hamcrest.Matchers.not(
                                org.hamcrest.Matchers.containsString(internalMessage)
                        )
                ));
    }
}
