package org.example.demo.project.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentOrderResponse {
    private String id;
    private String entity;
    private BigDecimal amount;
    private BigDecimal amountPaid;
    private BigDecimal amountDue;
    private String currency;
    private String receipt;
    private String status;
    private Integer attempts;
    private String[] notes;
    private Long createdAt;
    private String orderId;

    // Razorpay key for frontend
    private String razorpayKey;
}