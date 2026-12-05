package com.smartreservation.api.exception;

import com.smartreservation.client.RemoteServiceUnavailableException;
import com.smartreservation.common.exception.ForbiddenOperationException;
import com.smartreservation.common.exception.InvalidRequestException;
import com.smartreservation.common.exception.InvalidReservationException;
import com.smartreservation.common.exception.ReservationConflictException;
import com.smartreservation.common.exception.ReservationNotFoundException;
import com.smartreservation.common.exception.ResourceNotFoundException;
import com.smartreservation.common.exception.ResourceUnavailableException;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.exception.UserAlreadyExistsException;
import com.smartreservation.common.exception.UserNotFoundException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Translates business, validation, auth and network errors into HTTP status codes. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SrmsException.class)
    public ResponseEntity<ApiError> handleBusiness(SrmsException e) {
        return respond(statusFor(e), e.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException e) {
        return respond(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(RemoteServiceUnavailableException.class)
    public ResponseEntity<ApiError> handleUnavailable(RemoteServiceUnavailableException e) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException e) {
        FieldError error = e.getBindingResult().getFieldError();
        String message = error == null ? "Invalid request" : error.getField() + " " + error.getDefaultMessage();
        return respond(HttpStatus.BAD_REQUEST, message);
    }

    private static HttpStatus statusFor(SrmsException e) {
        if (e instanceof ReservationConflictException
                || e instanceof ResourceUnavailableException
                || e instanceof UserAlreadyExistsException) {
            return HttpStatus.CONFLICT;
        }
        if (e instanceof ReservationNotFoundException
                || e instanceof ResourceNotFoundException
                || e instanceof UserNotFoundException) {
            return HttpStatus.NOT_FOUND;
        }
        if (e instanceof ForbiddenOperationException) {
            return HttpStatus.FORBIDDEN;
        }
        if (e instanceof InvalidReservationException || e instanceof InvalidRequestException) {
            return HttpStatus.BAD_REQUEST;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private static ResponseEntity<ApiError> respond(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message, Instant.now()));
    }
}