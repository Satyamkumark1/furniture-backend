package org.example.demo.project.Service;


import org.example.demo.project.dto.*;
import org.example.demo.project.model.Order;
import org.example.demo.project.model.Payment;
import org.example.demo.project.repositery.OrderRepository;
import org.example.demo.project.repositery.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class PaymentService {

    @Autowired
    private RazorpayService razorpayService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderService orderService;

    public PaymentOrderResponse createPaymentOrder(PaymentOrderRequest request) {
        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Verify user owns the order
        String userEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!order.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("Access denied");
        }

        // Check if order is already paid
        if (!order.getPaymentStatus().equals("PENDING")) {
            throw new RuntimeException("Order payment already processed");
        }

        return razorpayService.createPaymentOrder(order);
    }

    public PaymentResponseDto verifyPayment(PaymentVerificationRequest request) {
        // Verify payment signature
        boolean isValidSignature = razorpayService.verifyPaymentSignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
        );

        if (!isValidSignature) {
            throw new RuntimeException("Invalid payment signature");
        }

        // Get payment details from Razorpay
        Payment payment = razorpayService.getPaymentDetails(request.getRazorpayPaymentId());
        payment.setRazorpaySignature(request.getRazorpaySignature());
        payment.setCompletedAt(LocalDateTime.now());

        // Update order status
        Order order = payment.getOrder();
        order.setPaymentStatus("PAID");
        order.setTransactionId(request.getRazorpayPaymentId());
        order.setStatus(Order.OrderStatus.CONFIRMED);
        orderRepository.save(order);

        // Update order tracking
        orderService.updateOrderStatus(order.getId(),
                new OrderStatusUpdateRequest(Order.OrderStatus.CONFIRMED, "Payment received and order confirmed", "Payment Gateway"));

        Payment savedPayment = paymentRepository.save(payment);
        return convertToPaymentResponseDto(savedPayment);
    }

    public PaymentResponseDto getPaymentByOrderId(Long orderId) {
        String userEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!order.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("Access denied");
        }

        Payment payment = paymentRepository.findByOrderIdAndStatus(orderId, Payment.PaymentStatus.CAPTURED)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        return convertToPaymentResponseDto(payment);
    }

    public List<PaymentResponseDto> getOrderPayments(Long orderId) {
        String userEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!order.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("Access denied");
        }

        List<Payment> payments = paymentRepository.findByOrderId(orderId);
        return payments.stream()
                .map(this::convertToPaymentResponseDto)
                .collect(Collectors.toList());
    }

    public void processPaymentWebhook(WebhookEvent webhookEvent) {
        try {
            String event = webhookEvent.getEvent();
            Object payload = webhookEvent.getPayload();

            if (payload instanceof Map) {
                Map<String, Object> paymentPayload = (Map<String, Object>) ((Map<?, ?>) payload).get("payment");
                Map<String, Object> entity = (Map<String, Object>) paymentPayload.get("entity");

                String razorpayPaymentId = (String) entity.get("id");
                String razorpayOrderId = (String) entity.get("order_id");
                String status = (String) entity.get("status");

                // Find existing payment or create new
                Payment payment = paymentRepository.findByRazorpayPaymentId(razorpayPaymentId)
                        .orElse(paymentRepository.findByRazorpayOrderId(razorpayOrderId)
                                .orElse(new Payment()));

                payment.setRazorpayPaymentId(razorpayPaymentId);
                payment.setRazorpayOrderId(razorpayOrderId);

                if ("captured".equals(status)) {
                    payment.setStatus(Payment.PaymentStatus.CAPTURED);
                    payment.setCompletedAt(LocalDateTime.now());

                    // Update order status
                    Order order = payment.getOrder();
                    if (order != null) {
                        order.setPaymentStatus("PAID");
                        order.setStatus(Order.OrderStatus.CONFIRMED);
                        order.setTransactionId(razorpayPaymentId);
                        orderRepository.save(order);

                        // Update order tracking
                        orderService.updateOrderStatus(order.getId(),
                                new OrderStatusUpdateRequest(Order.OrderStatus.CONFIRMED,
                                        "Payment received via webhook", "Payment Gateway"));
                    }
                } else if ("failed".equals(status)) {
                    payment.setStatus(Payment.PaymentStatus.FAILED);
                    payment.setErrorCode((String) entity.get("error_code"));
                    payment.setErrorDescription((String) entity.get("error_description"));
                }

                paymentRepository.save(payment);
            }
        } catch (Exception e) {
            throw new RuntimeException("Webhook processing failed: " + e.getMessage());
        }
    }

    public void initiateRefund(Long orderId, BigDecimal amount, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        Payment payment = paymentRepository.findByOrderIdAndStatus(orderId, Payment.PaymentStatus.CAPTURED)
                .orElseThrow(() -> new RuntimeException("No captured payment found for order"));

        if (amount.compareTo(BigDecimal.ZERO) <= 0 || amount.compareTo(payment.getAmount()) > 0) {
            throw new RuntimeException("Invalid refund amount");
        }

        razorpayService.processRefund(payment.getRazorpayPaymentId(), amount, reason);

        // Update order status if full refund
        if (amount.compareTo(payment.getAmount()) == 0) {
            order.setStatus(Order.OrderStatus.REFUNDED);
            orderRepository.save(order);
        }
    }

    private PaymentResponseDto convertToPaymentResponseDto(Payment payment) {
        PaymentResponseDto dto = new PaymentResponseDto();
        dto.setId(payment.getId());
        dto.setOrderId(payment.getOrder().getId());
        dto.setOrderNumber(payment.getOrder().getOrderNumber());
        dto.setRazorpayOrderId(payment.getRazorpayOrderId());
        dto.setRazorpayPaymentId(payment.getRazorpayPaymentId());
        dto.setStatus(payment.getStatus());
        dto.setAmount(payment.getAmount());
        dto.setCurrency(payment.getCurrency());
        dto.setMethod(payment.getMethod());
        dto.setBank(payment.getBank());
        dto.setWallet(payment.getWallet());
        dto.setVpa(payment.getVpa());
        dto.setErrorCode(payment.getErrorCode());
        dto.setErrorDescription(payment.getErrorDescription());
        dto.setCreatedAt(payment.getCreatedAt());
        dto.setCompletedAt(payment.getCompletedAt());
        return dto;
    }
}