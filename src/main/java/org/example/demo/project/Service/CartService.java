package org.example.demo.project.Service;

import org.example.demo.project.dto.AddToCartRequest;
import org.example.demo.project.dto.CartItemDto;
import org.example.demo.project.dto.CartResponseDto;
import org.example.demo.project.model.Cart;
import org.example.demo.project.model.Product;
import org.example.demo.project.model.User;
import org.example.demo.project.repositery.CartRepository;
import org.example.demo.project.repositery.ProductRepository;
import org.example.demo.project.repositery.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CartService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public CartResponseDto addToCart(AddToCartRequest request) {
        User user = getCurrentUser();
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + request.getProductId()));

        if (!product.isActive()) {
            throw new RuntimeException("Product is not available");
        }

        if (product.getStockQuantity() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock. Available: " + product.getStockQuantity());
        }

        // Check if item already exists in cart
        Cart existingCartItem = cartRepository.findByUserIdAndProductId(user.getId(), product.getId()).orElse(null);

        if (existingCartItem != null) {
            // Update quantity
            existingCartItem.setQuantity(existingCartItem.getQuantity() + request.getQuantity());
            cartRepository.save(existingCartItem);
        } else {
            // Create new cart item
            Cart cartItem = new Cart();
            cartItem.setUser(user);
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
            cartRepository.save(cartItem);
        }

        return getCart();
    }

    public CartResponseDto getCart() {
        User user = getCurrentUser();
        List<Cart> cartItems = cartRepository.findByUserId(user.getId());

        CartResponseDto response = new CartResponseDto();
        List<CartItemDto> cartItemDtos = cartItems.stream()
                .map(this::convertToCartItemDto)
                .collect(Collectors.toList());

        response.setCartItems(cartItemDtos);
        response.calculateTotals();
        return response;
    }

    public CartResponseDto updateCartItem(Long productId, Integer quantity) {
        User user = getCurrentUser();

        if (quantity <= 0) {
            removeFromCart(productId);
            return getCart();
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (product.getStockQuantity() < quantity) {
            throw new RuntimeException("Insufficient stock. Available: " + product.getStockQuantity());
        }

        Cart cartItem = cartRepository.findByUserIdAndProductId(user.getId(), productId)
                .orElseThrow(() -> new RuntimeException("Item not found in cart"));

        cartItem.setQuantity(quantity);
        cartRepository.save(cartItem);

        return getCart();
    }

    public CartResponseDto removeFromCart(Long productId) {
        User user = getCurrentUser();
        Cart cartItem = cartRepository.findByUserIdAndProductId(user.getId(), productId)
                .orElseThrow(() -> new RuntimeException("Item not found in cart"));

        cartRepository.delete(cartItem);
        return getCart();
    }

    public void clearCart() {
        User user = getCurrentUser();
        cartRepository.clearUserCart(user.getId());
    }

    public Integer getCartItemsCount() {
        User user = getCurrentUser();
        return cartRepository.getTotalCartItemsCount(user.getId());
    }

    private CartItemDto convertToCartItemDto(Cart cart) {
        CartItemDto dto = new CartItemDto();
        Product product = cart.getProduct();

        dto.setId(cart.getId());
        dto.setProductId(product.getId());
        dto.setProductName(product.getName());
        dto.setProductImage(!product.getImageUrls().isEmpty() ? product.getImageUrls().get(0) : null);
        dto.setProductPrice(product.getPrice());
        dto.setDiscountPrice(product.getDiscountPrice());
        dto.setQuantity(cart.getQuantity());
        dto.setStockQuantity(product.getStockQuantity());

        return dto;
    }

    public CartResponseDto increaseQuantity(Long productId) {
        User user = getCurrentUser();
        Cart cartItem = cartRepository.findByUserIdAndProductId(user.getId(), productId)
                .orElseThrow(() -> new RuntimeException("Item not found in cart"));

        Product product = cartItem.getProduct();
        if (product.getStockQuantity() <= cartItem.getQuantity()) {
            throw new RuntimeException("Cannot add more items. Maximum stock available: " + product.getStockQuantity());
        }

        cartItem.increaseQuantity();
        cartRepository.save(cartItem);

        return getCart();
    }

    public CartResponseDto decreaseQuantity(Long productId) {
        User user = getCurrentUser();
        Cart cartItem = cartRepository.findByUserIdAndProductId(user.getId(), productId)
                .orElseThrow(() -> new RuntimeException("Item not found in cart"));

        cartItem.decreaseQuantity();
        if (cartItem.getQuantity() == 0) {
            cartRepository.delete(cartItem);
        } else {
            cartRepository.save(cartItem);
        }

        return getCart();
    }
}