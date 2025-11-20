package com.magic.flower.service;

import com.magic.flower.dto.UserUpdateRequest;
import com.magic.flower.exception.BusinessException;
import com.magic.flower.exception.ResourceNotFoundException;
import com.magic.flower.model.Role;
import com.magic.flower.model.User;
import com.magic.flower.repository.RoleRepository;
import com.magic.flower.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> getActiveUsers() {
        return userRepository.findByIsActiveTrue();
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
    }

    public User findById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден с id: " + userId));
    }

    public User createUser(User user) {
        validateUserCreation(user);

        // Кодируем пароль
        user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));

        // Устанавливаем роль по умолчанию если не указана
        if (user.getRole() == null) {
            user.setRole(findRoleByName("client"));
        }

        return userRepository.save(user);
    }

    public User updateUser(Long id, UserUpdateRequest updateRequest) {
        User user = findById(id);

        if (updateRequest.getEmail() != null && !updateRequest.getEmail().equals(user.getEmail())) {
            if (emailExists(updateRequest.getEmail())) {
                throw new BusinessException("Email already exists: " + updateRequest.getEmail());
            }
            user.setEmail(updateRequest.getEmail());
        }

        if (updateRequest.getFirstName() != null) {
            user.setFirstName(updateRequest.getFirstName());
        }
        if (updateRequest.getLastName() != null) {
            user.setLastName(updateRequest.getLastName());
        }
        if (updateRequest.getPhone() != null) {
            user.setPhone(updateRequest.getPhone());
        }
        if (updateRequest.getRoleName() != null) {
            Role role = findRoleByName(updateRequest.getRoleName());
            user.setRole(role);
        }
        if (updateRequest.getIsActive() != null) {
            user.setIsActive(updateRequest.getIsActive());
        }
        // Обновление пароля если указан
        if (updateRequest.getPassword() != null && !updateRequest.getPassword().trim().isEmpty()) {
            user.setPasswordHash(passwordEncoder.encode(updateRequest.getPassword()));
        }

        return userRepository.save(user);
    }

    public User saveUser(User user) {
        return userRepository.save(user);
    }

    public User activateUser(Long id) {
        User user = findById(id);
        user.setIsActive(true);
        return userRepository.save(user);
    }

    public User deactivateUser(Long id) {
        User user = findById(id);
        user.setIsActive(false);
        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        User user = findById(id);
        userRepository.delete(user);
    }

    public void softDeleteUser(Long id) {
        User user = findById(id);
        user.setIsActive(false);
        userRepository.save(user);
    }

    public boolean usernameExists(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    public Role findRoleByName(String roleName) {
        return roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
    }

    public List<User> getUsersByRole(String roleName) {
        return userRepository.findByRoleName(roleName);
    }

    public Long getActiveUsersCount() {
        return userRepository.countByIsActiveTrue();
    }

    public Long getTotalUsersCount() {
        return userRepository.count();
    }

    private void validateUserCreation(User user) {
        if (usernameExists(user.getUsername())) {
            throw new BusinessException("Username already exists: " + user.getUsername());
        }

        if (emailExists(user.getEmail())) {
            throw new BusinessException("Email already exists: " + user.getEmail());
        }

        if (user.getPasswordHash() == null || user.getPasswordHash().trim().isEmpty()) {
            throw new BusinessException("Password is required");
        }
    }
}