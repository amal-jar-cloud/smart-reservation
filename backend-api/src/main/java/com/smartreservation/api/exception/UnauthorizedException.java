package com.smartreservation.api.exception;

/** No valid token, or wrong credentials. Mapped to HTTP 401. */
public class UnauthorizedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UnauthorizedException(String message) {
        super(message);
    }
}