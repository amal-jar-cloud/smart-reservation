package com.smartreservation.common.exception;

public class ResourceNotFoundException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}