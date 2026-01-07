package com.hsamid.bikerental.common.security;

public interface EncodePassword {

    String encode(String password);

    boolean matches(String rawPassword, String encodedPassword);
}
