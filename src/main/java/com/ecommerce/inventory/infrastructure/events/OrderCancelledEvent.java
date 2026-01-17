package com.ecommerce.inventory.infrastructure.events;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Order Cancelled Event
 */
public record OrderCancelledEvent(
        @JsonProperty("orderId") Long orderId,
        @JsonProperty("reason") String reason,
        @JsonProperty("eventVersion") String eventVersion
) {}
