package com.victorvsi.stockmanager;

import org.springframework.boot.SpringApplication;

public class TestStockManagerApplication {

    public static void main(String[] args) {
        SpringApplication.from(StockManagerApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
