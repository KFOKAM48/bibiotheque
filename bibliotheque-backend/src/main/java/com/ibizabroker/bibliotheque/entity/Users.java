package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import jakarta.persistence.*;
import java.util.Set;

@Data
@Entity
public class Users {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Integer userId;

    // L'identifiant de connexion est l'identite du compte : c'est par lui que
    // JwtService.loadUserByUsername retrouve l'utilisateur, via un findByUsername
    // qui renvoie un Optional et casse donc sur un doublon. La contrainte vit
    // aussi en base (migration V3) ; elle est reprise ici pour que le schema
    // genere par Hibernate en test la porte egalement.
    @Column(unique = true, nullable = false)
    private String username;

    private String name;
    private String password;
    // Aucune cascade : `role` pointe vers une table de reference, pas vers des
    // enfants dont ce compte serait proprietaire.
    //
    // CascadeType.ALL, ici, causait deux degats. PERSIST d'abord : rattacher un
    // Role deja en base — le cas nominal, puisque le corps de POST /admin/users
    // recopie un role existant — le presentait detache a persist(), qui levait
    // PersistentObjectException, soit un 500 sur la requete la plus naturelle.
    // REMOVE ensuite, jamais declenche mais latent : supprimer un utilisateur
    // aurait entraine la suppression de ses roles, donc de ceux de tous les
    // autres comptes.
    //
    // Sans cascade, seules les lignes de USER_ROLE sont ecrites, a partir des
    // identifiants des roles : un Role detache convient parfaitement.
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "USER_ROLE",
            joinColumns = {
                    @JoinColumn(name = "USER_ID")
            },
            inverseJoinColumns = {
                    @JoinColumn(name = "ROLE_ID")
            }
    )
    private Set<Role> role;

}
