package com.ecommerce.inventory.infrastructure.events;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Inventory Reservation Failed Event
 * 
 * Published when inventory reservation fails.
 */
public record InventoryReservationFailedEvent(
        @JsonProperty("orderId") Long orderId,
        @JsonProperty("reason") String reason,
        @JsonProperty("eventVersion") String eventVersion
) {
    public InventoryReservationFailedEvent {
        eventVersion = eventVersion != null ? eventVersion : "1.0";
    }
}
