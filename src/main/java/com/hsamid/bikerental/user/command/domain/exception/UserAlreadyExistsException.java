package com.hsamid.bikerental.user.command.domain.exception;

import com.hsamid.bikerental.common.domain.exception.BusinessException;
import lombok.Getter;

@Getter
public class UserAlreadyExistsException extends BusinessException {

    private final String userId;

    public UserAlreadyExistsException(String userId) {
        super(String.format("User with ID '%s' already exists", userId));
        this.userId = userId;
    }

    @Override
    public String getErrorCode() {
        return "USER_ALREADY_EXISTS";
    }
}
