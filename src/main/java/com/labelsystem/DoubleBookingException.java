package com.labsystem.exceptions;

/**
 * Thrown when a resource already has a confirmed
 * booking that overlaps with the requested time slot.
 */
public class DoubleBookingException extends Exception {

    public DoubleBookingException(String message) {
        super(message);
    }

    public DoubleBookingException(String message, Throwable cause) {
        super(message, cause);
    }
}
