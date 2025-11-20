package com.magic.flower.service;

import com.magic.flower.exception.BusinessException;
import com.magic.flower.exception.ResourceNotFoundException;
import com.magic.flower.model.Role;
import com.magic.flower.repository.RoleRepository;
import com.magic.flower.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoleService {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    public Role getRoleById(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found with id: " + id));
    }

    public Role saveRole(Role role) {
        // Проверка на уникальность имени роли при создании
        if (role.getRoleId() == null) {
            roleRepository.findByRoleName(role.getRoleName()).ifPresent(existingRole -> {
                throw new BusinessException("Role with name '" + role.getRoleName() + "' already exists");
            });
        }
        return roleRepository.save(role);
    }

    public void deleteRole(Long id) {
        Role role = getRoleById(id);
        // Проверка на использование роли
        List<com.magic.flower.model.User> usersWithRole = userRepository.findByRoleName(role.getRoleName());
        if (!usersWithRole.isEmpty()) {
            throw new BusinessException("Cannot delete role that is assigned to " + usersWithRole.size() + " users");
        }
        roleRepository.delete(role);
    }
}