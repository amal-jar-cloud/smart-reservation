package com.smartreservation.common.dto;

import com.smartreservation.common.enums.UserRole;
import java.io.Serializable;

public record UserDto(long id, String email, String fullName, UserRole role) implements Serializable {
}