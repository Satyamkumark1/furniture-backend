package org.example.demo.project.dto;


import lombok.Data;
import org.example.demo.project.model.Order;

import java.time.LocalDateTime;

@Data
public class OrderTrackingDto {
    private Long id;
    private Order.OrderStatus status;
    private String description;
    private String location;
    private LocalDateTime timestamp;
    private Boolean isCurrentStatus;
}