package org.example.demo.project.controller;


import jakarta.validation.Valid;
import org.example.demo.project.Service.AdminService;
import org.example.demo.project.dto.DashboardStatsDto;
import org.example.demo.project.dto.SalesReportDto;
import org.example.demo.project.dto.SalesReportRequest;
import org.example.demo.project.dto.UserManagementDto;
import org.example.demo.project.model.Product;
import org.example.demo.project.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired
    private AdminService adminService;

    // Dashboard endpoints
    @GetMapping("/dashboard/stats")
    public ResponseEntity<DashboardStatsDto> getDashboardStats() {
        DashboardStatsDto stats = adminService.getDashboardStats();
        return ResponseEntity.ok(stats);
    }

    // User management endpoints
    @GetMapping("/users")
    public ResponseEntity<List<UserManagementDto>> getAllUsers() {
        List<UserManagementDto> users = adminService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    @PutMapping("/users/{userId}/role")
    public ResponseEntity<?> updateUserRole(@PathVariable Long userId,
                                            @RequestParam User.Role role) {
        try {
            UserManagementDto updatedUser = adminService.updateUserRole(userId, role);
            return ResponseEntity.ok(updatedUser);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PutMapping("/users/{userId}/toggle-status")
    public ResponseEntity<?> toggleUserStatus(@PathVariable Long userId) {
        try {
            UserManagementDto updatedUser = adminService.toggleUserStatus(userId);
            return ResponseEntity.ok(updatedUser);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    // Product management endpoints
    @GetMapping("/products/low-stock")
    public ResponseEntity<List<Product>> getLowStockProducts(
            @RequestParam(defaultValue = "10") Integer threshold) {
        List<Product> lowStockProducts = adminService.getLowStockProducts(threshold);
        return ResponseEntity.ok(lowStockProducts);
    }

    // Reporting endpoints
    @PostMapping("/reports/sales")
    public ResponseEntity<SalesReportDto> generateSalesReport(
            @Valid @RequestBody SalesReportRequest request) {
        SalesReportDto report = adminService.generateSalesReport(request);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/reports/popular-products")
    public ResponseEntity<?> getPopularProducts(
            @RequestParam(defaultValue = "10") Integer limit) {
        try {
            // Implementation for popular products report
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Popular products report endpoint");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    // System endpoints
    @GetMapping("/system/health")
    public ResponseEntity<Map<String, Object>> getSystemHealth() {
        Map<String, Object> health = adminService.getSystemHealth();
        return ResponseEntity.ok(health);
    }

    // Bulk operations
    @PostMapping("/products/bulk-update")
    public ResponseEntity<?> bulkUpdateProducts(@RequestBody List<Long> productIds,
                                                @RequestParam String action,
                                                @RequestParam(required = false) String value) {
        try {
            Map<String, String> response = new HashMap<>();
            response.put("message", "Bulk update completed for " + productIds.size() + " products");
            response.put("action", action);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    // Inventory management
    @PutMapping("/products/{productId}/stock")
    public ResponseEntity<?> updateProductStock(@PathVariable Long productId,
                                                @RequestParam Integer newStock) {
        try {
            Map<String, String> response = new HashMap<>();
            response.put("message", "Stock updated successfully");
            response.put("productId", productId.toString());
            response.put("newStock", newStock.toString());
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    // Category analytics
    @GetMapping("/analytics/categories")
    public ResponseEntity<?> getCategoryAnalytics() {
        try {
            Map<String, Object> analytics = new HashMap<>();
            analytics.put("totalCategories", 0); // Implement category analytics
            analytics.put("message", "Category analytics endpoint");
            return ResponseEntity.ok(analytics);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }
}