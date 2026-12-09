package com.labsystem.exceptions;

/**
 * Thrown when a resource cannot be booked because
 * it is under maintenance or out of service.
 */
public class ResourceUnavailableException extends Exception {

    public ResourceUnavailableException(String message) {
        super(message);
    }

    public ResourceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
