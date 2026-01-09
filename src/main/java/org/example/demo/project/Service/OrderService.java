package org.example.demo.project.Service;

import org.example.demo.project.dto.*;
import org.example.demo.project.model.*;
import org.example.demo.project.repositery.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private OrderTrackingRepository orderTrackingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartService cartService;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public OrderResponseDto createOrder(CreateOrderRequest request) {
        User user = getCurrentUser();

        // Generate unique order number
        String orderNumber = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setUser(user);
        order.setPaymentMethod(request.getPaymentMethod());
        order.setTransactionId(request.getTransactionId());
        order.setPaymentStatus("PENDING");

        // Set shipping address
        ShippingAddress shippingAddress = new ShippingAddress();
        shippingAddress.setFullName(request.getShippingAddress().getFullName());
        shippingAddress.setPhoneNumber(request.getShippingAddress().getPhoneNumber());
        shippingAddress.setEmail(request.getShippingAddress().getEmail());
        shippingAddress.setStreetAddress(request.getShippingAddress().getStreetAddress());
        shippingAddress.setCity(request.getShippingAddress().getCity());
        shippingAddress.setState(request.getShippingAddress().getState());
        shippingAddress.setPostalCode(request.getShippingAddress().getPostalCode());
        shippingAddress.setCountry(request.getShippingAddress().getCountry());
        shippingAddress.setLandmark(request.getShippingAddress().getLandmark());
        order.setShippingAddress(shippingAddress);

        // Get order items from cart or direct product
        List<Cart> cartItems;
        if (request.getUseCart() != null && request.getUseCart()) {
            cartItems = cartRepository.findByUserId(user.getId());
            if (cartItems.isEmpty()) {
                throw new RuntimeException("Cart is empty");
            }
        } else {
            // Direct order without cart
            Product product = productRepository.findById(request.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            Cart cartItem = new Cart();
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
            cartItems = List.of(cartItem);
        }

        // Calculate order totals
        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> orderItems = cartItems.stream().map(cartItem -> {
            Product product = cartItem.getProduct();

            // Check stock availability
            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new RuntimeException("Insufficient stock for product: " + product.getName() +
                        ". Available: " + product.getStockQuantity());
            }

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(product.getPrice());
            orderItem.setDiscountPrice(product.getDiscountPrice());
            orderItem.calculateTotalPrice();

            // Update product stock
            product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());
            productRepository.save(product);

            return orderItem;
        }).collect(Collectors.toList());

        // Calculate totals
        subtotal = orderItems.stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal tax = subtotal.multiply(BigDecimal.valueOf(0.10)); // 10% tax
        BigDecimal shipping = subtotal.compareTo(BigDecimal.valueOf(5000)) > 0 ?
                BigDecimal.ZERO : BigDecimal.valueOf(200);
        BigDecimal grandTotal = subtotal.add(tax).add(shipping);

        order.setSubtotal(subtotal);
        order.setTax(tax);
        order.setShipping(shipping);
        order.setGrandTotal(grandTotal);
        order.setOrderItems(orderItems);

        // Save order
        Order savedOrder = orderRepository.save(order);

        // Clear cart if order was created from cart
        if (request.getUseCart() != null && request.getUseCart()) {
            cartRepository.clearUserCart(user.getId());
        }

        // Create initial tracking entry
        addOrderTracking(savedOrder, Order.OrderStatus.PENDING, "Order placed successfully");

        return convertToOrderResponseDto(savedOrder);
    }

    public OrderResponseDto getOrderById(Long orderId) {
        User user = getCurrentUser();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Users can only see their own orders, admins can see all
        if (!user.getRole().equals(User.Role.ROLE_ADMIN) && !order.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied");
        }

        return convertToOrderResponseDto(order);
    }

    public OrderResponseDto getOrderByNumber(String orderNumber) {
        User user = getCurrentUser();
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!user.getRole().equals(User.Role.ROLE_ADMIN) && !order.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied");
        }

        return convertToOrderResponseDto(order);
    }

    public List<OrderResponseDto> getUserOrders() {
        User user = getCurrentUser();
        List<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        return orders.stream()
                .map(this::convertToOrderResponseDto)
                .collect(Collectors.toList());
    }

    public List<OrderResponseDto> getAllOrders() {
        // Only for admin
        User user = getCurrentUser();
        if (!user.getRole().equals(User.Role.ROLE_ADMIN)) {
            throw new RuntimeException("Access denied. Admin only.");
        }

        List<Order> orders = orderRepository.findAll();
        return orders.stream()
                .map(this::convertToOrderResponseDto)
                .collect(Collectors.toList());
    }

    public OrderResponseDto updateOrderStatus(Long orderId, OrderStatusUpdateRequest request) {
        User user = getCurrentUser();
        if (!user.getRole().equals(User.Role.ROLE_ADMIN)) {
            throw new RuntimeException("Access denied. Admin only.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        Order.OrderStatus oldStatus = order.getStatus();
        order.setStatus(request.getStatus());

        // Update timestamps based on status
        switch (request.getStatus()) {
            case SHIPPED:
                order.setShippedAt(LocalDateTime.now());
                break;
            case DELIVERED:
                order.setDeliveredAt(LocalDateTime.now());
                order.setPaymentStatus("PAID");
                break;
            case CANCELLED:
                order.setCancelledAt(LocalDateTime.now());
                // Restore product stock
                restoreProductStock(order);
                break;
        }

        Order updatedOrder = orderRepository.save(order);

        // Add tracking entry
        addOrderTracking(updatedOrder, request.getStatus(),
                request.getDescription() != null ? request.getDescription() :
                        "Order status updated from " + oldStatus + " to " + request.getStatus());

        return convertToOrderResponseDto(updatedOrder);
    }
    public OrderResponseDto createOrderWithCOD(CreateOrderRequest request) {
        if (request.getPaymentMethod() == Order.PaymentMethod.COD) {
            OrderResponseDto order = createOrder(request);

            // For COD, mark as confirmed directly
            Order codOrder = orderRepository.findById(order.getId())
                    .orElseThrow(() -> new RuntimeException("Order not found"));

            codOrder.setPaymentStatus("COD_PENDING");
            codOrder.setStatus(Order.OrderStatus.CONFIRMED);
            orderRepository.save(codOrder);

            // Add tracking
            addOrderTracking(codOrder, Order.OrderStatus.CONFIRMED,
                    "Order confirmed - Cash on Delivery");

            return convertToOrderResponseDto(codOrder);
        } else {
            return createOrder(request);
        }
    }

    public OrderResponseDto cancelOrder(Long orderId) {
        User user = getCurrentUser();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Users can only cancel their own orders
        if (!order.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied");
        }

        // Only pending and confirmed orders can be cancelled
        if (!order.getStatus().equals(Order.OrderStatus.PENDING) &&
                !order.getStatus().equals(Order.OrderStatus.CONFIRMED)) {
            throw new RuntimeException("Order cannot be cancelled in current status: " + order.getStatus());
        }

        order.setStatus(Order.OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());

        // Restore product stock
        restoreProductStock(order);

        Order cancelledOrder = orderRepository.save(order);

        // Add tracking entry
        addOrderTracking(cancelledOrder, Order.OrderStatus.CANCELLED, "Order cancelled by user");

        return convertToOrderResponseDto(cancelledOrder);
    }

    private void addOrderTracking(Order order, Order.OrderStatus status, String description) {
        // Reset current status for all tracking entries of this order
        orderTrackingRepository.resetCurrentStatus(order.getId());

        // Create new tracking entry
        OrderTracking tracking = new OrderTracking();
        tracking.setOrder(order);
        tracking.setStatus(status);
        tracking.setDescription(description);
        tracking.setLocation("Warehouse"); // This could be dynamic based on status
        tracking.setIsCurrentStatus(true);

        orderTrackingRepository.save(tracking);
    }

    private void restoreProductStock(Order order) {
        for (OrderItem item : order.getOrderItems()) {
            Product product = item.getProduct();
            product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
            productRepository.save(product);
        }
    }

    private OrderResponseDto convertToOrderResponseDto(Order order) {
        OrderResponseDto dto = new OrderResponseDto();
        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setUserId(order.getUser().getId());
        dto.setUserEmail(order.getUser().getEmail());
        dto.setStatus(order.getStatus());
        dto.setSubtotal(order.getSubtotal());
        dto.setDiscount(order.getDiscount());
        dto.setTax(order.getTax());
        dto.setShipping(order.getShipping());
        dto.setGrandTotal(order.getGrandTotal());
        dto.setPaymentMethod(order.getPaymentMethod());
        dto.setPaymentStatus(order.getPaymentStatus());
        dto.setTransactionId(order.getTransactionId());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setUpdatedAt(order.getUpdatedAt());
        dto.setShippedAt(order.getShippedAt());
        dto.setDeliveredAt(order.getDeliveredAt());
        dto.setCancelledAt(order.getCancelledAt());

        // Convert shipping address
        ShippingAddressDto addressDto = new ShippingAddressDto();
        addressDto.setFullName(order.getShippingAddress().getFullName());
        addressDto.setPhoneNumber(order.getShippingAddress().getPhoneNumber());
        addressDto.setEmail(order.getShippingAddress().getEmail());
        addressDto.setStreetAddress(order.getShippingAddress().getStreetAddress());
        addressDto.setCity(order.getShippingAddress().getCity());
        addressDto.setState(order.getShippingAddress().getState());
        addressDto.setPostalCode(order.getShippingAddress().getPostalCode());
        addressDto.setCountry(order.getShippingAddress().getCountry());
        addressDto.setLandmark(order.getShippingAddress().getLandmark());
        dto.setShippingAddress(addressDto);

        // Convert order items
        List<OrderItemDto> itemDtos = order.getOrderItems().stream()
                .map(this::convertToOrderItemDto)
                .collect(Collectors.toList());
        dto.setOrderItems(itemDtos);

        // Get tracking history
        List<OrderTracking> trackingHistory = orderTrackingRepository.findByOrderIdOrderByTimestampDesc(order.getId());
        List<OrderTrackingDto> trackingDtos = trackingHistory.stream()
                .map(this::convertToOrderTrackingDto)
                .collect(Collectors.toList());
        dto.setTrackingHistory(trackingDtos);

        // Get current status
        OrderTracking currentStatus = orderTrackingRepository.findCurrentStatusByOrderId(order.getId())
                .orElse(null);
        if (currentStatus != null) {
            dto.setCurrentStatus(convertToOrderTrackingDto(currentStatus));
        }

        return dto;
    }

    private OrderItemDto convertToOrderItemDto(OrderItem orderItem) {
        OrderItemDto dto = new OrderItemDto();
        Product product = orderItem.getProduct();

        dto.setId(orderItem.getId());
        dto.setProductId(product.getId());
        dto.setProductName(product.getName());
        dto.setProductImage(!product.getImageUrls().isEmpty() ? product.getImageUrls().get(0) : null);
        dto.setSku(product.getSku());
        dto.setQuantity(orderItem.getQuantity());
        dto.setUnitPrice(orderItem.getUnitPrice());
        dto.setDiscountPrice(orderItem.getDiscountPrice());
        dto.setFinalPrice(orderItem.getDiscountPrice() != null &&
                orderItem.getDiscountPrice().compareTo(BigDecimal.ZERO) > 0 ?
                orderItem.getDiscountPrice() : orderItem.getUnitPrice());
        dto.setTotalPrice(orderItem.getTotalPrice());

        return dto;
    }

    private OrderTrackingDto convertToOrderTrackingDto(OrderTracking tracking) {
        OrderTrackingDto dto = new OrderTrackingDto();
        dto.setId(tracking.getId());
        dto.setStatus(tracking.getStatus());
        dto.setDescription(tracking.getDescription());
        dto.setLocation(tracking.getLocation());
        dto.setTimestamp(tracking.getTimestamp());
        dto.setIsCurrentStatus(tracking.getIsCurrentStatus());
        return dto;
    }

    // Admin dashboard methods
//    public OrderStatisticsDto getOrderStatistics() {
//        User user = getCurrentUser();
//        if (!user.getRole().equals(User.Role.ROLE_ADMIN)) {
//            throw new RuntimeException("Access denied. Admin only.");
//        }
//
//        OrderStatisticsDto stats = new OrderStatisticsDto();
//        stats.setTotalOrders(orderRepository.count());
//        stats.setPendingOrders(orderRepository.countByStatus(Order.OrderStatus.PENDING));
//        stats.setConfirmedOrders(orderRepository.countByStatus(Order.OrderStatus.CONFIRMED));
//        stats.setShippedOrders(orderRepository.countByStatus(Order.OrderStatus.SHIPPED));
//        stats.setDeliveredOrders(orderRepository.countByStatus(Order.OrderStatus.DELIVERED));
//        stats.setCancelledOrders(orderRepository.countByStatus(Order.OrderStatus.CANCELLED));
//
//        // Calculate revenue for current month
//        LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
//        LocalDateTime endOfMonth = LocalDateTime.now();
//        BigDecimal monthlyRevenue = orderRepository.getTotalRevenueBetweenDates(startOfMonth, endOfMonth);
//        stats.setMonthlyRevenue(monthlyRevenue != null ? monthlyRevenue : BigDecimal.ZERO);
//
//        return stats;
//    }
}