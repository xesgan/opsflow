package org.example.services;

import org.example.models.WorkOrder;
import org.example.repositories.WorkOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class WorkOrderService {

    private static final Logger logger =
            LoggerFactory.getLogger(WorkOrderService.class);

    private final WorkOrderRepository workOrderRepository;

    public WorkOrderService(WorkOrderRepository workOrderRepository) {
        this.workOrderRepository = workOrderRepository;
    }

    public WorkOrder crearWorkOrder(String title, String description) {
        WorkOrder workOrder = new WorkOrder(title, description);
        workOrderRepository.save(workOrder);
        logger.info("Work order created: id={}", workOrder.getId());
        return workOrder;
    }

    @Transactional(readOnly = true)
    public Optional<WorkOrder> findWorkOrder(UUID id) {
        return workOrderRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<WorkOrder> findAllWorkOrders() {
        return workOrderRepository.findAll();
    }

    public Optional<WorkOrder> assignWorkOrder(UUID id, String assignedTo) {
        Optional<WorkOrder> order = findWorkOrder(id);
        if (order.isEmpty()) {
            return Optional.empty();
        }
        WorkOrder workOrder = order.get();
        workOrder.assign(assignedTo);
        WorkOrder savedOrder = workOrderRepository.save(workOrder);
        logger.info("Work order assigned: id={}", id);
        return Optional.of(savedOrder);
    }

    public Optional<WorkOrder> startOrder(UUID id) {
        Optional<WorkOrder> order = findWorkOrder(id);
        if (order.isEmpty()) {
            return Optional.empty();
        }
        WorkOrder workOrder = order.get();
        workOrder.inProgress();
        WorkOrder savedOrder = workOrderRepository.save(workOrder);
        logger.info("Work order started: id={}", id);
        return Optional.of(savedOrder);
    }

    public Optional<WorkOrder> resolveOrder(UUID id) {
        Optional<WorkOrder> order = findWorkOrder(id);
        if (order.isEmpty()) {
            return Optional.empty();
        }
        WorkOrder workOrder = order.get();
        workOrder.resolve();
        WorkOrder savedOrder = workOrderRepository.save(workOrder);
        logger.info("Work order resolved: id={}", id);
        return Optional.of(savedOrder);
    }

    public Optional<WorkOrder> closeOrder(UUID id) {
        Optional<WorkOrder> order = findWorkOrder(id);
        if (order.isEmpty()) {
            return Optional.empty();
        }
        WorkOrder workOrder = order.get();
        workOrder.close();
        WorkOrder savedOrder = workOrderRepository.save(workOrder);
        logger.info("Work order closed: id={}", id);
        return Optional.of(savedOrder);
    }

    public Optional<WorkOrder> cancelOrder(UUID id) {
        Optional<WorkOrder> order = findWorkOrder(id);
        if (order.isEmpty()) {
            return Optional.empty();
        }
        WorkOrder workOrder = order.get();
        workOrder.cancel();
        WorkOrder savedOrder = workOrderRepository.save(workOrder);
        logger.info("Work order cancelled: id={}", id);
        return Optional.of(savedOrder);
    }

    public Optional<WorkOrder> reopenOrder(UUID id) {
        Optional<WorkOrder> order = findWorkOrder(id);
        if(order.isEmpty()){
            return Optional.empty();
        }
        WorkOrder workOrder = order.get();
        workOrder.reopen();
        WorkOrder savedOrder = workOrderRepository.save(workOrder);
        logger.info("Work order reopened: id={}", id);
        return Optional.of(savedOrder);
    }
}
