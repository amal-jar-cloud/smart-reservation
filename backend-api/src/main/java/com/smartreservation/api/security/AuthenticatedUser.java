package com.smartreservation.api.security;

import com.smartreservation.api.exception.UnauthorizedException;
import com.smartreservation.common.exception.ForbiddenOperationException;
import jakarta.servlet.http.HttpServletRequest;

/** The caller, taken from a verified JWT. Identity never comes from the request body. */
public record AuthenticatedUser(long userId, String role) {

    public static AuthenticatedUser from(HttpServletRequest request) {
        if (request.getAttribute(JwtAuthenticationFilter.ATTRIBUTE) instanceof AuthenticatedUser user) {
            return user;
        }
        throw new UnauthorizedException("Login required: send the header 'Authorization: Bearer <token>'");
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public AuthenticatedUser requireAdmin() throws ForbiddenOperationException {
        if (!isAdmin()) {
            throw new ForbiddenOperationException("Only administrators can do this");
        }
        return this;
    }
}