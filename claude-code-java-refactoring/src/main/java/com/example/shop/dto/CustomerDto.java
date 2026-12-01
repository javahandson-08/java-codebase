package com.example.shop.dto;

import java.util.Objects;

public final class CustomerDto {

    private final Long id;
    private final String fullName;
    private final String email;

    public CustomerDto(Long id, String fullName, String email) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CustomerDto)) return false;
        CustomerDto that = (CustomerDto) o;
        return Objects.equals(id, that.id)
                && Objects.equals(fullName, that.fullName)
                && Objects.equals(email, that.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, fullName, email);
    }

    @Override
    public String toString() {
        return "CustomerDto{id=" + id + ", fullName='" + fullName + "', email='" + email + "'}";
    }
}
