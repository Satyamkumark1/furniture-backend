package org.example.demo.project.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProductResponseDto {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal discountPrice;
    private String sku;
    private String material;
    private String dimensions;
    private String color;
    private String weight;
    private Integer stockQuantity;
    private List<String> imageUrls;
    private CategoryDto category;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Calculated fields
    public BigDecimal getFinalPrice() {
        return discountPrice != null && discountPrice.compareTo(BigDecimal.ZERO) > 0 ?
                discountPrice : price;
    }

    public Boolean getInStock() {
        return stockQuantity > 0;
    }

    public BigDecimal getDiscountPercentage() {
        if (discountPrice != null && discountPrice.compareTo(BigDecimal.ZERO) > 0 &&
                price.compareTo(BigDecimal.ZERO) > 0) {
            return price.subtract(discountPrice)
                    .divide(price, 2, BigDecimal.ROUND_HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }
        return BigDecimal.ZERO;
    }
}