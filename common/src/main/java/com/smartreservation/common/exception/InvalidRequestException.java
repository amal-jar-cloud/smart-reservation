package com.smartreservation.common.exception;

/** Input failed a rule that is not about reservations (for example, an empty name or a weak password). */
public class InvalidRequestException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public InvalidRequestException(String message) {
        super(message);
    }
}