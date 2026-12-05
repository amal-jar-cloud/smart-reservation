package com.smartreservation.api.controller;

import com.smartreservation.api.dto.AuthResponse;
import com.smartreservation.api.dto.LoginRequest;
import com.smartreservation.api.dto.RegisterRequest;
import com.smartreservation.api.exception.UnauthorizedException;
import com.smartreservation.api.security.AuthenticatedUser;
import com.smartreservation.api.security.JwtService;
import com.smartreservation.client.UserClient;
import com.smartreservation.common.dto.RegisterUserCommand;
import com.smartreservation.common.dto.UserCredentialsDto;
import com.smartreservation.common.dto.UserDto;
import com.smartreservation.common.enums.UserRole;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.exception.UserNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserClient users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwt;

    public AuthController(UserClient users, PasswordEncoder passwordEncoder, JwtService jwt) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwt = jwt;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) throws SrmsException {
        String email = normalise(request.email());
        UserDto created = users.register(new RegisterUserCommand(
                email, passwordEncoder.encode(request.password()), request.fullName().trim(), request.category()));
        return response(created.id(), created.email(), created.fullName(), created.role().name());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) throws SrmsException {
        UserCredentialsDto creds;
        try {
            creds = users.findCredentialsByEmail(normalise(request.email()));
        } catch (UserNotFoundException e) {
            // Same message as a wrong password, so the API does not reveal which emails exist.
            throw new UnauthorizedException("Invalid email or password");
        }
        if (!passwordEncoder.matches(request.password(), creds.passwordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return response(creds.id(), creds.email(), creds.fullName(), creds.role().name());
    }

    @GetMapping("/me")
    public UserDto me(HttpServletRequest http) throws SrmsException {
        return users.getById(AuthenticatedUser.from(http).userId());
    }

    private AuthResponse response(long id, String email, String fullName, String role) {
        return new AuthResponse(jwt.issue(id, email, UserRole.valueOf(role)), id, email, fullName, role);
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}