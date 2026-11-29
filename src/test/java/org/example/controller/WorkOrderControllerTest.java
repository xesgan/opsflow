package org.example.controller;

import org.example.models.WorkOrder;
import org.example.services.WorkOrderService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WorkOrderController.class)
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

//    @Test
//    void shouldReturnWorkOrderWhenCreationIsSuccessful() throws Exception {
//        String title = "Testing creation";
//        String description = "Testing successful creation";
//
//        Mockito.when(workOrderService.crearWorkOrder(title, description))
//                .thenReturn(Optional.of(workOrder));
//
//
//    }
}
