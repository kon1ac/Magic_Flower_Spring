package com.magic.flower.config;

import com.magic.flower.model.Role;
import com.magic.flower.model.User;
import com.magic.flower.repository.RoleRepository;
import com.magic.flower.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        initializeRoles();
        initializeUsers();
    }

    private void initializeRoles() {
        if (roleRepository.count() == 0) {
            List<Role> roles = Arrays.asList(
                    createRole("admin", "Администратор системы - полный доступ"),
                    createRole("manager", "Менеджер - управление заказами и товарами"),
                    createRole("client", "Клиент - покупка товаров")
            );
            roleRepository.saveAll(roles);
            System.out.println("Роли инициализированы");
        }
    }

    private void initializeUsers() {
        if (userRepository.count() == 0) {
            Role adminRole = roleRepository.findByRoleName("admin")
                    .orElseThrow(() -> new RuntimeException("Admin role not found"));
            Role managerRole = roleRepository.findByRoleName("manager")
                    .orElseThrow(() -> new RuntimeException("Manager role not found"));
            Role clientRole = roleRepository.findByRoleName("client")
                    .orElseThrow(() -> new RuntimeException("Client role not found"));

            List<User> users = Arrays.asList(
                    createUser("admin", "admin1", "admin@magicflower.ru", "Анна", "Иванова", "+7-999-123-45-67", adminRole),
                    createUser("manager", "manager2", "manager@magicflower.ru", "Петр", "Сидоров", "+7-999-123-45-68", managerRole),
                    createUser("user", "user3", "client@mail.ru", "Мария", "Петрова", "+7-999-123-45-69", clientRole)
            );
            userRepository.saveAll(users);
            System.out.println("Пользователи по умолчанию созданы");
        }
    }

    private Role createRole(String name, String description) {
        Role role = new Role();
        role.setRoleName(name);
        role.setDescription(description);
        return role;
    }

    private User createUser(String username, String password, String email,
                            String firstName, String lastName, String phone, Role role) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setEmail(email);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setPhone(phone);
        user.setRole(role);
        user.setIsActive(true);
        return user;
    }
}