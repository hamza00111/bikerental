package com.hsamid.bikerental.auth.domain;

import com.hsamid.bikerental.common.valueobjects.user.UserRole;

import java.util.List;

public record AccessTokenClaims(
        String userId,
        String email,
        List<UserRole> roles
) {
}
