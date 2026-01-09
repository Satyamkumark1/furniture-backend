package org.example.demo.project.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WishlistItemDto {
    private Long id;
    private Long productId;
    private String productName;
    private String productDescription;
    private String productImage;
    private BigDecimal price;
    private BigDecimal discountPrice;
    private BigDecimal finalPrice;
    private String sku;
    private Boolean inStock;
    private LocalDateTime addedDate;

    public BigDecimal getFinalPrice() {
        return discountPrice != null && discountPrice.compareTo(BigDecimal.ZERO) > 0 ?
                discountPrice : price;
    }

    public Boolean getInStock() {
        return true; // This would come from product stock
    }
}