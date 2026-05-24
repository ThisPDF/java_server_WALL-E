package com.delivery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import lombok.extern.slf4j.Slf4j;

@SpringBootApplication
@Slf4j
public class DeliveryServerApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(DeliveryServerApplication.class, args);
        log.info("🚀 Delivery Server started successfully");
        log.info("📍 API available at http://localhost:8080");
        log.info("📊 Database: delivery_orders.db");
    }
}
