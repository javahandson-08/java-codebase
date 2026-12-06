package com.example.shop.customer;

public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
