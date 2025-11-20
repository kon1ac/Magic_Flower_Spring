package com.magic.flower.repository;

import com.magic.flower.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Для клиентов
    List<Order> findByUserUserIdOrderByOrderDateDesc(Long userId);
    List<Order> findByUserUserIdAndStatusOrderByOrderDateDesc(Long userId, String status);

    // Для менеджеров/админов
    List<Order> findAllByOrderByOrderDateDesc();
    List<Order> findByStatusOrderByOrderDateDesc(String status);
    List<Order> findByManagerUserIdOrderByOrderDateDesc(Long managerId);

    // Для аналитики
    Long countByStatus(String status);
    Long countByUserUserId(Long userId);

    // Поиск по дате
    List<Order> findByOrderDateAfterOrderByOrderDateDesc(LocalDateTime date);

    @Query("SELECT o FROM Order o WHERE o.orderDate BETWEEN :start AND :end AND o.status = :status ORDER BY o.orderDate DESC")
    List<Order> findByOrderDateBetweenAndStatus(@Param("start") LocalDateTime start,
                                                @Param("end") LocalDateTime end,
                                                @Param("status") String status);

    // Методы для AdminService - ДОБАВИТЬ ЭТИ МЕТОДЫ:
    @Query("SELECT o FROM Order o WHERE o.status = :status")
    List<Order> findByStatus(@Param("status") String status);

    @Query("SELECT o FROM Order o WHERE o.orderDate >= :date AND o.status = :status")
    List<Order> findByOrderDateAfterAndStatus(@Param("date") LocalDateTime date,
                                              @Param("status") String status);

    // Поиск заказов, требующих внимания
    @Query("SELECT o FROM Order o WHERE o.status = 'pending' ORDER BY o.orderDate DESC")
    List<Order> findPendingOrders();

    // Статистика по пользователю
    @Query("SELECT COUNT(o) FROM Order o WHERE o.user.userId = :userId AND o.status = :status")
    Long countByUserAndStatus(@Param("userId") Long userId, @Param("status") String status);
}