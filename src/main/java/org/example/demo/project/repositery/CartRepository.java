package org.example.demo.project.repositery;

import org.example.demo.project.model.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    List<Cart> findByUserId(Long userId);

    Optional<Cart> findByUserIdAndProductId(Long userId, Long productId);

    @Query("SELECT SUM(c.quantity) FROM Cart c WHERE c.user.id = :userId")
    Integer getTotalCartItemsCount(@Param("userId") Long userId);

    @Query("SELECT SUM(c.quantity * p.price) FROM Cart c JOIN c.product p WHERE c.user.id = :userId")
    BigDecimal getCartTotalPrice(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM Cart c WHERE c.user.id = :userId")
    void clearUserCart(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM Cart c WHERE c.user.id = :userId AND c.product.id = :productId")
    void removeFromCart(@Param("userId") Long userId, @Param("productId") Long productId);

    boolean existsByUserIdAndProductId(Long userId, Long productId);
}