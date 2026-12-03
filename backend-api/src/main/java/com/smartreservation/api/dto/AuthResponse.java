package com.smartreservation.api.dto;

/** Returned by register and login. Send the token back as 'Authorization: Bearer <token>'. */
public record AuthResponse(String token, long userId, String email, String fullName, String role) {
}