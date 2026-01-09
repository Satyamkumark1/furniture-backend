package org.example.demo.project.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
@Data
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private BigDecimal unitPrice;

    private BigDecimal discountPrice;

    @Column(nullable = false)
    private BigDecimal totalPrice;

    // Helper method to calculate total price
    public void calculateTotalPrice() {
        BigDecimal finalUnitPrice = discountPrice != null && discountPrice.compareTo(BigDecimal.ZERO) > 0 ?
                discountPrice : unitPrice;
        this.totalPrice = finalUnitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}