package com.smartreservation.common.exception;

public class ForbiddenOperationException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public ForbiddenOperationException(String message) {
        super(message);
    }
}