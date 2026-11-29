package org.example.exceptions;

public class InvalidWorkOrderStateException extends IllegalStateException {
    public InvalidWorkOrderStateException(String message) {
        super(message);
    }
}
