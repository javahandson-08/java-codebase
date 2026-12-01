package com.example.shop.customer;

import com.example.shop.dto.AddressDto;
import com.example.shop.dto.CustomerDto;

public class CustomerMapper {

    public CustomerDto toDto(Customer customer) {
        return new CustomerDto(customer.getId(), customer.getFullName(), customer.getEmail());
    }

    public String formatAddress(AddressDto address) {
        return address.getStreet() + ", " + address.getCity() + " " + address.getPostcode();
    }
}
