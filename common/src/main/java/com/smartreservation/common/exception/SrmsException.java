package com.smartreservation.common.exception;

/**
 * Base class of all business errors. It is a checked exception on purpose:
 * it crosses the RMI boundary (it is Serializable like every Throwable)
 * and callers are forced to handle it.
 */
public class SrmsException extends Exception {

    private static final long serialVersionUID = 1L;

    public SrmsException(String message) {
        super(message);
    }
}