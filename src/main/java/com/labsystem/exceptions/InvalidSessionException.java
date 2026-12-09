package com.labsystem.exceptions;

/**
 * Thrown when a client session is invalid,
 * expired, or cannot be authenticated.
 */
public class InvalidSessionException extends Exception {

    public InvalidSessionException(String message) {
        super(message);
    }

    public InvalidSessionException(String message, Throwable cause) {
        super(message, cause);
    }
}
