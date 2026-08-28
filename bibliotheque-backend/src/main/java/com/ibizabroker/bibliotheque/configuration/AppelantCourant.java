package com.ibizabroker.bibliotheque.configuration;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Identite du porteur du jeton, et regle d'habilitation qui va avec.
 *
 * <p>Les modules Reservation et Emprunt lisaient l'acteur dans le corps de la
 * requete — {@code adherentId}, {@code userId} — sans jamais le confronter au
 * jeton. N'importe qui pouvait donc reserver, emprunter, annuler ou supprimer au
 * nom de n'importe quel adherent. Cette classe porte la regle qui ferme cette
 * porte, en un seul endroit plutot que recopiee dans chaque controleur.
 *
 * <p><b>La regle.</b> Un adherent n'agit que sur ses propres enregistrements ; un
 * administrateur agit sur ceux de tout le monde. Elle vaut pour les lectures
 * comme pour les ecritures : verrouiller la modification en laissant la
 * consultation ouverte reviendrait a publier qui a reserve quoi.
 */
@Component
public class AppelantCourant {

    /** Autorite portee par un administrateur, telle que composee par JwtService. */
    private static final String AUTORITE_ADMIN = "ROLE_Admin";

    private final UsersRepository usersRepository;

    public AppelantCourant(UsersRepository usersRepository) {
        this.usersRepository = usersRepository;
    }

    /**
     * Le compte correspondant au jeton presente.
     *
     * <p>Les routes concernees sont derriere {@code authenticated()}, donc ce cas
     * ne devrait pas se produire ; l'exception couvre une eventuelle
     * dereglementation de {@code WebSecurityConfiguration}, plutot que de laisser
     * passer silencieusement un appel anonyme.
     */
    public Users identite() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Aucun jeton exploitable sur cette requete.");
        }

        return usersRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Le jeton designe un compte qui n'existe plus."));
    }

    /** Vrai si le porteur du jeton a le role Admin. */
    public boolean estAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(AUTORITE_ADMIN::equals);
    }

    /**
     * Exige que l'appelant agisse pour lui-meme, ou qu'il soit administrateur.
     *
     * @param adherentId l'adherent vise par la requete ; {@code null} laisse
     *                   passer, la validation du champ obligatoire relevant du
     *                   service et devant repondre 400, pas 403.
     */
    public void exigerDAgirPour(Integer adherentId) {
        if (adherentId == null || estAdmin()) {
            return;
        }
        if (!adherentId.equals(identite().getUserId())) {
            throw new AccessDeniedException(
                    "Un adherent ne peut agir que sur ses propres reservations et emprunts.");
        }
    }

    /** Reserve une operation aux administrateurs. */
    public void exigerLeRoleAdmin() {
        if (!estAdmin()) {
            throw new AccessDeniedException("Cette operation est reservee aux administrateurs.");
        }
    }

    /**
     * Resout le filtre d'adherent d'une consultation de liste.
     *
     * @return l'identifiant demande pour un administrateur ; celui de l'appelant
     *         quand un adherent n'en precise aucun. Un adherent qui reclame
     *         explicitement la liste d'un autre se voit refuser l'acces.
     */
    public Integer restreindreAuxSiens(Integer adherentIdDemande) {
        if (estAdmin()) {
            return adherentIdDemande;
        }
        Integer soi = identite().getUserId();
        if (adherentIdDemande != null && !adherentIdDemande.equals(soi)) {
            throw new AccessDeniedException(
                    "Un adherent ne peut consulter que ses propres reservations et emprunts.");
        }
        return soi;
    }
}
