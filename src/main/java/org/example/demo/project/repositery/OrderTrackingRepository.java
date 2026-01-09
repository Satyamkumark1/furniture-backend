package org.example.demo.project.repositery;


import org.example.demo.project.model.OrderTracking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderTrackingRepository extends JpaRepository<OrderTracking, Long> {

    List<OrderTracking> findByOrderIdOrderByTimestampDesc(Long orderId);

    @Query("SELECT ot FROM OrderTracking ot WHERE ot.order.id = :orderId AND ot.isCurrentStatus = true")
    Optional<OrderTracking> findCurrentStatusByOrderId(@Param("orderId") Long orderId);

    @Modifying
    @Query("UPDATE OrderTracking ot SET ot.isCurrentStatus = false WHERE ot.order.id = :orderId")
    void resetCurrentStatus(@Param("orderId") Long orderId);
}