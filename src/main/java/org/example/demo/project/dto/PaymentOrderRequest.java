package org.example.demo.project.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentOrderRequest {

    @NotNull(message = "Order ID is required")
    private Long orderId;

    private BigDecimal amount;

    private String currency = "INR";

    private String receipt;

    private String notes;
}