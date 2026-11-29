package org.example.exceptions;

import java.util.UUID;

public class WorkOrderNotFoundException extends RuntimeException{

    public WorkOrderNotFoundException(UUID id) {
        super("Work order with ID " + id + " not found");
    }
}
