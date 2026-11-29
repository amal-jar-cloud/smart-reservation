package com.smartreservation.common.dto;

import java.io.Serializable;

public record RegisterUserCommand(String email, String passwordHash, String fullName) implements Serializable {
}