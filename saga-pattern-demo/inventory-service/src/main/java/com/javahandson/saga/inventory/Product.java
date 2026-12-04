package com.javahandson.saga.inventory;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Product {

    @Id
    private String productId;

    private String name;
    private int availableQuantity;

    protected Product() {
        // for JPA
    }

    public Product(String productId, String name, int availableQuantity) {
        this.productId = productId;
        this.name = name;
        this.availableQuantity = availableQuantity;
    }

    public void decrease(int quantity) {
        this.availableQuantity -= quantity;
    }

    public void increase(int quantity) {
        this.availableQuantity += quantity;
    }

    public String getProductId() { return productId; }
    public String getName() { return name; }
    public int getAvailableQuantity() { return availableQuantity; }
}
