package com.magic.flower.controller;

import com.magic.flower.model.CartItem;
import com.magic.flower.service.CartService;
import com.magic.flower.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/cart")
@PreAuthorize("hasRole('CLIENT')")
public class CartController {

    @Autowired
    private CartService cartService;

    @Autowired
    private UserService userService;

    // Получить все товары в корзине
    @GetMapping
    public ResponseEntity<List<CartItem>> getCart(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            List<CartItem> cartItems = cartService.getUserCart(userId);
            return ResponseEntity.ok(cartItems);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Получить количество товаров в корзине
    @GetMapping("/count")
    public ResponseEntity<Integer> getCartItemsCount(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            int count = cartService.getCartItemsCount(userId);
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            return ResponseEntity.ok(0);
        }
    }

    // Получить общую сумму корзины
    @GetMapping("/total")
    public ResponseEntity<BigDecimal> getCartTotal(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            BigDecimal total = cartService.getCartTotal(userId);
            return ResponseEntity.ok(total);
        } catch (Exception e) {
            return ResponseEntity.ok(BigDecimal.ZERO);
        }
    }

    // Добавить товар в корзину
    @PostMapping("/items")
    public ResponseEntity<?> addToCart(
            @RequestBody CartItemRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            CartItem cartItem = cartService.addToCart(userId, request.getProductId(), request.getQuantity());
            return ResponseEntity.ok(cartItem);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // Обновить количество товара в корзине
    @PutMapping("/items/{productId}")
    public ResponseEntity<?> updateCartItem(
            @PathVariable Long productId,
            @RequestBody UpdateQuantityRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            CartItem cartItem = cartService.updateCartItem(userId, productId, request.getQuantity());
            if (cartItem == null) {
                return ResponseEntity.ok().build();
            }
            return ResponseEntity.ok(cartItem);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // Удалить товар из корзины
    @DeleteMapping("/items/{productId}")
    public ResponseEntity<?> removeFromCart(
            @PathVariable Long productId,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            cartService.removeFromCart(userId, productId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // Очистить корзину
    @DeleteMapping
    public ResponseEntity<?> clearCart(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            cartService.clearCart(userId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // Проверить, есть ли товар в корзине и получить его количество
    @GetMapping("/items/{productId}")
    public ResponseEntity<CartItemResponse> getCartItem(
            @PathVariable Long productId,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            Optional<CartItem> cartItem = cartService.getCartItem(userId, productId);

            CartItemResponse response = new CartItemResponse();
            if (cartItem.isPresent()) {
                response.setInCart(true);
                response.setQuantity(cartItem.get().getQuantity());
                response.setCartItemId(cartItem.get().getCartItemId());
            } else {
                response.setInCart(false);
                response.setQuantity(0);
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Получить информацию о корзине для нескольких товаров
    @PostMapping("/items/batch")
    public ResponseEntity<List<CartItemResponse>> getCartItemsBatch(
            @RequestBody List<Long> productIds,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            List<CartItemResponse> responses = cartService.getCartItemsBatch(userId, productIds);
            return ResponseEntity.ok(responses);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // НОВЫЙ МЕТОД: Получить информацию о корзине для оформления заказа
    @GetMapping("/checkout-info")
    public ResponseEntity<?> getCartCheckoutInfo(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = getUserId(userDetails);
            List<CartItem> cartItems = cartService.getUserCart(userId);
            BigDecimal total = cartService.getCartTotal(userId);
            int itemsCount = cartService.getCartItemsCount(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("cartItems", cartItems);
            response.put("totalAmount", total);
            response.put("itemsCount", itemsCount);
            response.put("canCheckout", itemsCount > 0);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Ошибка при получении информации о корзине");
            errorResponse.put("cartItems", List.of());
            errorResponse.put("totalAmount", 0);
            errorResponse.put("itemsCount", 0);
            errorResponse.put("canCheckout", false);
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    private Long getUserId(UserDetails userDetails) {
        return userService.findByUsername(userDetails.getUsername()).getUserId();
    }

    // DTO классы
    public static class CartItemRequest {
        private Long productId;
        private Integer quantity;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }

    public static class UpdateQuantityRequest {
        private Integer quantity;

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }

    public static class CartItemResponse {
        private Long productId;
        private boolean inCart;
        private Integer quantity;
        private Long cartItemId;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public boolean isInCart() { return inCart; }
        public void setInCart(boolean inCart) { this.inCart = inCart; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public Long getCartItemId() { return cartItemId; }
        public void setCartItemId(Long cartItemId) { this.cartItemId = cartItemId; }
    }
}