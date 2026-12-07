package com.benchpress.product;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(catalog = "product", name = "product")
public class Product {

    @Id
    private Long id;
    private String name;
    private String category;
    private int price;
    private LocalDateTime createdAt;

    protected Product() {
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getPrice() { return price; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
