package com.smartreservation.client;

/** The remote service cannot be reached. Unchecked, so the gateway maps it to HTTP 503. */
public class RemoteServiceUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RemoteServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}