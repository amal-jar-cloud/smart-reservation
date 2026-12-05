package com.smartreservation.common.dto;

import com.smartreservation.common.enums.UserRole;
import java.io.Serializable;

/** Returned only to the gateway so it can verify the password hash. Never sent to the browser. */
public record UserCredentialsDto(long id, String email, String passwordHash, String fullName, UserRole role)
        implements Serializable {
}