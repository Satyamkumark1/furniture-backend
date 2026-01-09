package org.example.demo.project.dto;


import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.example.demo.project.model.Order;

@Data
public class CreateOrderRequest {

    @NotNull(message = "Shipping address is required")
    @Valid
    private ShippingAddressDto shippingAddress;

    @NotNull(message = "Payment method is required")
    private Order.PaymentMethod paymentMethod;

    private String transactionId;

    // Optional: If creating order from cart, otherwise provide items
    private Boolean useCart = true;

    // Optional: For direct order without cart
    private Long productId;
    private Integer quantity;
}
