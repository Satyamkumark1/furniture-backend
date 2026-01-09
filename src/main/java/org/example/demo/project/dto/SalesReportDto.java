package org.example.demo.project.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class SalesReportDto {
    private String reportType;
    private String period;
    private Long totalOrders;
    private BigDecimal totalRevenue;
    private BigDecimal averageOrderValue;
    private Long totalCustomers;

    private List<SalesDataPoint> dataPoints;
    private Map<String, BigDecimal> revenueByCategory;
    private List<TopProduct> topProducts;

    @Data
    public static class SalesDataPoint {
        private String label;
        private Long orders;
        private BigDecimal revenue;
        private Integer customers;
    }

    @Data
    public static class TopProduct {
        private Long productId;
        private String productName;
        private Long unitsSold;
        private BigDecimal revenue;
        private String category;
    }
}