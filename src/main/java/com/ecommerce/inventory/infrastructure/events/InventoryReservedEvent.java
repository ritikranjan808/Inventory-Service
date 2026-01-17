package com.ecommerce.inventory.infrastructure.events;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Inventory Reserved Event
 * 
 * Published when inventory is successfully reserved.
 */
public record InventoryReservedEvent(
        @JsonProperty("orderId") Long orderId,
        @JsonProperty("reservationId") String reservationId,
        @JsonProperty("eventVersion") String eventVersion
) {
    public InventoryReservedEvent {
        eventVersion = eventVersion != null ? eventVersion : "1.0";
    }
}
