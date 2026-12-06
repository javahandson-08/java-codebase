package com.example.shop.infra;

public class MailException extends RuntimeException {
    public MailException(String message) {
        super(message);
    }
}
