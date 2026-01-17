package com.ecommerce.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;

/**
 * Inventory Service
 * 
 * Manages product inventory and reservations.
 * Consumes OrderCreated events and publishes InventoryReserved/InventoryReservationFailed events.
 */
@SpringBootApplication
@EnableRetry
public class InventoryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }
}
