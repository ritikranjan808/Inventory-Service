package com.ecommerce.inventory.infrastructure.messaging;

import com.ecommerce.inventory.application.service.InventoryService;
import com.ecommerce.inventory.infrastructure.events.OrderCreatedEvent;
import com.ecommerce.inventory.infrastructure.events.OrderCancelledEvent;
import com.ecommerce.inventory.infrastructure.events.OrderConfirmedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Inventory Event Consumer
 * 
 * Consumes events from Order Service.
 * Implements idempotency using Redis.
 */
@Component
public class InventoryEventConsumer {
    
    private static final Logger logger = LoggerFactory.getLogger(InventoryEventConsumer.class);
    
    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;
    private final RedisTemplate<String, String> redisTemplate;
    
    public InventoryEventConsumer(
            InventoryService inventoryService,
            ObjectMapper objectMapper,
            RedisTemplate<String, String> redisTemplate) {
        this.inventoryService = inventoryService;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }
    
    @KafkaListener(topics = "order-created", groupId = "inventory-service")
    public void handleOrderCreated(String message, Acknowledgment acknowledgment) {
        try {
            OrderCreatedEvent event = objectMapper.readValue(message, OrderCreatedEvent.class);
            
            String idempotencyKey = "order-created:" + event.orderId();
            if (isProcessed(idempotencyKey)) {
                logger.warn("Duplicate order-created event for order {}", event.orderId());
                acknowledgment.acknowledge();
                return;
            }
            
            inventoryService.reserveInventory(event);
            markAsProcessed(idempotencyKey);
            acknowledgment.acknowledge();
            
        } catch (Exception e) {
            logger.error("Error processing order-created event", e);
        }
    }
    
    @KafkaListener(topics = "order-cancelled", groupId = "inventory-service")
    public void handleOrderCancelled(String message, Acknowledgment acknowledgment) {
        try {
            OrderCancelledEvent event = objectMapper.readValue(message, OrderCancelledEvent.class);
            
            String idempotencyKey = "order-cancelled:" + event.orderId();
            if (isProcessed(idempotencyKey)) {
                logger.warn("Duplicate order-cancelled event for order {}", event.orderId());
                acknowledgment.acknowledge();
                return;
            }
            
            inventoryService.releaseReservation(event.orderId());
            markAsProcessed(idempotencyKey);
            acknowledgment.acknowledge();
            
        } catch (Exception e) {
            logger.error("Error processing order-cancelled event", e);
        }
    }
    
    @KafkaListener(topics = "order-confirmed", groupId = "inventory-service")
    public void handleOrderConfirmed(String message, Acknowledgment acknowledgment) {
        try {
            OrderConfirmedEvent event = objectMapper.readValue(message, OrderConfirmedEvent.class);
            
            String idempotencyKey = "order-confirmed:" + event.orderId();
            if (isProcessed(idempotencyKey)) {
                logger.warn("Duplicate order-confirmed event for order {}", event.orderId());
                acknowledgment.acknowledge();
                return;
            }
            
            inventoryService.confirmReservation(event.orderId());
            markAsProcessed(idempotencyKey);
            acknowledgment.acknowledge();
            
        } catch (Exception e) {
            logger.error("Error processing order-confirmed event", e);
        }
    }
    
    private boolean isProcessed(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
    
    private void markAsProcessed(String key) {
        redisTemplate.opsForValue().set(key, "processed", Duration.ofHours(24));
    }
}
