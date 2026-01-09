package org.example.demo.project.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderStatisticsDto {
    private Long totalOrders;
    private Long pendingOrders;
    private Long confirmedOrders;
    private Long shippedOrders;
    private Long deliveredOrders;
    private Long cancelledOrders;
    private BigDecimal monthlyRevenue;
}