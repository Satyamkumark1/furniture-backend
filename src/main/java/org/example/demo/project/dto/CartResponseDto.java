package org.example.demo.project.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class CartResponseDto {
    private List<CartItemDto> cartItems;
    private Integer totalItems;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal shipping;
    private BigDecimal tax;
    private BigDecimal grandTotal;

    public CartResponseDto() {
        this.shipping = BigDecimal.ZERO;
        this.tax = BigDecimal.ZERO;
        this.discount = BigDecimal.ZERO;
    }

    public void calculateTotals() {
        this.totalItems = cartItems.stream()
                .mapToInt(CartItemDto::getQuantity)
                .sum();

        this.subtotal = cartItems.stream()
                .map(CartItemDto::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate tax (10% of subtotal)
        this.tax = this.subtotal.multiply(BigDecimal.valueOf(0.10));

        // Free shipping for orders above ₹5000
        this.shipping = this.subtotal.compareTo(BigDecimal.valueOf(5000)) > 0 ?
                BigDecimal.ZERO : BigDecimal.valueOf(200);

        this.grandTotal = this.subtotal.add(this.tax).add(this.shipping).subtract(this.discount);
    }
}