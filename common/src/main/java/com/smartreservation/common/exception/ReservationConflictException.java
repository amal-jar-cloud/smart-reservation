package com.smartreservation.common.exception;

public class ReservationConflictException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public ReservationConflictException(String message) {
        super(message);
    }
}