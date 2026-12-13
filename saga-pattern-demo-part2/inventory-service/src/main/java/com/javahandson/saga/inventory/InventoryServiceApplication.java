package com.javahandson.saga.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class InventoryServiceApplication {

    private static final Logger log = LoggerFactory.getLogger(InventoryServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }

    /** Seed data: one phone in stock, one phone OUT of stock (used to trigger the saga failure). */
    @Bean
    CommandLineRunner seedProducts(ProductRepository products) {
        return args -> {
            products.save(new Product("PHONE-001", "Pixel Phone", 5));
            products.save(new Product("PHONE-002", "Galaxy Phone", 0));
            log.info("[INVENTORY] Seeded PHONE-001 (5 units) and PHONE-002 (0 units - out of stock)");
        };
    }
}
