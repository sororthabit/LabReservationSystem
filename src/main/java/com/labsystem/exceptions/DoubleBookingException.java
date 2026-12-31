package com.labsystem.exceptions;


public class DoubleBookingException extends Exception {

    public DoubleBookingException(String message) {
        super(message);
    }

    public DoubleBookingException(String message, Throwable cause) {
        super(message, cause);
    }
}
