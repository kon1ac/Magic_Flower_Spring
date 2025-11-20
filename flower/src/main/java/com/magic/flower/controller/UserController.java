package com.magic.flower.controller;

import com.magic.flower.model.User;
import com.magic.flower.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class UserController {

    @Autowired
    private UserService userService;

    // Public endpoints - только для получения информации о пользователе
    @GetMapping("/users/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        try {
            User user = userService.findById(id);
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // Дополнительные публичные методы если нужны
    @GetMapping("/users/profile")
    public ResponseEntity<User> getCurrentUserProfile() {
        // Здесь будет логика получения текущего пользователя
        return ResponseEntity.ok().build();
    }
}