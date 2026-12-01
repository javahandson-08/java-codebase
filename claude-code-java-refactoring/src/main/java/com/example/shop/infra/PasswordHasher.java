package com.example.shop.infra;

public interface PasswordHasher {
    String hash(String rawPassword);
}
