package org.example.demo.project.Service;


import org.example.demo.project.dto.DashboardStatsDto;
import org.example.demo.project.dto.SalesReportDto;
import org.example.demo.project.dto.SalesReportRequest;
import org.example.demo.project.dto.UserManagementDto;
import org.example.demo.project.model.Order;
import org.example.demo.project.model.OrderItem;
import org.example.demo.project.model.Product;
import org.example.demo.project.model.User;
import org.example.demo.project.repositery.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    public DashboardStatsDto getDashboardStats() {
        DashboardStatsDto stats = new DashboardStatsDto();

        // Basic counts
        stats.setTotalUsers(userRepository.count());
        stats.setTotalProducts(productRepository.count());
        stats.setTotalOrders(orderRepository.count());
        stats.setPendingOrders(orderRepository.countByStatus(Order.OrderStatus.PENDING));
        stats.setLowStockProducts(productRepository.countLowStockProducts(10));

        // Revenue calculations
        stats.setTotalRevenue(orderRepository.getTotalRevenue() != null ?
                orderRepository.getTotalRevenue() : BigDecimal.ZERO);

        // Monthly revenue (current month)
        LocalDateTime startOfMonth = LocalDateTime.of(LocalDate.now().withDayOfMonth(1), LocalTime.MIN);
        LocalDateTime endOfMonth = LocalDateTime.now();
        BigDecimal monthlyRevenue = orderRepository.getTotalRevenueBetweenDates(startOfMonth, endOfMonth);
        stats.setMonthlyRevenue(monthlyRevenue != null ? monthlyRevenue : BigDecimal.ZERO);

        // Weekly revenue (last 7 days)
        LocalDateTime startOfWeek = LocalDateTime.now().minusDays(7);
        BigDecimal weeklyRevenue = orderRepository.getTotalRevenueBetweenDates(startOfWeek, endOfMonth);
        stats.setWeeklyRevenue(weeklyRevenue != null ? weeklyRevenue : BigDecimal.ZERO);

        // Orders by status
        Map<String, Long> ordersByStatus = new HashMap<>();
        for (Order.OrderStatus status : Order.OrderStatus.values()) {
            Long count = orderRepository.countByStatus(status);
            ordersByStatus.put(status.name(), count);
        }
        stats.setOrdersByStatus(ordersByStatus);

        // Revenue by month (last 6 months)
        stats.setRevenueByMonth(getRevenueByLastMonths(6));

        // Top selling products
        stats.setTopSellingProducts(getTopSellingProducts(5));

        // Growth calculations
        stats.setUserGrowth(calculateUserGrowth());
        stats.setOrderGrowth(calculateOrderGrowth());
        stats.setRevenueGrowth(calculateRevenueGrowth());

        return stats;
    }

    public List<UserManagementDto> getAllUsers() {
        List<User> users = userRepository.findAll();
        return users.stream()
                .map(this::convertToUserManagementDto)
                .collect(Collectors.toList());
    }

    public UserManagementDto updateUserRole(Long userId, User.Role newRole) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setRole(newRole);
        User updatedUser = userRepository.save(user);

        return convertToUserManagementDto(updatedUser);
    }

    public UserManagementDto toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setEnabled(!user.getEnabled());
        User updatedUser = userRepository.save(user);

        return convertToUserManagementDto(updatedUser);
    }

    public List<Product> getLowStockProducts(Integer threshold) {
        return productRepository.findLowStockProducts(threshold);
    }

    public SalesReportDto generateSalesReport(SalesReportRequest request) {
        SalesReportDto report = new SalesReportDto();
        report.setReportType(request.getReportType());

        LocalDateTime startDate = request.getStartDate().atStartOfDay();
        LocalDateTime endDate = request.getEndDate().atTime(LocalTime.MAX);

        // Get orders in date range
        List<Order> orders = orderRepository.findOrdersBetweenDates(startDate, endDate);
        List<Order> deliveredOrders = orders.stream()
                .filter(order -> order.getStatus() == Order.OrderStatus.DELIVERED)
                .collect(Collectors.toList());

        // Basic stats
        report.setTotalOrders((long) deliveredOrders.size());
        report.setTotalRevenue(calculateTotalRevenue(deliveredOrders));
        report.setAverageOrderValue(calculateAverageOrderValue(deliveredOrders));
        report.setTotalCustomers(calculateUniqueCustomers(deliveredOrders));

        // Data points based on grouping
        report.setDataPoints(generateDataPoints(deliveredOrders, request.getGroupBy()));

        // Revenue by category
        report.setRevenueByCategory(calculateRevenueByCategory(deliveredOrders));

        // Top products
        report.setTopProducts(getTopProductsFromOrders(deliveredOrders, 10));

        return report;
    }

    public Map<String, Object> getSystemHealth() {
        Map<String, Object> health = new HashMap<>();

        // Database health
        health.put("database", "OK");
        health.put("totalUsers", userRepository.count());
        health.put("totalProducts", productRepository.count());
        health.put("totalOrders", orderRepository.count());

        // System info
        health.put("serverTime", LocalDateTime.now());
        health.put("javaVersion", System.getProperty("java.version"));
        health.put("activeThreads", Thread.activeCount());

        // Memory usage
        Runtime runtime = Runtime.getRuntime();
        health.put("memoryUsed", runtime.totalMemory() - runtime.freeMemory());
        health.put("memoryTotal", runtime.totalMemory());
        health.put("memoryFree", runtime.freeMemory());

        return health;
    }

    // Helper methods
    private Map<String, BigDecimal> getRevenueByLastMonths(int months) {
        Map<String, BigDecimal> revenueByMonth = new LinkedHashMap<>();

        for (int i = months - 1; i >= 0; i--) {
            LocalDate monthStart = LocalDate.now().minusMonths(i).withDayOfMonth(1);
            LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());

            LocalDateTime start = monthStart.atStartOfDay();
            LocalDateTime end = monthEnd.atTime(LocalTime.MAX);

            BigDecimal revenue = orderRepository.getTotalRevenueBetweenDates(start, end);
            revenueByMonth.put(monthStart.getMonth().toString(), revenue != null ? revenue : BigDecimal.ZERO);
        }

        return revenueByMonth;
    }

    private Map<String, Long> getTopSellingProducts(int limit) {
        LocalDateTime startDate = LocalDateTime.now().minusMonths(1);
        LocalDateTime endDate = LocalDateTime.now();

        List<Object[]> results = orderRepository.getTopSellingProducts(startDate, endDate);

        return results.stream()
                .limit(limit)
                .collect(Collectors.toMap(
                        result -> "Product " + result[0],
                        result -> (Long) result[1]
                ));
    }

    private Double calculateUserGrowth() {
        LocalDateTime lastMonthStart = LocalDateTime.now().minusMonths(1).withDayOfMonth(1);
        LocalDateTime lastMonthEnd = lastMonthStart.plusMonths(1).minusSeconds(1);
        LocalDateTime thisMonthStart = LocalDateTime.now().withDayOfMonth(1);

        Long lastMonthUsers = userRepository.countUsersBetweenDates(lastMonthStart, lastMonthEnd);
        Long thisMonthUsers = userRepository.countUsersBetweenDates(thisMonthStart, LocalDateTime.now());

        if (lastMonthUsers == 0) return 100.0;
        return ((thisMonthUsers - lastMonthUsers) / (double) lastMonthUsers) * 100;
    }

    private Double calculateOrderGrowth() {
        // Similar implementation to user growth
        return 15.5; // Placeholder
    }

    private Double calculateRevenueGrowth() {
        // Similar implementation to user growth
        return 22.3; // Placeholder
    }

    private UserManagementDto convertToUserManagementDto(User user) {
        UserManagementDto dto = new UserManagementDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        dto.setEnabled(user.getEnabled());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setIsActive(user.getEnabled());

        // Calculate user stats
        List<Order> userOrders = orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        dto.setOrderCount((long) userOrders.size());

        BigDecimal totalSpent = userOrders.stream()
                .filter(order -> order.getStatus() == Order.OrderStatus.DELIVERED)
                .map(Order::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        dto.setTotalSpent(totalSpent);

        return dto;
    }

    private BigDecimal calculateTotalRevenue(List<Order> orders) {
        return orders.stream()
                .map(Order::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateAverageOrderValue(List<Order> orders) {
        if (orders.isEmpty()) return BigDecimal.ZERO;
        BigDecimal total = calculateTotalRevenue(orders);
        return total.divide(BigDecimal.valueOf(orders.size()), 2, BigDecimal.ROUND_HALF_UP);
    }

    private Long calculateUniqueCustomers(List<Order> orders) {
        return orders.stream()
                .map(order -> order.getUser().getId())
                .distinct()
                .count();
    }

    private List<SalesReportDto.SalesDataPoint> generateDataPoints(List<Order> orders, String groupBy) {
        // Implementation for grouping data by day, month, product, etc.
        List<SalesReportDto.SalesDataPoint> dataPoints = new ArrayList<>();

        // Simplified implementation - group by day
        Map<LocalDate, List<Order>> ordersByDay = orders.stream()
                .collect(Collectors.groupingBy(order -> order.getCreatedAt().toLocalDate()));

        for (Map.Entry<LocalDate, List<Order>> entry : ordersByDay.entrySet()) {
            SalesReportDto.SalesDataPoint dataPoint = new SalesReportDto.SalesDataPoint();
            dataPoint.setLabel(entry.getKey().toString());
            dataPoint.setOrders((long) entry.getValue().size());
            dataPoint.setRevenue(calculateTotalRevenue(entry.getValue()));
            dataPoint.setCustomers(calculateUniqueCustomers(entry.getValue()).intValue());
            dataPoints.add(dataPoint);
        }

        return dataPoints;
    }

    private Map<String, BigDecimal> calculateRevenueByCategory(List<Order> orders) {
        Map<String, BigDecimal> revenueByCategory = new HashMap<>();

        for (Order order : orders) {
            for (OrderItem item : order.getOrderItems()) {
                String categoryName = item.getProduct().getCategory().getName();
                BigDecimal itemRevenue = item.getTotalPrice();

                revenueByCategory.merge(categoryName, itemRevenue, BigDecimal::add);
            }
        }

        return revenueByCategory;
    }

    private List<SalesReportDto.TopProduct> getTopProductsFromOrders(List<Order> orders, int limit) {
        Map<Long, SalesReportDto.TopProduct> productMap = new HashMap<>();

        for (Order order : orders) {
            for (OrderItem item : order.getOrderItems()) {
                Product product = item.getProduct();
                Long productId = product.getId();

                SalesReportDto.TopProduct topProduct = productMap.getOrDefault(productId,
                        new SalesReportDto.TopProduct());

                topProduct.setProductId(productId);
                topProduct.setProductName(product.getName());
                topProduct.setUnitsSold(topProduct.getUnitsSold() != null ?
                        topProduct.getUnitsSold() + item.getQuantity() : (long) item.getQuantity());
                topProduct.setRevenue(topProduct.getRevenue() != null ?
                        topProduct.getRevenue().add(item.getTotalPrice()) : item.getTotalPrice());
                topProduct.setCategory(product.getCategory().getName());

                productMap.put(productId, topProduct);
            }
        }

        return productMap.values().stream()
                .sorted((p1, p2) -> p2.getRevenue().compareTo(p1.getRevenue()))
                .limit(limit)
                .collect(Collectors.toList());
    }
}