package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin")
@Tag(name = "Utilisateurs", description = "Gestion des comptes. Jeton obligatoire, role Admin sauf mention contraire.")
public class AdminController {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/users")
//    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Creer un utilisateur",
            description = """
                    Enregistre un utilisateur ; le mot de passe est chiffre en BCrypt avant insertion.
                    Le corps attend username, name, password et role (liste de { roleId, roleName }).

                    Attention : contrairement aux autres routes de ce groupe, le controle de role est
                    desactive ici (`@PreAuthorize` commente). N'importe quel compte authentifie peut
                    donc creer un utilisateur, y compris avec le role Admin.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Utilisateur cree, renvoye avec son mot de passe chiffre"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide")
    })
    public Users addUserByAdmin(@RequestBody Users user) {
//        Role role = new Role();
////        role.setRoleName(UserConstant.DEFAULT_ROLE);
//        role.setRoleName(role.getRoleName());
//        Set<Role> setRole = new HashSet<>();
//        setRole.add(role);
//        user.setRole(setRole);
        String password = user.getPassword();
        String encryptPassword = passwordEncoder.encode(password);
        user.setPassword(encryptPassword);
        usersRepository.save(user);
        return user;
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Lister les utilisateurs",
            description = "Renvoie tous les comptes avec leurs roles.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des utilisateurs"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin")
    })
    public List<Users> getAllUsers() {
        return usersRepository.findAll();
    }

    @PreAuthorize("hasRole('Admin')")
    @GetMapping("/users/{id}")
    @Operation(summary = "Consulter un utilisateur",
            description = "Renvoie un compte par son identifiant.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Utilisateur trouve"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun utilisateur avec cet identifiant")
    })
    public ResponseEntity<Users> getUserById(@PathVariable Integer id) {
        Users user = usersRepository.findById(id).orElseThrow(() -> new NotFoundException("User with id "+ id +" does not exist."));
        return ResponseEntity.ok(user);
    }

    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/users/{id}")
    @Operation(summary = "Modifier un utilisateur",
            description = """
                    Met a jour le nom, l'identifiant de connexion et les roles.
                    Le mot de passe n'est pas modifiable par cette route : il est conserve tel quel.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Utilisateur mis a jour"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun utilisateur avec cet identifiant")
    })
    public ResponseEntity<Users> updateUser(@PathVariable Integer id, @RequestBody Users userDetails) {
        Users user = usersRepository.findById(id).orElseThrow(() -> new NotFoundException("User with id "+ id +" does not exist."));

        user.setName(userDetails.getName());
        user.setRole(userDetails.getRole());
        user.setUsername(userDetails.getUsername());

        Users updatedUser = usersRepository.save(user);
        return ResponseEntity.ok(updatedUser);
    }
}
