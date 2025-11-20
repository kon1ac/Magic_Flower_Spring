package com.magic.flower.service;

import com.magic.flower.exception.BusinessException;
import com.magic.flower.exception.ResourceNotFoundException;
import com.magic.flower.model.*;
import com.magic.flower.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductService productService;

    @Autowired
    private UserService userService;

    @Autowired
    private CartService cartService;

    // ========== ORDER CREATION FROM CART ==========

    /**
     * Создать заказ из корзины пользователя
     */
    public Order createOrderFromCart(User user, String shippingAddress, String customerNotes) {
        // Получаем товары из корзины
        List<CartItem> cartItems = cartService.getUserCart(user.getUserId());

        if (cartItems == null || cartItems.isEmpty()) {
            throw new BusinessException("Корзина пуста");
        }

        // Создаем заказ
        Order order = new Order();
        order.setUser(user);
        order.setShippingAddress(shippingAddress);
        order.setCustomerNotes(customerNotes);
        order.setOrderDate(LocalDateTime.now());
        order.setStatus("pending");

        // Конвертируем CartItem в OrderItem
        List<OrderItem> orderItems = cartItems.stream().map(cartItem -> {
            Product product = cartItem.getProduct();

            // Проверяем доступность товара
            if (!product.getIsActive()) {
                throw new BusinessException("Товар '" + product.getProductName() + "' недоступен");
            }

            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new BusinessException("Недостаточно товара '" + product.getProductName() +
                        "'. Доступно: " + product.getStockQuantity() + ", запрошено: " + cartItem.getQuantity());
            }

            // Создаем OrderItem
            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(product);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(cartItem.getUnitPrice());
            orderItem.setSubtotal(cartItem.getSubtotal());
            orderItem.setOrder(order);

            return orderItem;
        }).collect(Collectors.toList());

        // Рассчитываем общую сумму
        BigDecimal totalAmount = orderItems.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        order.setTotalAmount(totalAmount);
        order.setOrderItems(orderItems);

        // Резервируем товары на складе
        reserveStockForOrder(order);

        // Сохраняем заказ
        Order savedOrder = orderRepository.save(order);

        // Очищаем корзину
        cartService.clearCart(user.getUserId());

        return savedOrder;
    }

    /**
     * Создать заказ для пользователя
     */
    public Order createOrderForUser(Order order, List<OrderItem> orderItems, User user) {
        order.setUser(user);
        return createOrder(order, orderItems);
    }

    /**
     * Основной метод создания заказа
     */
    public Order createOrder(Order order, List<OrderItem> orderItems) {
        validateOrder(order, orderItems);

        // Очищаем существующие товары и добавляем новые
        order.getOrderItems().clear();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItem item : orderItems) {
            validateOrderItem(item);

            Product product = productService.getProductById(item.getProduct().getProductId());
            item.setUnitPrice(product.getPrice());
            item.setSubtotal(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));

            order.addOrderItem(item);
            totalAmount = totalAmount.add(item.getSubtotal());
        }

        order.setTotalAmount(totalAmount);
        order.setOrderDate(LocalDateTime.now());
        order.setStatus("pending");

        // Резервируем товары для заказанных позиций
        reserveStockForOrder(order);

        return orderRepository.save(order);
    }

    // ========== BASIC CRUD OPERATIONS ==========

    public List<Order> getAllOrders() {
        return orderRepository.findAllByOrderByOrderDateDesc();
    }

    public List<Order> getUserOrders(Long userId) {
        return orderRepository.findByUserUserIdOrderByOrderDateDesc(userId);
    }

    public List<Order> getOrdersByStatus(String status) {
        return orderRepository.findByStatusOrderByOrderDateDesc(status);
    }

    public List<Order> getManagerOrders(Long managerId) {
        return orderRepository.findByManagerUserIdOrderByOrderDateDesc(managerId);
    }

    public List<Order> getRecentOrders(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        return orderRepository.findByOrderDateAfterOrderByOrderDateDesc(since);
    }

    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден с id: " + id));
    }

    public Order saveOrder(Order order) {
        return orderRepository.save(order);
    }

    public void deleteOrder(Long id) {
        Order order = getOrderById(id);
        if (!"cancelled".equals(order.getStatus())) {
            throw new BusinessException("Только отмененные заказы могут быть удалены");
        }
        orderRepository.delete(order);
    }

    // ========== ORDER STATUS MANAGEMENT ==========

    public Order updateOrderStatus(Long orderId, String status, User manager) {
        Order order = getOrderById(orderId);

        if (!isValidStatus(status)) {
            throw new BusinessException("Неверный статус заказа: " + status);
        }

        String previousStatus = order.getStatus();
        order.setStatus(status);

        if (manager != null) {
            order.setManager(manager);
        }

        handleStockOnStatusChange(order, previousStatus, status);
        return orderRepository.save(order);
    }

    public Order takeOrder(Long orderId, User manager) {
        try {
            System.out.println("🔄 Попытка взять заказ #" + orderId + " в работу менеджером: " + manager.getUserId());

            Order order = getOrderById(orderId);

            System.out.println("📦 Текущий статус заказа: " + order.getStatus());
            System.out.println("👤 Менеджер: " + (manager != null ? manager.getUserId() : "null"));
            System.out.println("📋 Количество товаров в заказе: " + (order.getOrderItems() != null ? order.getOrderItems().size() : "null"));

            if (!"pending".equals(order.getStatus())) {
                String errorMsg = "Заказ не может быть взят в работу. Текущий статус: " + order.getStatus();
                System.err.println("❌ " + errorMsg);
                throw new BusinessException(errorMsg);
            }

            if (manager == null) {
                String errorMsg = "Менеджер не может быть null";
                System.err.println("❌ " + errorMsg);
                throw new BusinessException(errorMsg);
            }

            // Проверяем, что менеджер существует в базе
            User existingManager = userService.findById(manager.getUserId());
            if (existingManager == null) {
                String errorMsg = "Менеджер с ID " + manager.getUserId() + " не найден";
                System.err.println("❌ " + errorMsg);
                throw new BusinessException(errorMsg);
            }

            order.setStatus("processing");
            order.setManager(existingManager); // Используем менеджера из базы данных

            Order savedOrder = orderRepository.save(order);

            System.out.println("✅ Заказ #" + orderId + " успешно взят в работу менеджером " + existingManager.getUserId());
            System.out.println("📊 Новый статус: " + savedOrder.getStatus());
            System.out.println("👤 Назначенный менеджер: " + (savedOrder.getManager() != null ? savedOrder.getManager().getUserId() : "null"));

            return savedOrder;
        } catch (ResourceNotFoundException e) {
            System.err.println("❌ Заказ не найден: " + e.getMessage());
            throw e;
        } catch (BusinessException e) {
            System.err.println("❌ Бизнес-ошибка: " + e.getMessage());
            throw e;
        } catch (Exception e) {
            System.err.println("❌ Неожиданная ошибка при взятии заказа в работу: " + e.getMessage());
            e.printStackTrace();
            throw new BusinessException("Внутренняя ошибка при взятии заказа в работу: " + e.getMessage());
        }
    }


    public Order completeOrder(Long orderId, User manager) {
        Order order = getOrderById(orderId);

        if (!"processing".equals(order.getStatus())) {
            throw new BusinessException("Заказ не может быть завершен. Текущий статус: " + order.getStatus());
        }

        order.setStatus("completed");
        if (manager != null) {
            order.setManager(manager);
        }

        return orderRepository.save(order);
    }

    public Order cancelOrder(Long orderId) {
        Order order = getOrderById(orderId);

        if ("completed".equals(order.getStatus()) || "cancelled".equals(order.getStatus())) {
            throw new BusinessException("Заказ не может быть отменен. Текущий статус: " + order.getStatus());
        }

        order.setStatus("cancelled");
        restoreStockForOrder(order);

        return orderRepository.save(order);
    }

    // ========== ORDER ITEMS MANAGEMENT ==========

    public List<OrderItem> getOrderItemsByOrderId(Long orderId) {
        Order order = getOrderById(orderId);
        return order.getOrderItems();
    }

    public OrderItem addItemToOrder(Long orderId, OrderItem orderItem) {
        Order order = getOrderById(orderId);

        if (!"pending".equals(order.getStatus())) {
            throw new BusinessException("Нельзя добавлять товары в заказ со статусом: " + order.getStatus());
        }

        validateOrderItem(orderItem);

        Product product = productService.getProductById(orderItem.getProduct().getProductId());
        orderItem.setUnitPrice(product.getPrice());
        orderItem.setSubtotal(product.getPrice().multiply(BigDecimal.valueOf(orderItem.getQuantity())));

        order.addOrderItem(orderItem);
        order.setTotalAmount(order.getTotalAmount().add(orderItem.getSubtotal()));

        // Резервируем товары для нового элемента
        productService.decreaseStock(product.getProductId(), orderItem.getQuantity());

        orderRepository.save(order);
        return orderItem;
    }

    public void removeItemFromOrder(Long orderId, Long itemId) {
        Order order = getOrderById(orderId);

        if (!"pending".equals(order.getStatus())) {
            throw new BusinessException("Нельзя удалять товары из заказа со статусом: " + order.getStatus());
        }

        OrderItem itemToRemove = order.getOrderItems().stream()
                .filter(item -> item.getOrderItemId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Элемент заказа не найден с id: " + itemId));

        // Восстанавливаем товары на складе
        productService.increaseStock(itemToRemove.getProduct().getProductId(), itemToRemove.getQuantity());

        // Удаляем элемент и обновляем общую сумму
        order.setTotalAmount(order.getTotalAmount().subtract(itemToRemove.getSubtotal()));
        order.getOrderItems().remove(itemToRemove);

        orderRepository.save(order);
    }

    public OrderItem updateOrderItemQuantity(Long orderId, Long itemId, Integer newQuantity) {
        if (newQuantity <= 0) {
            throw new BusinessException("Количество должно быть положительным");
        }

        Order order = getOrderById(orderId);

        if (!"pending".equals(order.getStatus())) {
            throw new BusinessException("Нельзя изменять товары в заказе со статусом: " + order.getStatus());
        }

        OrderItem itemToUpdate = order.getOrderItems().stream()
                .filter(item -> item.getOrderItemId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Элемент заказа не найден с id: " + itemId));

        int quantityDifference = newQuantity - itemToUpdate.getQuantity();

        if (quantityDifference > 0) {
            // Нужно больше товаров
            productService.decreaseStock(itemToUpdate.getProduct().getProductId(), quantityDifference);
        } else if (quantityDifference < 0) {
            // Возвращаем товары на склад
            productService.increaseStock(itemToUpdate.getProduct().getProductId(), -quantityDifference);
        }

        itemToUpdate.setQuantity(newQuantity);
        itemToUpdate.setSubtotal(itemToUpdate.getUnitPrice().multiply(BigDecimal.valueOf(newQuantity)));

        // Пересчитываем общую сумму заказа
        BigDecimal newTotal = order.getOrderItems().stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotalAmount(newTotal);

        orderRepository.save(order);
        return itemToUpdate;
    }

    // ========== ORDER UPDATE METHODS ==========

    public Order updateOrder(Long id, Order orderDetails) {
        Order order = getOrderById(id);

        if (!"pending".equals(order.getStatus())) {
            throw new BusinessException("Только ожидающие заказы могут быть изменены");
        }

        order.setShippingAddress(orderDetails.getShippingAddress());
        order.setCustomerNotes(orderDetails.getCustomerNotes());

        return orderRepository.save(order);
    }

    public Order updateOrderInfo(Long id, Order orderDetails, User manager) {
        Order order = getOrderById(id);

        order.setShippingAddress(orderDetails.getShippingAddress());
        order.setCustomerNotes(orderDetails.getCustomerNotes());
        order.setManager(manager);

        return orderRepository.save(order);
    }

    // ========== CALCULATION AND ANALYTICS ==========

    public BigDecimal calculateOrderTotal(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return BigDecimal.ZERO;
        }

        return items.stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getOrdersCountByStatus(String status) {
        return orderRepository.countByStatus(status);
    }

    public Long getTotalOrdersCount() {
        return orderRepository.count();
    }

    public BigDecimal getTotalRevenue() {
        List<Order> completedOrders = getOrdersByStatus("completed");
        return completedOrders.stream()
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getRevenueForPeriod(LocalDateTime start, LocalDateTime end) {
        List<Order> orders = orderRepository.findByOrderDateBetweenAndStatus(start, end, "completed");
        return orders.stream()
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<Order> getOrdersByUserAndStatus(Long userId, String status) {
        return orderRepository.findByUserUserIdAndStatusOrderByOrderDateDesc(userId, status);
    }

    public Long getUserOrdersCount(Long userId) {
        return orderRepository.countByUserUserId(userId);
    }

    public BigDecimal getUserTotalSpent(Long userId) {
        List<Order> completedOrders = getOrdersByUserAndStatus(userId, "completed");
        return completedOrders.stream()
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ========== VALIDATION METHODS ==========

    private void validateOrder(Order order, List<OrderItem> orderItems) {
        if (order.getUser() == null) {
            throw new BusinessException("Заказ должен иметь пользователя");
        }

        if (order.getShippingAddress() == null || order.getShippingAddress().trim().isEmpty()) {
            throw new BusinessException("Адрес доставки обязателен");
        }

        if (orderItems == null || orderItems.isEmpty()) {
            throw new BusinessException("Заказ должен содержать хотя бы один товар");
        }
    }

    private void validateOrderItem(OrderItem item) {
        if (item.getProduct() == null || item.getProduct().getProductId() == null) {
            throw new BusinessException("Элемент заказа должен иметь действительный товар");
        }

        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            throw new BusinessException("Количество должно быть положительным");
        }

        Product product = productService.getProductById(item.getProduct().getProductId());
        if (!product.getIsActive()) {
            throw new BusinessException("Товар недоступен: " + product.getProductName());
        }

        if (product.getStockQuantity() < item.getQuantity()) {
            throw new BusinessException("Недостаточно товара: " + product.getProductName() +
                    ". Доступно: " + product.getStockQuantity());
        }
    }

    private boolean isValidStatus(String status) {
        return List.of("pending", "processing", "completed", "cancelled").contains(status);
    }

    // ========== STOCK MANAGEMENT METHODS ==========

    private void reserveStockForOrder(Order order) {
        for (OrderItem item : order.getOrderItems()) {
            productService.decreaseStock(
                    item.getProduct().getProductId(),
                    item.getQuantity()
            );
        }
    }

    private void restoreStockForOrder(Order order) {
        for (OrderItem item : order.getOrderItems()) {
            productService.increaseStock(
                    item.getProduct().getProductId(),
                    item.getQuantity()
            );
        }
    }

    private void handleStockOnStatusChange(Order order, String previousStatus, String newStatus) {
        if ("pending".equals(previousStatus) && "cancelled".equals(newStatus)) {
            restoreStockForOrder(order);
        } else if ("cancelled".equals(previousStatus) && "pending".equals(newStatus)) {
            reserveStockForOrder(order);
        }
    }

    // ========== ADDITIONAL BUSINESS METHODS ==========

    public boolean canUserModifyOrder(Long orderId, Long userId) {
        Order order = getOrderById(orderId);
        return order.getUser().getUserId().equals(userId) && "pending".equals(order.getStatus());
    }

    public boolean canManagerProcessOrder(Long orderId) {
        Order order = getOrderById(orderId);
        return "pending".equals(order.getStatus()) || "processing".equals(order.getStatus());
    }

    public List<Order> getOrdersRequiringAttention() {
        return orderRepository.findByStatusOrderByOrderDateDesc("pending");
    }

    public Long getPendingOrdersCount() {
        return orderRepository.countByStatus("pending");
    }

    public Order findLatestOrderByUser(Long userId) {
        List<Order> userOrders = getUserOrders(userId);
        return userOrders.stream()
                .findFirst()
                .orElse(null);
    }
}