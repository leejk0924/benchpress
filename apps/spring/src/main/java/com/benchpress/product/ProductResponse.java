package com.benchpress.product;

public record ProductResponse(Long id, String name, String category, int price) {

    static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getCategory(), product.getPrice());
    }
}
