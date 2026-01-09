package org.example.demo.project.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class SalesReportRequest {
    private LocalDate startDate;
    private LocalDate endDate;
    private String reportType; // daily, weekly, monthly, yearly
    private String groupBy; // product, category, day, month
}