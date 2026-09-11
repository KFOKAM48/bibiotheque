package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.PasswordChangeRequest;
import com.ibizabroker.bibliotheque.dto.RoleReference;
import com.ibizabroker.bibliotheque.dto.RoleResponse;
import com.ibizabroker.bibliotheque.dto.UserCreateRequest;
import com.ibizabroker.bibliotheque.dto.UserResponse;
import com.ibizabroker.bibliotheque.dto.UserUpdateRequest;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Gestion des comptes et de leurs habilitations.
 *
 * <p>Toute la logique tenait auparavant dans {@code AdminController}, sans
 * transaction : une creation de compte ecrivait la ligne {@code users} puis les
 * lignes {@code user_role} en deux operations independantes, et un incident
 * entre les deux laissait un compte sans role. Chaque methode d'ecriture est
 * desormais transactionnelle.
 */
@Service
public class UserService {

    /** Statuts qui interdisent la suppression d'un compte. */
    private static final List<ReservationStatut> STATUTS_ACTIFS =
            List.of(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);

    private final UsersRepository usersRepository;
    private final RoleRepository roleRepository;
    private final BorrowRepository borrowRepository;
    private final ReservationRepository reservationRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UsersRepository usersRepository,
                       RoleRepository roleRepository,
                       BorrowRepository borrowRepository,
                       ReservationRepository reservationRepository,
                       PasswordEncoder passwordEncoder) {
        this.usersRepository = usersRepository;
        this.roleRepository = roleRepository;
        this.borrowRepository = borrowRepository;
        this.reservationRepository = reservationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listerLesComptes() {
        return usersRepository.findAll().stream().map(UserResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse consulter(Integer id) {
        return UserResponse.de(exigerLeCompte(id));
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listerLesRoles() {
        return roleRepository.findAll().stream().map(RoleResponse::de).toList();
    }

    @Transactional
    public UserResponse creer(UserCreateRequest demande) {
        refuserSiIdentifiantPris(demande.getUsername(), null);

        Users compte = new Users();
        compte.setUsername(demande.getUsername());
        compte.setName(demande.getName());
        compte.setPassword(passwordEncoder.encode(demande.getPassword()));
        compte.setRole(resoudreLesRoles(demande.getRole()));

        return UserResponse.de(usersRepository.save(compte));
    }

    @Transactional
    public UserResponse modifier(Integer id, UserUpdateRequest demande) {
        Users compte = exigerLeCompte(id);
        refuserSiIdentifiantPris(demande.getUsername(), id);

        compte.setUsername(demande.getUsername());
        compte.setName(demande.getName());
        compte.setRole(resoudreLesRoles(demande.getRole()));

        return UserResponse.de(usersRepository.save(compte));
    }

    /**
     * Change le mot de passe d'un compte.
     *
     * @param exigerLeMotDePasseActuel vrai quand l'appelant change le sien. Un
     *                                 administrateur agissant sur le compte d'un
     *                                 tiers ne connait pas son mot de passe et
     *                                 n'a donc pas a le fournir.
     */
    @Transactional
    public void changerLeMotDePasse(Integer id, PasswordChangeRequest demande, boolean exigerLeMotDePasseActuel) {
        Users compte = exigerLeCompte(id);

        if (exigerLeMotDePasseActuel) {
            String actuel = demande.getMotDePasseActuel();
            if (actuel == null || !passwordEncoder.matches(actuel, compte.getPassword())) {
                throw new BusinessRuleException("Le mot de passe actuel est incorrect.");
            }
        }

        compte.setPassword(passwordEncoder.encode(demande.getNouveauMotDePasse()));
        usersRepository.save(compte);
    }

    /**
     * Supprime un compte.
     *
     * <p>Le compte est refuse tant qu'il detient un livre ou qu'une de ses
     * reservations est encore active : le supprimer ferait disparaitre du systeme
     * un exemplaire reellement sorti, ou une place de file d'attente que personne
     * ne recupererait.
     *
     * <p>Une fois ces conditions levees, les lignes d'historique — emprunts clos,
     * reservations soldees — sont retirees avec le compte. Elles pointent vers
     * lui par cle etrangere : les laisser en place rendrait la suppression
     * impossible, et les detacher produirait un historique anonyme sans valeur.
     *
     * @param idAppelant compte du porteur du jeton. Se supprimer soi-meme est
     *                   refuse : l'administrateur perdrait la main sur
     *                   l'application, potentiellement le dernier.
     */
    @Transactional
    public void supprimer(Integer id, Integer idAppelant) {
        Users compte = exigerLeCompte(id);

        if (id.equals(idAppelant)) {
            throw new BusinessRuleException("Un compte ne peut pas se supprimer lui-meme.");
        }

        long empruntsEnCours = borrowRepository.findByUserId(id).stream()
                .filter(emprunt -> emprunt.getReturnDate() == null)
                .count();
        if (empruntsEnCours > 0) {
            throw new BusinessRuleException("Le compte \"" + compte.getUsername() + "\" detient encore "
                    + empruntsEnCours + " livre(s) : attendez leur retour avant de le supprimer.");
        }

        long reservationsActives = reservationRepository
                .countByAdherentUserIdAndStatutIn(id, STATUTS_ACTIFS);
        if (reservationsActives > 0) {
            throw new BusinessRuleException("Le compte \"" + compte.getUsername() + "\" porte encore "
                    + reservationsActives + " reservation(s) active(s) : annulez-les avant de le supprimer.");
        }

        List<Reservation> reservationsSoldees = reservationRepository.findByAdherentUserId(id);
        if (!reservationsSoldees.isEmpty()) {
            reservationRepository.deleteAll(reservationsSoldees);
        }

        List<Borrow> empruntsClos = borrowRepository.findByUserId(id);
        if (!empruntsClos.isEmpty()) {
            borrowRepository.deleteAll(empruntsClos);
        }

        usersRepository.delete(compte);
    }

    private Users exigerLeCompte(Integer id) {
        return usersRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User with id " + id + " does not exist."));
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
    private Set<Role> resoudreLesRoles(Set<RoleReference> rolesDemandes) {
        Set<Role> resolus = new LinkedHashSet<>();
        for (RoleReference demande : rolesDemandes) {
            resolus.add(resoudreLeRole(demande));
        }
        return resolus;
    }

    private Role resoudreLeRole(RoleReference demande) {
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
