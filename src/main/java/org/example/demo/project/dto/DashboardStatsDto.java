package org.example.demo.project.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
public class DashboardStatsDto {
    private Long totalUsers;
    private Long totalProducts;
    private Long totalOrders;
    private Long pendingOrders;
    private BigDecimal totalRevenue;
    private BigDecimal monthlyRevenue;
    private BigDecimal weeklyRevenue;
    private Long lowStockProducts;

    private Map<String, Long> ordersByStatus;
    private Map<String, BigDecimal> revenueByMonth;
    private Map<String, Long> topSellingProducts;

    // Growth percentages
    private Double userGrowth;
    private Double orderGrowth;
    private Double revenueGrowth;
}