package org.example.demo.project.dto;


import lombok.Data;
import org.example.demo.project.model.Order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderResponseDto {
    private Long id;
    private String orderNumber;
    private Long userId;
    private String userEmail;
    private Order.OrderStatus status;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal tax;
    private BigDecimal shipping;
    private BigDecimal grandTotal;
    private Order.PaymentMethod paymentMethod;
    private String paymentStatus;
    private String transactionId;
    private ShippingAddressDto shippingAddress;
    private List<OrderItemDto> orderItems;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime shippedAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime cancelledAt;

    // Tracking information
    private List<OrderTrackingDto> trackingHistory;
    private OrderTrackingDto currentStatus;
}