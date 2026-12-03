package com.smartreservation.server.rmi;

import com.smartreservation.common.dto.RegisterUserCommand;
import com.smartreservation.common.dto.UserCredentialsDto;
import com.smartreservation.common.dto.UserDto;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.UserRemoteService;
import com.smartreservation.server.service.UserService;

/** Thin RMI adapter. Stateless, so it is safe for concurrent RMI calls. */
public class UserRemoteServiceImpl implements UserRemoteService {

    private final UserService users = new UserService();

    @Override
    public UserDto register(RegisterUserCommand command) throws SrmsException {
        return users.register(command);
    }

    @Override
    public UserCredentialsDto findCredentialsByEmail(String email) throws SrmsException {
        return users.findCredentialsByEmail(email);
    }

    @Override
    public UserDto getById(long userId) throws SrmsException {
        return users.getById(userId);
    }
}