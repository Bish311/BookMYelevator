package com.elevator.exception;

public class NoCarAvailableException extends ElevatorException {
    private static final long serialVersionUID = 1L;

    public NoCarAvailableException(String message) {
        super(message);
    }

    public NoCarAvailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
