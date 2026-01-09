package org.example.demo.project.dto;


import lombok.Data;
import org.example.demo.project.model.User;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserManagementDto {
    private Long id;
    private String username;
    private String email;
    private User.Role role;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime lastLogin;
    private Long orderCount;
    private BigDecimal totalSpent;

    // For admin actions
    private Boolean isActive;
}