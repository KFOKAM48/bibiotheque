package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Point unique de resolution de l'identite de l'appelant.
 *
 * RS-04 : l'identite d'un adherent ne doit JAMAIS venir du corps de la requete
 * (un champ "adherentId" envoye par le client), mais uniquement du token JWT
 * valide par Spring Security et pose dans le SecurityContext. Cette classe est
 * le seul endroit ou l'on traduit "l'utilisateur authentifie" en entite Users.
 */
@Service
public class AuthenticatedUserService {

    private static final String ROLE_BIBLIOTHECAIRE = "ROLE_BIBLIOTHECAIRE";

    @Autowired
    private UsersRepository usersRepository;

    /**
     * Retourne l'entite Users correspondant au token presente sur la requete courante.
     */
    public Users getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        return usersRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException(
                        "Utilisateur authentifie '" + username + "' introuvable en base."));
    }

    /**
     * true si l'utilisateur authentifie courant porte le role BIBLIOTHECAIRE.
     */
    public boolean isBibliothecaire() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getAuthorities().stream()
                .anyMatch(a -> ROLE_BIBLIOTHECAIRE.equals(a.getAuthority()));
    }
}
