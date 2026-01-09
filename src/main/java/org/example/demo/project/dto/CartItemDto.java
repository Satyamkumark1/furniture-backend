package org.example.demo.project.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartItemDto {
    private Long id;
    private Long productId;
    private String productName;
    private String productImage;
    private BigDecimal productPrice;
    private BigDecimal discountPrice;
    private BigDecimal finalPrice;
    private Integer quantity;
    private BigDecimal totalPrice;
    private Integer stockQuantity;
    private Boolean inStock;

    // Helper methods
    public BigDecimal getFinalPrice() {
        return discountPrice != null && discountPrice.compareTo(BigDecimal.ZERO) > 0 ?
                discountPrice : productPrice;
    }

    public BigDecimal getTotalPrice() {
        return getFinalPrice().multiply(BigDecimal.valueOf(quantity));
    }

    public Boolean getInStock() {
        return stockQuantity >= quantity;
    }
}