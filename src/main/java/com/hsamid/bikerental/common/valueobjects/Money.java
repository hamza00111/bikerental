package com.hsamid.bikerental.common.valueobjects;

public record Money(Double amount, String currency) {

    public static Money of (Double amount, String currency) {
        return new Money(amount, currency);
    }
}
