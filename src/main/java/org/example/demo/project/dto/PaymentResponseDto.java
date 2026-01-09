package org.example.demo.project.dto;


import lombok.Data;
import org.example.demo.project.model.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentResponseDto {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private Payment.PaymentStatus status;
    private BigDecimal amount;
    private String currency;
    private String method;
    private String bank;
    private String wallet;
    private String vpa;
    private String errorCode;
    private String errorDescription;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}