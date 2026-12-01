package com.example.shop.customer;

import java.util.Optional;

public interface CustomerRepository {

    boolean existsByEmail(String email);

    Customer save(Customer customer);

    Optional<Customer> findById(Long id);
}
