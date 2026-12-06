package com.example.shop.dto;

import java.util.Objects;

public final class RegistrationRequest {

    private final String fullName;
    private final String email;
    private final String password;
    private final boolean marketingOptIn;

    public RegistrationRequest(String fullName, String email, String password, boolean marketingOptIn) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.marketingOptIn = marketingOptIn;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public boolean isMarketingOptIn() {
        return marketingOptIn;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RegistrationRequest)) return false;
        RegistrationRequest that = (RegistrationRequest) o;
        return marketingOptIn == that.marketingOptIn
                && Objects.equals(fullName, that.fullName)
                && Objects.equals(email, that.email)
                && Objects.equals(password, that.password);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fullName, email, password, marketingOptIn);
    }

    @Override
    public String toString() {
        return "RegistrationRequest{fullName='" + fullName + "', email='" + email
                + "', password='****', marketingOptIn=" + marketingOptIn + "}";
    }
}
