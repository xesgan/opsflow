package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.dto.AssignOrderRequest;
import org.example.dto.CreateWorkOrderRequest;
import org.example.dto.WorkOrderResponse;
import org.example.exceptions.WorkOrderNotFoundException;
import org.example.models.WorkOrder;
import org.example.services.WorkOrderService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(
        name = "Work Orders",
        description = "Create, retrieve, assign and manage the lifecycle of work orders."
)
@SecurityRequirement(name = "bearerAuth")
@ApiResponses({
        @ApiResponse(
                responseCode = "401",
                description = "Missing or invalid authentication token",
                content = @Content(
                        mediaType = "application/problem+json",
                        schema = @Schema(implementation = ProblemDetail.class)
                )
        ),
        @ApiResponse(
                responseCode = "403",
                description = "Insufficient permissions",
                content = @Content(
                        mediaType = "application/problem+json",
                        schema = @Schema(implementation = ProblemDetail.class)
                )
        ),
        @ApiResponse(
                responseCode = "500",
                description = "Unexpected internal server error",
                content = @Content(
                        mediaType = "application/problem+json",
                        schema = @Schema(implementation = ProblemDetail.class)
                )
        )
})
public class WorkOrderController {

    final private WorkOrderService workOrderService;

    public WorkOrderController(WorkOrderService workOrderService) {
        this.workOrderService = workOrderService;
    }

    @Operation(
            summary = "Create a work order",
            description = "Creates a new work order with OPEN status. "
                    + "Allowed roles: USER, SUPERVISOR, ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Work order successfully created"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid request body or validation error",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    ))
    })
    @PostMapping("/api/work-orders")
    public WorkOrderResponse postWorkOrder(
            @Valid @RequestBody CreateWorkOrderRequest request) {

        return toResponse(workOrderService.crearWorkOrder(
                request.title(),
                request.description()
        ));
    }

    @Operation(
            summary = "Get a work order by ID",
            description = "Retrieves the details of an existing work order. "
                    + "Allowed roles: USER, SUPERVISOR, ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Work order found"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid UUID",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "404",
                    description = "Work order not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    ))
    })
    @GetMapping("/api/work-orders/{id}")
    public ResponseEntity<WorkOrderResponse> getWorkOrder(
            @PathVariable UUID id) {

        return workOrderService.findWorkOrder(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));
    }

    @Operation(
            summary = "List all work orders",
            description = "Retrieves all registered work orders. "
                    + "Returns an empty list if no work orders exist. "
                    + "Allowed roles: USER, SUPERVISOR, ADMIN."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Work orders successfully retrieved"
    )
    @GetMapping("/api/work-orders")
    public List<WorkOrderResponse> getAllWorkOrders() {

        return workOrderService.findAllWorkOrders().stream()
                .map(this::toResponse)
                .toList();
    }

    @Operation(
            summary = "Assign a work order",
            description = "Assigns a work order to a responsible person. "
                    + "Allowed roles: SUPERVISOR, ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Work order successfully assigned"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid UUID or assignment data",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "404",
                    description = "Work order not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "409",
                    description = "Invalid state transition",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    ))
    })
    @PatchMapping("/api/work-orders/{id}/assignment")
    public ResponseEntity<WorkOrderResponse> assignOrder(
            @PathVariable UUID id,
            @Valid @RequestBody AssignOrderRequest request) {

        return workOrderService.assignWorkOrder(id, request.assignedTo())
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));
    }

    @Operation(
            summary = "Start a work order",
            description = "Transitions a work order to IN_PROGRESS. "
                    + "Allowed roles: USER, SUPERVISOR, ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Work order successfully started"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid UUID",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "404",
                    description = "Work order not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "409",
                    description = "Invalid state transition",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    ))
    })
    @PatchMapping("/api/work-orders/{id}/inprogress")
    public ResponseEntity<WorkOrderResponse> startOrder(
            @PathVariable UUID id) {

        return workOrderService.startOrder(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));
    }

    @Operation(
            summary = "Resolve a work order",
            description = "Transitions a work order to RESOLVED. "
                    + "Allowed roles: USER, SUPERVISOR, ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Work order successfully resolved"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid UUID",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "404",
                    description = "Work order not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "409",
                    description = "Invalid state transition",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    ))
    })
    @PatchMapping("/api/work-orders/{id}/resolve")
    public ResponseEntity<WorkOrderResponse> resolveOrder(
            @PathVariable UUID id) {

        return workOrderService.resolveOrder(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));
    }

    @Operation(
            summary = "Close a work order",
            description = "Transitions a work order to CLOSED. "
                    + "Allowed roles: SUPERVISOR, ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Work order successfully closed"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid UUID",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "404",
                    description = "Work order not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "409",
                    description = "Invalid state transition",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    ))
    })
    @PatchMapping("/api/work-orders/{id}/close")
    public ResponseEntity<WorkOrderResponse> closeOrder(
            @PathVariable UUID id) {

        return workOrderService.closeOrder(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));
    }

    @Operation(
            summary = "Cancel a work order",
            description = "Transitions a work order to CANCELLED. "
                    + "Allowed roles: SUPERVISOR, ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Work order successfully cancelled"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid UUID",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "404",
                    description = "Work order not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "409",
                    description = "Invalid state transition",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    ))
    })
    @PatchMapping("/api/work-orders/{id}/cancel")
    public ResponseEntity<WorkOrderResponse> cancelOrder(
            @PathVariable UUID id) {

        return workOrderService.cancelOrder(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));
    }

    @Operation(
            summary = "Reopen a work order",
            description = "Reopens an existing work order when its current "
                    + "status allows the transition. "
                    + "Allowed roles: SUPERVISOR, ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Work order successfully reopened"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid UUID",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "404",
                    description = "Work order not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )),
            @ApiResponse(responseCode = "409",
                    description = "Invalid state transition",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    ))
    })
    @PatchMapping("/api/work-orders/{id}/reopen")
    public ResponseEntity<WorkOrderResponse> reopenOrder(
            @PathVariable UUID id) {

        return workOrderService.reopenOrder(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));
    }

    // Maps domain entities to API response DTOs.
    private WorkOrderResponse toResponse(WorkOrder workOrder) {

        return new WorkOrderResponse(
                workOrder.getId(),
                workOrder.getTitle(),
                workOrder.getDescription(),
                workOrder.getStatus(),
                workOrder.getCreatedAt(),
                workOrder.getAssignedTo()
        );
    }
}