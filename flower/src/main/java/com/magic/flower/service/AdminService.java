package com.magic.flower.service;

import com.magic.flower.dto.AdminStatistics;
import com.magic.flower.model.Order;
import com.magic.flower.repository.OrderRepository;
import com.magic.flower.repository.ProductRepository;
import com.magic.flower.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    public AdminStatistics getSystemStatistics() {
        AdminStatistics stats = new AdminStatistics();

        // Статистика пользователей
        stats.setTotalUsers(userRepository.count());
        stats.setActiveUsers(userRepository.countByIsActiveTrue());

        // Статистика товаров
        stats.setTotalProducts(productRepository.count());
        stats.setActiveProducts(productRepository.countByIsActiveTrue());

        // Статистика заказов
        stats.setTotalOrders(orderRepository.count());
        stats.setPendingOrders(orderRepository.countByStatus("pending"));
        stats.setCompletedOrders(orderRepository.countByStatus("completed"));

        // Расчет выручки за последние 30 дней
        LocalDateTime lastMonth = LocalDateTime.now().minusDays(30);
        LocalDateTime now = LocalDateTime.now();
        List<Order> recentOrders = orderRepository.findByOrderDateBetweenAndStatus(lastMonth, now, "completed");
        double recentRevenue = recentOrders.stream()
                .mapToDouble(order -> order.getTotalAmount().doubleValue())
                .sum();
        stats.setRecentRevenue(recentRevenue);

        return stats;
    }

    public Double getTotalRevenue() {
        List<Order> completedOrders = orderRepository.findByStatus("completed");
        return completedOrders.stream()
                .mapToDouble(order -> order.getTotalAmount().doubleValue())
                .sum();
    }
}