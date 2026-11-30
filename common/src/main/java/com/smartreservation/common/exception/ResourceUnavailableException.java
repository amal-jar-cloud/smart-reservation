package com.smartreservation.common.exception;

public class ResourceUnavailableException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public ResourceUnavailableException(String message) {
        super(message);
    }
}