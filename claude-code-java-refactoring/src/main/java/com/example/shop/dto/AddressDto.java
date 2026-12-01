package com.example.shop.dto;

import java.util.Objects;

public final class AddressDto {

    private final String street;
    private final String city;
    private final String postcode;

    public AddressDto(String street, String city, String postcode) {
        this.street = street;
        this.city = city;
        this.postcode = postcode;
    }

    public String getStreet() {
        return street;
    }

    public String getCity() {
        return city;
    }

    public String getPostcode() {
        return postcode;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AddressDto)) return false;
        AddressDto that = (AddressDto) o;
        return Objects.equals(street, that.street)
                && Objects.equals(city, that.city)
                && Objects.equals(postcode, that.postcode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(street, city, postcode);
    }

    @Override
    public String toString() {
        return "AddressDto{street='" + street + "', city='" + city + "', postcode='" + postcode + "'}";
    }
}
