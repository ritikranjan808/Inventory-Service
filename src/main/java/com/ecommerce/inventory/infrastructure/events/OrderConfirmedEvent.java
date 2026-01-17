package com.ecommerce.inventory.infrastructure.events;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Order Confirmed Event
 */
public record OrderConfirmedEvent(
        @JsonProperty("orderId") Long orderId,
        @JsonProperty("userId") Long userId,
        @JsonProperty("eventVersion") String eventVersion
) {}
