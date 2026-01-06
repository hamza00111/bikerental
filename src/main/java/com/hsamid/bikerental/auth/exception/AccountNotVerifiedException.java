package com.hsamid.bikerental.auth.exception;

public class AccountNotVerifiedException extends RuntimeException {
    public AccountNotVerifiedException() {
        super("Account not verified. Check Email!");
    }
}
