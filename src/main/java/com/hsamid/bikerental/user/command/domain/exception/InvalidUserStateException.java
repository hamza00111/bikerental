package com.hsamid.bikerental.user.command.domain.exception;

import com.hsamid.bikerental.common.domain.exception.BusinessException;

public class InvalidUserStateException extends BusinessException {

    public InvalidUserStateException(String message) {
        super(message);
    }

    @Override
    public String getErrorCode() {
        return "INVALID_USER_STATE";
    }
}
