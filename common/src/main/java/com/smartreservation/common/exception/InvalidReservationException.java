package com.smartreservation.common.exception;

public class InvalidReservationException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public InvalidReservationException(String message) {
        super(message);
    }
}