package com.smartreservation.common.dto;

import com.smartreservation.common.enums.UserCategory;
import java.io.Serializable;

public record RegisterUserCommand(String email, String passwordHash, String fullName, UserCategory category)
        implements Serializable {
}