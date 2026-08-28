package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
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

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/admin")
@Tag(name = "Utilisateurs", description = "Gestion des comptes. Jeton obligatoire, role Admin sauf mention contraire.")
public class AdminController {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/users")
    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Creer un utilisateur",
            description = """
                    Enregistre un utilisateur ; le mot de passe est chiffre en BCrypt avant insertion.
                    Le corps attend username, name, password et role (liste de { roleId, roleName }).

                    L'identifiant de connexion est unique : le reutiliser repond 409.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Utilisateur cree, renvoye avec son mot de passe chiffre"),
            @ApiResponse(responseCode = "400", description = "Champ username absent ou vide"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "409", description = "Identifiant de connexion deja pris")
    })
    public Users addUserByAdmin(@RequestBody Users user) {
        exigerUnIdentifiant(user.getUsername());
        refuserSiIdentifiantPris(user.getUsername(), null);
        user.setRole(resoudreLesRoles(user.getRole()));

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
            @ApiResponse(responseCode = "400", description = "Champ username absent ou vide"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun utilisateur avec cet identifiant"),
            @ApiResponse(responseCode = "409", description = "Identifiant de connexion deja pris par un autre compte")
    })
    public ResponseEntity<Users> updateUser(@PathVariable Integer id, @RequestBody Users userDetails) {
        Users user = usersRepository.findById(id).orElseThrow(() -> new NotFoundException("User with id "+ id +" does not exist."));

        exigerUnIdentifiant(userDetails.getUsername());
        refuserSiIdentifiantPris(userDetails.getUsername(), id);

        user.setName(userDetails.getName());
        user.setRole(resoudreLesRoles(userDetails.getRole()));
        user.setUsername(userDetails.getUsername());

        Users updatedUser = usersRepository.save(user);
        return ResponseEntity.ok(updatedUser);
    }

    /**
     * Remplace les roles recus dans le corps de la requete par les lignes
     * correspondantes de la table {@code role}.
     *
     * <p>Sans cette resolution, un role decrit par son seul {@code roleName}
     * creait une nouvelle ligne a chaque appel : la base finissait avec plusieurs
     * « Admin » distincts, et deux comptes nommement administrateurs pouvaient
     * porter des identifiants de role differents.
     *
     * <p>Le {@code roleId} prime quand il est fourni, sinon le nom sert de cle.
     * Un role inconnu est refuse plutot que cree : ouvrir la creation de roles a
     * cette route reviendrait a laisser le client inventer ses propres
     * habilitations.
     */
    private Set<Role> resoudreLesRoles(Set<Role> rolesDemandes) {
        if (rolesDemandes == null) {
            return null;
        }

        Set<Role> resolus = new LinkedHashSet<>();
        for (Role demande : rolesDemandes) {
            resolus.add(resoudreLeRole(demande));
        }
        return resolus;
    }

    private Role resoudreLeRole(Role demande) {
        if (demande.getRoleId() != null) {
            return roleRepository.findById(demande.getRoleId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Le role d'identifiant " + demande.getRoleId() + " n'existe pas."));
        }
        if (demande.getRoleName() != null && !demande.getRoleName().isBlank()) {
            return roleRepository.findByRoleName(demande.getRoleName())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Le role \"" + demande.getRoleName() + "\" n'existe pas."));
        }
        throw new IllegalArgumentException("Chaque role doit porter un roleId ou un roleName.");
    }

    /**
     * Un compte sans identifiant de connexion n'est pas exploitable : il ne peut
     * pas s'authentifier, et plusieurs comptes a {@code null} echapperaient a la
     * contrainte d'unicite, PostgreSQL ne considerant pas deux NULL comme egaux.
     */
    private void exigerUnIdentifiant(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Le champ username est obligatoire.");
        }
    }

    /**
     * Refuse un identifiant de connexion deja porte par un autre compte.
     *
     * <p>La contrainte d'unicite en base (migration V3) est le garde-fou qui fait
     * foi ; ce controle existe pour repondre un 409 explicite plutot que de
     * laisser remonter une violation de contrainte en 500.
     *
     * <p>Sans cette regle, {@code findByUsername} — qui renvoie un
     * {@link java.util.Optional} — casse des qu'un identifiant apparait deux
     * fois. L'erreur ressort alors en 401 a la connexion, indiscernable d'un mot
     * de passe faux : le compte homonyme devient inconnectable sans que rien ne
     * le signale.
     *
     * @param idAExclure identifiant du compte en cours de modification, ou
     *                   {@code null} lors d'une creation. Renommer un compte en
     *                   son propre identifiant reste permis.
     */
    private void refuserSiIdentifiantPris(String username, Integer idAExclure) {
        usersRepository.findByUsername(username)
                .filter(existant -> !existant.getUserId().equals(idAExclure))
                .ifPresent(existant -> {
                    throw new BusinessRuleException(
                            "L'identifiant de connexion \"" + username + "\" est deja utilise.");
                });
    }
}
