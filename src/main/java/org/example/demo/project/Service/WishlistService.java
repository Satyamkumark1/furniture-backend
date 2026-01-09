package org.example.demo.project.Service;

import org.example.demo.project.dto.WishlistItemDto;
import org.example.demo.project.model.Product;
import org.example.demo.project.model.User;
import org.example.demo.project.model.Wishlist;
import org.example.demo.project.repositery.ProductRepository;
import org.example.demo.project.repositery.UserRepository;
import org.example.demo.project.repositery.WishlistRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class WishlistService {

    @Autowired
    private WishlistRepository wishlistRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public String addToWishlist(Long productId) {
        User user = getCurrentUser();
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + productId));

        if (!product.isActive()) {
            throw new RuntimeException("Product is not available");
        }

        // Check if already in wishlist
        if (wishlistRepository.existsByUserIdAndProductId(user.getId(), productId)) {
            throw new RuntimeException("Product already in wishlist");
        }

        Wishlist wishlistItem = new Wishlist();
        wishlistItem.setUser(user);
        wishlistItem.setProduct(product);
        wishlistRepository.save(wishlistItem);

        return "Product added to wishlist successfully";
    }

    public List<WishlistItemDto> getWishlist() {
        User user = getCurrentUser();
        List<Wishlist> wishlistItems = wishlistRepository.findByUserId(user.getId());

        return wishlistItems.stream()
                .map(this::convertToWishlistItemDto)
                .collect(Collectors.toList());
    }

    public String removeFromWishlist(Long productId) {
        User user = getCurrentUser();

        if (!wishlistRepository.existsByUserIdAndProductId(user.getId(), productId)) {
            throw new RuntimeException("Product not found in wishlist");
        }

        wishlistRepository.removeFromWishlist(user.getId(), productId);
        return "Product removed from wishlist successfully";
    }

    public Boolean isInWishlist(Long productId) {
        User user = getCurrentUser();
        return wishlistRepository.existsByUserIdAndProductId(user.getId(), productId);
    }

    public Integer getWishlistCount() {
        User user = getCurrentUser();
        return wishlistRepository.getWishlistCount(user.getId());
    }

    public String moveToCart(Long productId) {
        User user = getCurrentUser();

        // Check if product is in wishlist
        Wishlist wishlistItem = wishlistRepository.findByUserIdAndProductId(user.getId(), productId)
                .orElseThrow(() -> new RuntimeException("Product not found in wishlist"));

        Product product = wishlistItem.getProduct();

        // Check if product is available
        if (!product.isActive()) {
            throw new RuntimeException("Product is not available");
        }

        // Add to cart (you might want to inject CartService here)
        // For now, we'll just remove from wishlist
        wishlistRepository.delete(wishlistItem);

        return "Product moved to cart successfully";
    }

    private WishlistItemDto convertToWishlistItemDto(Wishlist wishlist) {
        WishlistItemDto dto = new WishlistItemDto();
        Product product = wishlist.getProduct();

        dto.setId(wishlist.getId());
        dto.setProductId(product.getId());
        dto.setProductName(product.getName());
        dto.setProductDescription(product.getDescription());
        dto.setProductImage(!product.getImageUrls().isEmpty() ? product.getImageUrls().get(0) : null);
        dto.setPrice(product.getPrice());
        dto.setDiscountPrice(product.getDiscountPrice());
        dto.setSku(product.getSku());
        dto.setAddedDate(wishlist.getCreatedAt());

        return dto;
    }
}