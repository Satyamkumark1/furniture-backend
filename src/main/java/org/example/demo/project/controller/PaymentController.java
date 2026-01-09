package org.example.demo.project.controller;


import jakarta.validation.Valid;
import org.example.demo.project.Service.PaymentService;
import org.example.demo.project.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @PostMapping("/create-order")
    public ResponseEntity<?> createPaymentOrder(@Valid @RequestBody PaymentOrderRequest request) {
        try {
            PaymentOrderResponse response = paymentService.createPaymentOrder(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verifyPayment(@Valid @RequestBody PaymentVerificationRequest request) {
        try {
            PaymentResponseDto response = paymentService.verifyPayment(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<?> getPaymentByOrderId(@PathVariable Long orderId) {
        try {
            PaymentResponseDto payment = paymentService.getPaymentByOrderId(orderId);
            return ResponseEntity.ok(payment);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @GetMapping("/order/{orderId}/all")
    public ResponseEntity<?> getOrderPayments(@PathVariable Long orderId) {
        try {
            List<PaymentResponseDto> payments = paymentService.getOrderPayments(orderId);
            return ResponseEntity.ok(payments);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PostMapping(value = "/webhook", consumes = {"application/json", "application/octet-stream"})
    public ResponseEntity<?> handleWebhook(@RequestBody WebhookEvent webhookEvent,
                                           @RequestHeader("X-Razorpay-Signature") String signature) {
        try {
            // Verify webhook signature (simplified - in production, verify with webhook secret)
            paymentService.processPaymentWebhook(webhookEvent);

            Map<String, String> response = new HashMap<>();
            response.put("status", "success");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PostMapping("/refund")
    public ResponseEntity<?> initiateRefund(@RequestParam Long orderId,
                                            @RequestParam BigDecimal amount,
                                            @RequestParam String reason) {
        try {
            paymentService.initiateRefund(orderId, amount, reason);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Refund initiated successfully");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }
}