package com.ecommerce.inventory.application.service;

import com.ecommerce.inventory.domain.model.Product;
import com.ecommerce.inventory.domain.model.Reservation;
import com.ecommerce.inventory.domain.repository.ProductRepository;
import com.ecommerce.inventory.domain.repository.ReservationRepository;
import com.ecommerce.inventory.infrastructure.events.InventoryReservedEvent;
import com.ecommerce.inventory.infrastructure.events.InventoryReservationFailedEvent;
import com.ecommerce.inventory.infrastructure.events.OrderCreatedEvent;
import com.ecommerce.inventory.infrastructure.messaging.InventoryEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Inventory Service
 * 
 * Handles inventory reservations and releases.
 * Uses optimistic locking to handle concurrent reservations.
 */
@Service
public class InventoryService {
    
    private static final Logger logger = LoggerFactory.getLogger(InventoryService.class);
    
    private final ProductRepository productRepository;
    private final ReservationRepository reservationRepository;
    private final InventoryEventPublisher eventPublisher;
    
    public InventoryService(
            ProductRepository productRepository,
            ReservationRepository reservationRepository,
            InventoryEventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.reservationRepository = reservationRepository;
        this.eventPublisher = eventPublisher;
    }
    
    /**
     * Reserves inventory for an order.
     * Uses optimistic locking to handle concurrent access.
     */
    @Transactional
    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 100))
    public void reserveInventory(OrderCreatedEvent event) {
        logger.info("Reserving inventory for order {}", event.orderId());
        
        List<Reservation> reservations = new ArrayList<>();
        List<Product> productsToUpdate = new ArrayList<>();
        
        try {
            // Reserve inventory for each item
            for (OrderCreatedEvent.OrderItemEvent item : event.items()) {
                Product product = productRepository.findById(item.productId())
                        .orElseThrow(() -> new IllegalArgumentException("Product not found: " + item.productId()));
                
                if (!product.canReserve(item.quantity())) {
                    // Release any already reserved items
                    releaseReservations(reservations);
                    throw new IllegalStateException(
                            String.format("Insufficient inventory for product %d. Available: %d, Requested: %d",
                                    product.getId(), product.getAvailableQuantity() - product.getReservedQuantity(), item.quantity())
                    );
                }
                
                product.reserve(item.quantity());
                productsToUpdate.add(product);
                
                Reservation reservation = new Reservation(event.orderId(), item.productId(), item.quantity());
                reservation.setStatus(Reservation.ReservationStatus.RESERVED);
                reservations.add(reservation);
            }
            
            // Save all reservations and products
            reservationRepository.saveAll(reservations);
            productRepository.saveAll(productsToUpdate);
            
            // Publish success event
            String reservationId = UUID.randomUUID().toString();
            InventoryReservedEvent reservedEvent = new InventoryReservedEvent(
                    event.orderId(),
                    reservationId,
                    "1.0"
            );
            eventPublisher.publishInventoryReserved(reservedEvent);
            
            logger.info("Successfully reserved inventory for order {}", event.orderId());
            
        } catch (Exception e) {
            logger.error("Failed to reserve inventory for order {}", event.orderId(), e);
            
            // Publish failure event
            InventoryReservationFailedEvent failedEvent = new InventoryReservationFailedEvent(
                    event.orderId(),
                    e.getMessage(),
                    "1.0"
            );
            eventPublisher.publishInventoryReservationFailed(failedEvent);
            
            throw e;
        }
    }
    
    /**
     * Releases reservations for a cancelled order.
     */
    @Transactional
    public void releaseReservation(Long orderId) {
        logger.info("Releasing reservations for order {}", orderId);
        
        List<Reservation> reservations = reservationRepository.findByOrderIdAndStatus(
                orderId, Reservation.ReservationStatus.RESERVED);
        
        for (Reservation reservation : reservations) {
            Product product = productRepository.findById(reservation.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found"));
            
            product.release(reservation.getQuantity());
            productRepository.save(product);
            
            reservation.setStatus(Reservation.ReservationStatus.RELEASED);
        }
        
        reservationRepository.saveAll(reservations);
        logger.info("Released reservations for order {}", orderId);
    }
    
    /**
     * Confirms reservations (converts reserved to confirmed, reduces available quantity).
     */
    @Transactional
    public void confirmReservation(Long orderId) {
        logger.info("Confirming reservations for order {}", orderId);
        
        List<Reservation> reservations = reservationRepository.findByOrderIdAndStatus(
                orderId, Reservation.ReservationStatus.RESERVED);
        
        for (Reservation reservation : reservations) {
            Product product = productRepository.findById(reservation.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found"));
            
            product.confirmReservation(reservation.getQuantity());
            productRepository.save(product);
            
            reservation.setStatus(Reservation.ReservationStatus.CONFIRMED);
        }
        
        reservationRepository.saveAll(reservations);
        logger.info("Confirmed reservations for order {}", orderId);
    }
    
    private void releaseReservations(List<Reservation> reservations) {
        for (Reservation reservation : reservations) {
            Product product = productRepository.findById(reservation.getProductId()).orElse(null);
            if (product != null) {
                try {
                    product.release(reservation.getQuantity());
                    productRepository.save(product);
                } catch (Exception e) {
                    logger.error("Error releasing reservation {}", reservation.getId(), e);
                }
            }
        }
    }
}
