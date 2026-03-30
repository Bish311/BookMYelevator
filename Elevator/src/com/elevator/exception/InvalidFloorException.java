package com.elevator.exception;

public class InvalidFloorException extends ElevatorException {
    private static final long serialVersionUID = 1L;

    public InvalidFloorException(String message) {
        super(message);
    }

    public InvalidFloorException(String message, Throwable cause) {
        super(message, cause);
    }
}
