package org.example.demo.project.Service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.example.demo.project.config.RazorpayConfig;
import org.example.demo.project.dto.PaymentOrderResponse;
import org.example.demo.project.model.Payment;
import org.example.demo.project.repositery.OrderRepository;
import org.example.demo.project.repositery.PaymentRepository;
import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.Provider;
import java.util.UUID;

@Service
public class RazorpayService {

    @Autowired
    private RazorpayConfig razorpayConfig;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    private RazorpayClient getRazorpayClient() throws RazorpayException {
        return new RazorpayClient(razorpayConfig.getKeyId(), razorpayConfig.getKeySecret());
    }

    public PaymentOrderResponse createPaymentOrder(org.example.demo.project.model.Order order) {
        try {
            RazorpayClient razorpay = getRazorpayClient();

            JSONObject orderRequest = getJsonObject(order);

            Order razorpayOrder = razorpay.orders.create(orderRequest);

            // Save payment record
            Payment payment = new Payment();
            payment.setOrder(order);
            payment.setRazorpayOrderId(razorpayOrder.get("id"));
            payment.setAmount(order.getGrandTotal());
            payment.setStatus(Payment.PaymentStatus.PENDING);
            paymentRepository.save(payment);

            // Convert to response DTO
            PaymentOrderResponse response = new PaymentOrderResponse();
            response.setId(razorpayOrder.get("id"));
            response.setEntity(razorpayOrder.get("entity"));
            response.setAmount(new BigDecimal(razorpayOrder.get("amount").toString()).divide(BigDecimal.valueOf(100)));
            response.setAmountPaid(new BigDecimal(razorpayOrder.get("amount_paid").toString()).divide(BigDecimal.valueOf(100)));
            response.setAmountDue(new BigDecimal(razorpayOrder.get("amount_due").toString()).divide(BigDecimal.valueOf(100)));
            response.setCurrency(razorpayOrder.get("currency"));
            response.setReceipt(razorpayOrder.get("receipt"));
            response.setStatus(razorpayOrder.get("status"));
            response.setAttempts(razorpayOrder.get("attempts"));
            response.setCreatedAt(Long.parseLong(razorpayOrder.get("created_at").toString()));
            response.setRazorpayKey(razorpayConfig.getKeyId());
            response.setOrderId(String.valueOf(order.getId()));

            return response;

        } catch (RazorpayException e) {
            throw new RuntimeException("Failed to create Razorpay order: " + e.getMessage());
        }
    }

    @NotNull
    private static JSONObject getJsonObject(org.example.demo.project.model.Order order) {
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", order.getGrandTotal().multiply(BigDecimal.valueOf(100)).longValue()); // amount in paise
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", "receipt_" + order.getOrderNumber());
        orderRequest.put("payment_capture", 1); // auto capture

        // Add notes
        JSONObject notes = new JSONObject();
        notes.put("order_id", order.getId().toString());
        notes.put("order_number", order.getOrderNumber());
        orderRequest.put("notes", notes);
        return orderRequest;
    }

    public boolean verifyPaymentSignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        try {
            String payload = razorpayOrderId + "|" + razorpayPaymentId;
            
            // Using Razorpay's utility for signature verification
            // Note: You might need to implement this manually or use a different approach
            // as the Java SDK doesn't have a built-in verify method
            
            // Implement HMAC SHA256 verification
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(
                razorpayConfig.getKeySecret().getBytes(), "HmacSHA256"));
            byte[] signatureBytes = mac.doFinal(payload.getBytes());
            String generatedSignature = bytesToHex(signatureBytes);
            
            return generatedSignature.equals(razorpaySignature);
            
        } catch (Exception e) {
            throw new RuntimeException("Payment signature verification failed: " + e.getMessage());
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    public Payment getPaymentDetails(String razorpayPaymentId) {
        try {
            RazorpayClient razorpay = getRazorpayClient();
            com.razorpay.Payment razorpayPayment = razorpay.payments.fetch(razorpayPaymentId);
            
            // Convert to our payment entity
            Payment payment = paymentRepository.findByRazorpayPaymentId(razorpayPaymentId)
                    .orElse(new Payment());
            
            payment.setRazorpayPaymentId(razorpayPaymentId);
            payment.setAmount(new BigDecimal(razorpayPayment.get("amount").toString()).divide(BigDecimal.valueOf(100)));
            payment.setCurrency(razorpayPayment.get("currency"));
            payment.setStatus(Payment.PaymentStatus.CAPTURED);
            payment.setMethod(razorpayPayment.get("method"));
            payment.setBank(razorpayPayment.has("bank") ? razorpayPayment.get("bank") : null);
            payment.setWallet(razorpayPayment.has("wallet") ? razorpayPayment.get("wallet") : null);
            payment.setVpa(razorpayPayment.has("vpa") ? razorpayPayment.get("vpa") : null);
            payment.setCardId(razorpayPayment.has("card_id") ? razorpayPayment.get("card_id") : null);
            
            return paymentRepository.save(payment);
            
        } catch (RazorpayException e) {
            throw new RuntimeException("Failed to fetch payment details: " + e.getMessage());
        }
    }

    public void processRefund(String razorpayPaymentId, BigDecimal amount, String notes) {
        try {
            RazorpayClient razorpay = getRazorpayClient();
            
            JSONObject refundRequest = new JSONObject();
            refundRequest.put("payment_id", razorpayPaymentId);
            refundRequest.put("amount", amount.multiply(BigDecimal.valueOf(100)).longValue());
            refundRequest.put("notes", new JSONObject().put("notes", notes));
            
            com.razorpay.Refund refund = razorpay.refunds.create(refundRequest);
            
            // Update payment status
            Payment payment = paymentRepository.findByRazorpayPaymentId(razorpayPaymentId)
                    .orElseThrow(() -> new RuntimeException("Payment not found"));
            
            if (amount.compareTo(payment.getAmount()) == 0) {
                payment.setStatus(Payment.PaymentStatus.REFUNDED);
            } else {
                payment.setStatus(Payment.PaymentStatus.PARTIALLY_REFUNDED);
            }
            
            paymentRepository.save(payment);
            
        } catch (RazorpayException e) {
            throw new RuntimeException("Failed to process refund: " + e.getMessage());
        }
    }


}