package com.ecommerce.inventory.infrastructure.messaging;

import com.ecommerce.inventory.infrastructure.events.InventoryReservedEvent;
import com.ecommerce.inventory.infrastructure.events.InventoryReservationFailedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Inventory Event Publisher
 * 
 * Publishes inventory-related events to Kafka.
 */
@Component
public class InventoryEventPublisher {
    
    private static final Logger logger = LoggerFactory.getLogger(InventoryEventPublisher.class);
    
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    
    public InventoryEventPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }
    
    public void publishInventoryReserved(InventoryReservedEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send("inventory-reserved", event.orderId().toString(), payload);
            logger.info("Published inventory-reserved event for order {}", event.orderId());
        } catch (Exception e) {
            logger.error("Failed to publish inventory-reserved event", e);
            throw new RuntimeException("Failed to publish event", e);
        }
    }
    
    public void publishInventoryReservationFailed(InventoryReservationFailedEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send("inventory-reservation-failed", event.orderId().toString(), payload);
            logger.info("Published inventory-reservation-failed event for order {}", event.orderId());
        } catch (Exception e) {
            logger.error("Failed to publish inventory-reservation-failed event", e);
            throw new RuntimeException("Failed to publish event", e);
        }
    }
}
