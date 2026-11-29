package org.example.exceptions;

public class InvalidWorkOrderArgumentException extends IllegalArgumentException {
    public InvalidWorkOrderArgumentException(String message) {
        super(message);
    }
}
