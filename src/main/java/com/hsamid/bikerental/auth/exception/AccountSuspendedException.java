package com.hsamid.bikerental.auth.exception;

public class AccountSuspendedException extends RuntimeException {
    public AccountSuspendedException() {
        super("Account suspended. Contact support!");
    }
}
