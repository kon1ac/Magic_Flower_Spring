package com.magic.flower.service;

import com.magic.flower.controller.CartController;
import com.magic.flower.exception.ResourceNotFoundException;
import com.magic.flower.model.CartItem;
import com.magic.flower.model.Product;
import com.magic.flower.model.User;
import com.magic.flower.repository.CartItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CartService {

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private ProductService productService;

    public List<CartItem> getUserCart(Long userId) {
        return cartItemRepository.findByUserUserId(userId);
    }

    public int getCartItemsCount(Long userId) {
        List<CartItem> cartItems = getUserCart(userId);
        return cartItems.stream().mapToInt(CartItem::getQuantity).sum();
    }

    public CartItem addToCart(Long userId, Long productId, Integer quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Количество должно быть положительным");
        }

        User user = userService.findById(userId);
        Product product = productService.getProductById(productId);

        // Проверяем доступность товара
        if (!product.getIsActive()) {
            throw new IllegalArgumentException("Товар недоступен");
        }

        if (product.getStockQuantity() < quantity) {
            throw new IllegalArgumentException("Недостаточно товара на складе. Доступно: " + product.getStockQuantity());
        }

        // Проверяем, есть ли уже товар в корзине
        Optional<CartItem> existingItem = cartItemRepository.findByUserUserIdAndProductProductId(userId, productId);

        if (existingItem.isPresent()) {
            // Обновляем количество существующего товара
            CartItem cartItem = existingItem.get();
            int newQuantity = cartItem.getQuantity() + quantity;

            // Проверяем, не превышает ли новое количество доступный запас
            if (product.getStockQuantity() < newQuantity) {
                throw new IllegalArgumentException("Недостаточно товара на складе. Доступно: " + product.getStockQuantity());
            }

            cartItem.setQuantity(newQuantity);
            cartItem.setSubtotal(product.getPrice().multiply(BigDecimal.valueOf(newQuantity)));
            return cartItemRepository.save(cartItem);
        } else {
            // Создаем новый элемент корзины
            CartItem newItem = new CartItem();
            newItem.setUser(user);
            newItem.setProduct(product);
            newItem.setQuantity(quantity);
            newItem.setUnitPrice(product.getPrice());
            newItem.setSubtotal(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
            return cartItemRepository.save(newItem);
        }
    }

    public CartItem updateCartItem(Long userId, Long productId, Integer quantity) {
        if (quantity <= 0) {
            removeFromCart(userId, productId);
            return null;
        }

        CartItem cartItem = cartItemRepository.findByUserUserIdAndProductProductId(userId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Товар не найден в корзине"));

        Product product = productService.getProductById(productId);

        // Проверяем доступность товара
        if (!product.getIsActive()) {
            throw new IllegalArgumentException("Товар недоступен");
        }

        if (product.getStockQuantity() < quantity) {
            throw new IllegalArgumentException("Недостаточно товара на складе. Доступно: " + product.getStockQuantity());
        }

        cartItem.setQuantity(quantity);
        cartItem.setSubtotal(cartItem.getUnitPrice().multiply(BigDecimal.valueOf(quantity)));

        return cartItemRepository.save(cartItem);
    }

    public void removeFromCart(Long userId, Long productId) {
        CartItem cartItem = cartItemRepository.findByUserUserIdAndProductProductId(userId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Товар не найден в корзине"));
        cartItemRepository.delete(cartItem);
    }

    public void clearCart(Long userId) {
        List<CartItem> cartItems = getUserCart(userId);
        cartItemRepository.deleteAll(cartItems);
    }

    public BigDecimal getCartTotal(Long userId) {
        List<CartItem> cartItems = getUserCart(userId);
        return cartItems.stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Дополнительные методы
    public boolean isProductInCart(Long userId, Long productId) {
        return cartItemRepository.findByUserUserIdAndProductProductId(userId, productId).isPresent();
    }

    public Optional<CartItem> getCartItem(Long userId, Long productId) {
        return cartItemRepository.findByUserUserIdAndProductProductId(userId, productId);
    }

    public List<CartController.CartItemResponse> getCartItemsBatch(Long userId, List<Long> productIds) {
        List<CartController.CartItemResponse> responses = new ArrayList<>();

        for (Long productId : productIds) {
            CartController.CartItemResponse response = new CartController.CartItemResponse();
            response.setProductId(productId);

            Optional<CartItem> cartItem = getCartItem(userId, productId);
            if (cartItem.isPresent()) {
                response.setInCart(true);
                response.setQuantity(cartItem.get().getQuantity());
                response.setCartItemId(cartItem.get().getCartItemId());
            } else {
                response.setInCart(false);
                response.setQuantity(0);
            }

            responses.add(response);
        }

        return responses;
    }
}