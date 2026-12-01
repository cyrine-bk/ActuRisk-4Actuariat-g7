package com.awd.billing.exception;

public class PaymentRefusedException extends RuntimeException {
    public PaymentRefusedException(String message) { super(message); }
}
