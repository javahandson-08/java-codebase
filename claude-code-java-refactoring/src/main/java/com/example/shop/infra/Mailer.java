package com.example.shop.infra;

public interface Mailer {
    void send(String to, String subject, String body);
}
