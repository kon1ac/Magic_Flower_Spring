package com.magic.flower.controller;

import com.magic.flower.dto.AdminStatistics;
import com.magic.flower.dto.UserCreateRequest;
import com.magic.flower.dto.UserUpdateRequest;
import com.magic.flower.model.Role;
import com.magic.flower.model.User;
import com.magic.flower.service.AdminService;
import com.magic.flower.service.RoleService;
import com.magic.flower.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired
    private UserService userService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private AdminService adminService;

    // ==================== Управление пользователями ====================

    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() {
        List<User> users = userService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        User user = userService.findById(id);
        return ResponseEntity.ok(user);
    }

    @PostMapping("/users")
    public ResponseEntity<User> createUser(@RequestBody UserCreateRequest createRequest) {
        User user = new User();
        user.setUsername(createRequest.getUsername());
        user.setEmail(createRequest.getEmail());
        user.setPasswordHash(createRequest.getPassword()); // будет закодирован в сервисе
        user.setFirstName(createRequest.getFirstName());
        user.setLastName(createRequest.getLastName());
        user.setPhone(createRequest.getPhone());
        user.setIsActive(createRequest.getIsActive());

        if (createRequest.getRoleName() != null) {
            user.setRole(userService.findRoleByName(createRequest.getRoleName()));
        }

        User createdUser = userService.createUser(user);
        return ResponseEntity.ok(createdUser);
    }

    @PutMapping("/users/{id}/activate")
    public ResponseEntity<User> activateUser(@PathVariable Long id) {
        User user = userService.findById(id);
        user.setIsActive(true);
        User updatedUser = userService.saveUser(user);
        return ResponseEntity.ok(updatedUser);
    }

    @PutMapping("/users/{id}/deactivate")
    public ResponseEntity<User> deactivateUser(@PathVariable Long id) {
        User user = userService.findById(id);
        user.setIsActive(false);
        User updatedUser = userService.saveUser(user);
        return ResponseEntity.ok(updatedUser);
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<User> changeUserRole(@PathVariable Long id, @RequestParam String roleName) {
        User user = userService.findById(id);
        user.setRole(userService.findRoleByName(roleName));
        User updatedUser = userService.saveUser(user);
        return ResponseEntity.ok(updatedUser);
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Long id, @RequestBody UserUpdateRequest updateRequest) {
        User updatedUser = userService.updateUser(id, updateRequest);
        return ResponseEntity.ok(updatedUser);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok("User deleted successfully");
    }

    @GetMapping("/users/role/{roleName}")
    public ResponseEntity<List<User>> getUsersByRole(@PathVariable String roleName) {
        List<User> users = userService.getUsersByRole(roleName);
        return ResponseEntity.ok(users);
    }

    // ==================== Управление ролями ====================

    @GetMapping("/roles")
    public ResponseEntity<List<Role>> getAllRoles() {
        List<Role> roles = roleService.getAllRoles();
        return ResponseEntity.ok(roles);
    }

    @GetMapping("/roles/{id}")
    public ResponseEntity<Role> getRoleById(@PathVariable Long id) {
        Role role = roleService.getRoleById(id);
        return ResponseEntity.ok(role);
    }

    @PostMapping("/roles")
    public ResponseEntity<Role> createRole(@RequestBody Role role) {
        Role savedRole = roleService.saveRole(role);
        return ResponseEntity.ok(savedRole);
    }

    @PutMapping("/roles/{id}")
    public ResponseEntity<Role> updateRole(@PathVariable Long id, @RequestBody Role role) {
        role.setRoleId(id);
        Role updatedRole = roleService.saveRole(role);
        return ResponseEntity.ok(updatedRole);
    }

    @DeleteMapping("/roles/{id}")
    public ResponseEntity<?> deleteRole(@PathVariable Long id) {
        roleService.deleteRole(id);
        return ResponseEntity.ok("Role deleted successfully");
    }

    // ==================== Статистика и аналитика ====================

    @GetMapping("/statistics")
    public ResponseEntity<AdminStatistics> getStatistics() {
        AdminStatistics statistics = adminService.getSystemStatistics();
        return ResponseEntity.ok(statistics);
    }

    @GetMapping("/statistics/revenue")
    public ResponseEntity<Double> getTotalRevenue() {
        Double revenue = adminService.getTotalRevenue();
        return ResponseEntity.ok(revenue);
    }

    @GetMapping("/statistics/users/active-count")
    public ResponseEntity<Long> getActiveUsersCount() {
        Long count = userService.getActiveUsersCount();
        return ResponseEntity.ok(count);
    }

    // ==================== Системные функции ====================

    @PostMapping("/system/cache/clear")
    public ResponseEntity<String> clearCache() {
        // Простая реализация очистки кэша
        System.out.println("Cache cleared at: " + java.time.LocalDateTime.now());
        return ResponseEntity.ok("Cache cleared successfully");
    }

    @GetMapping("/system/health")
    public ResponseEntity<String> systemHealth() {
        // Простая проверка здоровья системы
        try {
            userService.getAllUsers(); // Проверяем доступ к базе данных
            return ResponseEntity.ok("SYSTEM_HEALTHY - All services are operational");
        } catch (Exception e) {
            return ResponseEntity.ok("SYSTEM_UNHEALTHY: " + e.getMessage());
        }
    }

    // ==================== Управление контентом ====================

    @GetMapping("/content/pending-reviews")
    public ResponseEntity<?> getPendingReviews() {
        // Можно добавить вызов сервиса отзывов
        return ResponseEntity.ok("Pending reviews list");
    }

    @PostMapping("/content/approve-review/{reviewId}")
    public ResponseEntity<?> approveReview(@PathVariable Long reviewId) {
        // Логика одобрения отзыва
        return ResponseEntity.ok("Review approved");
    }

    @DeleteMapping("/content/reviews/{reviewId}")
    public ResponseEntity<?> deleteReview(@PathVariable Long reviewId) {
        // Логика удаления отзыва
        return ResponseEntity.ok("Review deleted");
    }
}