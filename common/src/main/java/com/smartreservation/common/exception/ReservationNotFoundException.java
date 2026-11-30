package com.smartreservation.common.exception;

public class ReservationNotFoundException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public ReservationNotFoundException(String message) {
        super(message);
    }
}