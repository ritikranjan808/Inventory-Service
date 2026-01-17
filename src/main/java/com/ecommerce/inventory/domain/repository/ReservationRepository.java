package com.ecommerce.inventory.domain.repository;

import com.ecommerce.inventory.domain.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Reservation Repository
 */
@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByOrderId(Long orderId);
    List<Reservation> findByOrderIdAndStatus(Long orderId, Reservation.ReservationStatus status);
}
