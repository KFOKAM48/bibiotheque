package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.configuration.AppelantCourant;
import com.ibizabroker.bibliotheque.dto.PasswordChangeRequest;
import com.ibizabroker.bibliotheque.dto.RoleResponse;
import com.ibizabroker.bibliotheque.dto.UserCreateRequest;
import com.ibizabroker.bibliotheque.dto.UserResponse;
import com.ibizabroker.bibliotheque.dto.UserUpdateRequest;
import com.ibizabroker.bibliotheque.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin")
@Tag(name = "Utilisateurs", description = "Gestion des comptes et des roles. Jeton obligatoire, "
        + "role Admin sauf mention contraire.")
public class AdminController {

    private final UserService userService;

    private final AppelantCourant appelant;

    public AdminController(UserService userService, AppelantCourant appelant) {
        this.userService = userService;
        this.appelant = appelant;
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Creer un utilisateur",
            description = """
                    Enregistre un utilisateur ; le mot de passe est chiffre en BCrypt avant insertion
                    et n'apparait dans aucune reponse.

                    Le corps attend username, name, password et role (liste de { roleId, roleName }),
                    tous obligatoires. Les roles cites doivent deja exister : voir GET /admin/roles.

                    L'identifiant de connexion est unique : le reutiliser repond 409.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Utilisateur cree"),
            @ApiResponse(responseCode = "400", description = "Champ obligatoire absent, vide, ou role inconnu"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "409", description = "Identifiant de connexion deja pris")
    })
    public ResponseEntity<UserResponse> addUserByAdmin(@Valid @RequestBody UserCreateRequest demande) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.creer(demande));
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Lister les utilisateurs",
            description = "Renvoie tous les comptes avec leurs roles, sans les mots de passe.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des utilisateurs"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin")
    })
    public List<UserResponse> getAllUsers() {
        return userService.listerLesComptes();
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Consulter un utilisateur",
            description = "Renvoie un compte par son identifiant. Un adherent consulte le sien par GET /me.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Utilisateur trouve"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun utilisateur avec cet identifiant")
    })
    public ResponseEntity<UserResponse> getUserById(@PathVariable Integer id) {
        return ResponseEntity.ok(userService.consulter(id));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Modifier un utilisateur",
            description = """
                    Met a jour le nom, l'identifiant de connexion et les roles.
                    Le mot de passe a sa propre route : PUT /admin/users/{id}/password.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Utilisateur mis a jour"),
            @ApiResponse(responseCode = "400", description = "Champ obligatoire absent, vide, ou role inconnu"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun utilisateur avec cet identifiant"),
            @ApiResponse(responseCode = "409", description = "Identifiant de connexion deja pris par un autre compte")
    })
    public ResponseEntity<UserResponse> updateUser(@PathVariable Integer id,
                                                   @Valid @RequestBody UserUpdateRequest demande) {
        return ResponseEntity.ok(userService.modifier(id, demande));
    }

    @PutMapping("/users/{id}/password")
    @Operation(summary = "Changer un mot de passe",
            description = """
                    Remplace le mot de passe d'un compte.

                    Un adherent ne peut changer que le sien, et doit alors fournir son mot de passe
                    actuel dans `motDePasseActuel`. Un administrateur agit sur n'importe quel compte
                    et n'a pas a le fournir.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Mot de passe remplace"),
            @ApiResponse(responseCode = "400", description = "Nouveau mot de passe absent ou trop court"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Mot de passe d'un autre compte"),
            @ApiResponse(responseCode = "404", description = "Aucun utilisateur avec cet identifiant"),
            @ApiResponse(responseCode = "409", description = "Mot de passe actuel incorrect")
    })
    public ResponseEntity<Void> changePassword(@PathVariable Integer id,
                                               @Valid @RequestBody PasswordChangeRequest demande) {
        appelant.exigerDAgirPour(id);
        userService.changerLeMotDePasse(id, demande, !appelant.estAdmin());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Supprimer un utilisateur",
            description = """
                    Supprime un compte, ainsi que son historique d'emprunts clos et de reservations
                    soldees.

                    Refuse en 409 tant que le compte detient un livre ou porte une reservation
                    active, et lorsqu'un administrateur tente de se supprimer lui-meme.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Utilisateur supprime"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun utilisateur avec cet identifiant"),
            @ApiResponse(responseCode = "409", description = "Emprunt en cours, reservation active, ou auto-suppression")
    })
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        userService.supprimer(id, appelant.identite().getUserId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/roles")
    @Operation(summary = "Lister les roles",
            description = """
                    Renvoie les habilitations existantes, avec leur identifiant.

                    C'est la source des listes deroulantes de role : sans elle, un client ne peut que
                    saisir un nom a la main, et la moindre faute de frappe est refusee en 400 a la
                    creation du compte.

                    Ouverte a tout utilisateur authentifie : la liste ne revele rien de plus que les
                    noms de roles, deja visibles dans la reponse de connexion.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des roles"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide")
    })
    public List<RoleResponse> getAllRoles() {
        return userService.listerLesRoles();
    }
}
