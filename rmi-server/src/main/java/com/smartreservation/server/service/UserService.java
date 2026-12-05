package com.smartreservation.server.service;

import com.smartreservation.common.dto.RegisterUserCommand;
import com.smartreservation.common.dto.UserCredentialsDto;
import com.smartreservation.common.dto.UserDto;
import com.smartreservation.common.enums.UserCategory;
import com.smartreservation.common.enums.UserRole;
import com.smartreservation.common.exception.InvalidRequestException;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.exception.UserAlreadyExistsException;
import com.smartreservation.common.exception.UserNotFoundException;
import com.smartreservation.server.db.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;

/** User accounts. Passwords arrive already hashed; this class never sees a plain password. */
public class UserService {

    /** PostgreSQL SQLSTATE for a unique constraint violation. */
    private static final String UNIQUE_VIOLATION = "23505";

    public UserDto register(RegisterUserCommand cmd) throws SrmsException {
        if (cmd == null || blank(cmd.email()) || blank(cmd.passwordHash()) || blank(cmd.fullName())) {
            throw new InvalidRequestException("Email, password and name are required");
        }
        String email = cmd.email().trim().toLowerCase(Locale.ROOT);
        String fullName = cmd.fullName().trim();
        UserCategory category = cmd.category() == null ? UserCategory.STUDENT : cmd.category();
        // The role is never taken from the caller: every new account is a USER.
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO users (email, password_hash, full_name, category)"
                             + " VALUES (?, ?, ?, ?) RETURNING id, role")) {
            ps.setString(1, email);
            ps.setString(2, cmd.passwordHash());
            ps.setString(3, fullName);
            ps.setString(4, category.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new UserDto(rs.getLong("id"), email, fullName, UserRole.valueOf(rs.getString("role")));
            }
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new UserAlreadyExistsException("Email is already registered");
            }
            throw dbError(e);
        }
    }

    public UserCredentialsDto findCredentialsByEmail(String email) throws SrmsException {
        if (blank(email)) {
            throw new UserNotFoundException("No user with that email");
        }
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, email, password_hash, full_name, role FROM users WHERE email = ?")) {
            ps.setString(1, email.trim().toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new UserNotFoundException("No user with that email");
                }
                return new UserCredentialsDto(
                        rs.getLong("id"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getString("full_name"),
                        UserRole.valueOf(rs.getString("role")));
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public UserDto getById(long id) throws SrmsException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, email, full_name, role FROM users WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new UserNotFoundException("User " + id + " does not exist");
                }
                return new UserDto(
                        rs.getLong("id"),
                        rs.getString("email"),
                        rs.getString("full_name"),
                        UserRole.valueOf(rs.getString("role")));
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static SrmsException dbError(SQLException e) {
        return new SrmsException("Database error: " + e.getMessage());
    }
}