package com.smartreservation.common.exception;

public class UserNotFoundException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public UserNotFoundException(String message) {
        super(message);
    }
}