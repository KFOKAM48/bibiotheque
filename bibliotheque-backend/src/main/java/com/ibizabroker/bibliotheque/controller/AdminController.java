package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/users")
    public Users addUserByAdmin(@RequestBody Users user) {
        // ⭐ RÉCUPÉRER LES RÔLES EXISTANTS DEPUIS LA BASE
        Set<Role> roles = new HashSet<>();
        if (user.getRole() != null) {
            for (Role role : user.getRole()) {
                Role existingRole = roleRepository.findById(role.getRoleId())
                        .orElseThrow(() -> new NotFoundException("Role not found with id: " + role.getRoleId()));
                roles.add(existingRole);
            }
        }
        user.setRole(roles);

        // Encoder le mot de passe
        String password = user.getPassword();
        String encryptPassword = passwordEncoder.encode(password);
        user.setPassword(encryptPassword);

        usersRepository.save(user);
        return user;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('Admin', 'ADMIN', 'BIBLIOTHECAIRE')")
    public List<Users> getAllUsers() {
        return usersRepository.findAll();
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('Admin', 'ADMIN', 'BIBLIOTHECAIRE')")
    public ResponseEntity<Users> getUserById(@PathVariable Integer id) {
        Users user = usersRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User with id " + id + " does not exist."));
        return ResponseEntity.ok(user);
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('Admin', 'ADMIN', 'BIBLIOTHECAIRE')")
    public ResponseEntity<Users> updateUser(@PathVariable Integer id, @RequestBody Users userDetails) {
        Users user = usersRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User with id " + id + " does not exist."));

        user.setName(userDetails.getName());
        user.setRole(userDetails.getRole());
        user.setUsername(userDetails.getUsername());

        Users updatedUser = usersRepository.save(user);
        return ResponseEntity.ok(updatedUser);
    }
}