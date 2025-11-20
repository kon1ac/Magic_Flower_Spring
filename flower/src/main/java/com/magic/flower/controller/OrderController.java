package com.magic.flower.controller;

import com.magic.flower.model.Order;
import com.magic.flower.model.OrderItem;
import com.magic.flower.model.User;
import com.magic.flower.service.OrderService;
import com.magic.flower.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserService userService;

    // ========== CLIENT ENDPOINTS ==========

    /**
     * Создать новый заказ из корзины
     */
    @PostMapping("/create-from-cart")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> createOrderFromCart(
            @RequestBody OrderCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userService.findByUsername(userDetails.getUsername());
            System.out.println("🛒 Создание заказа из корзины для пользователя: " + user.getUserId());

            // Валидация
            if (request.getShippingAddress() == null || request.getShippingAddress().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "Адрес доставки обязателен",
                        "message", "Пожалуйста, укажите адрес доставки"
                ));
            }

            Order order = orderService.createOrderFromCart(
                    user,
                    request.getShippingAddress(),
                    request.getCustomerNotes()
            );

            System.out.println("✅ Заказ успешно создан: #" + order.getOrderId());
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "order", order,
                    "message", "Заказ успешно оформлен"
            ));

        } catch (Exception e) {
            System.err.println("❌ Ошибка при создании заказа: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Ошибка при оформлении заказа",
                    "message", e.getMessage(),
                    "timestamp", LocalDateTime.now()
            ));
        }
    }

    /**
     * Получить все заказы текущего пользователя
     */
    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<List<Order>> getUserOrders(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userService.findByUsername(userDetails.getUsername());
            List<Order> orders = orderService.getUserOrders(user.getUserId());
            return ResponseEntity.ok(orders);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Получить заказ по ID для текущего пользователя
     */
    @GetMapping("/my/{id}")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Order> getUserOrderById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userService.findByUsername(userDetails.getUsername());
            Order order = orderService.getOrderById(id);

            // Проверяем, что пользователь является владельцем заказа
            if (!order.getUser().getUserId().equals(user.getUserId())) {
                return ResponseEntity.status(403).build();
            }

            return ResponseEntity.ok(order);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Отменить заказ
     */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> cancelOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userService.findByUsername(userDetails.getUsername());
            Order order = orderService.getOrderById(id);

            // Проверяем, что пользователь является владельцем заказа
            if (!order.getUser().getUserId().equals(user.getUserId())) {
                return ResponseEntity.status(403).body(Map.of(
                        "error", "Доступ запрещен",
                        "message", "Вы не можете отменить этот заказ"
                ));
            }

            Order cancelledOrder = orderService.cancelOrder(id);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "order", cancelledOrder,
                    "message", "Заказ успешно отменен"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Ошибка при отмене заказа",
                    "message", e.getMessage()
            ));
        }
    }

    // ========== MANAGER/ADMIN ENDPOINTS ==========

    @GetMapping
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<List<Order>> getAllOrders() {
        List<Order> orders = orderService.getAllOrders();
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<Order> getOrderById(@PathVariable Long id) {
        try {
            Order order = orderService.getOrderById(id);
            return ResponseEntity.ok(order);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Взять заказ в работу - ДОБАВИТЬ ЭТОТ МЕТОД
     */
    @PostMapping("/{id}/take")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<?> takeOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User manager = userService.findByUsername(userDetails.getUsername());
            System.out.println("🔄 Менеджер " + manager.getUserId() + " пытается взять заказ #" + id + " в работу");

            Order updatedOrder = orderService.takeOrder(id, manager);

            System.out.println("✅ Заказ #" + id + " успешно взят в работу менеджером " + manager.getUserId());
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "order", updatedOrder,
                    "message", "Заказ успешно взят в работу"
            ));
        } catch (Exception e) {
            System.err.println("❌ Ошибка при взятии заказа в работу: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Ошибка при взятии заказа в работу",
                    "message", e.getMessage()
            ));
        }
    }

    /**
     * Завершить заказ - ДОБАВИТЬ ЭТОТ МЕТОД
     */
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<?> completeOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User manager = userService.findByUsername(userDetails.getUsername());
            Order updatedOrder = orderService.completeOrder(id, manager);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "order", updatedOrder,
                    "message", "Заказ успешно завершен"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Ошибка при завершении заказа",
                    "message", e.getMessage()
            ));
        }
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam String status,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User manager = userService.findByUsername(userDetails.getUsername());
            Order updatedOrder = orderService.updateOrderStatus(id, status, manager);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "order", updatedOrder,
                    "message", "Статус заказа обновлен"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Ошибка при обновлении статуса",
                    "message", e.getMessage()
            ));
        }
    }

    // ========== ANALYTICS ENDPOINTS ==========

    @GetMapping("/stats/count")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<?> getOrderStats() {
        try {
            Long totalOrders = orderService.getTotalOrdersCount();
            Long pendingOrders = orderService.getOrdersCountByStatus("pending");
            Long processingOrders = orderService.getOrdersCountByStatus("processing");
            Long completedOrders = orderService.getOrdersCountByStatus("completed");
            Long cancelledOrders = orderService.getOrdersCountByStatus("cancelled");

            return ResponseEntity.ok(Map.of(
                    "totalOrders", totalOrders,
                    "pendingOrders", pendingOrders,
                    "processingOrders", processingOrders,
                    "completedOrders", completedOrders,
                    "cancelledOrders", cancelledOrders
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Ошибка при получении статистики",
                    "message", e.getMessage()
            ));
        }
    }

    @GetMapping("/stats/revenue")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<?> getTotalRevenue() {
        try {
            BigDecimal revenue = orderService.getTotalRevenue();
            return ResponseEntity.ok(Map.of(
                    "revenue", revenue,
                    "currency", "RUB"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Ошибка при расчете выручки",
                    "message", e.getMessage()
            ));
        }
    }

    // ========== DTO CLASSES ==========

    public static class OrderCreateRequest {
        private String shippingAddress;
        private String customerNotes;

        // Getters and setters
        public String getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
        public String getCustomerNotes() { return customerNotes; }
        public void setCustomerNotes(String customerNotes) { this.customerNotes = customerNotes; }
    }
}