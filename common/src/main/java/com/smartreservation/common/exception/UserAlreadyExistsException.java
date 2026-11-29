package com.smartreservation.common.exception;

public class UserAlreadyExistsException extends SrmsException {

    private static final long serialVersionUID = 1L;

    public UserAlreadyExistsException(String message) {
        super(message);
    }
}