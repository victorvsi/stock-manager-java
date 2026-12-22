package com.victorvsi.stockmanager.product.dto;

public enum ProductSort {
    NAME("name"),
    SKU("sku"),
    STOCK("currentStock"),
    CREATED_AT("createdAt");

    private final String property;

    ProductSort(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }
}
