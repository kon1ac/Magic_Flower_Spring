package com.magic.flower.repository;

import com.magic.flower.model.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUserUserId(Long userId);
    Optional<CartItem> findByUserUserIdAndProductProductId(Long userId, Long productId);
    void deleteByUserUserId(Long userId);
    void deleteByUserUserIdAndProductProductId(Long userId, Long productId);
    boolean existsByUserUserIdAndProductProductId(Long userId, Long productId);
}