package com.ibizabroker.bibliotheque.configuration;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * Cree, au premier demarrage seulement, les deux roles, un compte administrateur
 * et quelques livres. Sans lui la base est vide et l'interface inutilisable,
 * puisque POST /admin/users exige deja d'etre authentifie.
 *
 * Actif uniquement si app.seed.enabled=true (APP_SEED_ENABLED cote Docker).
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UsersRepository usersRepository;
    private final RoleRepository roleRepository;
    private final BooksRepository booksRepository;
    private final PasswordEncoder passwordEncoder;

    private final String adminUsername;
    private final String adminPassword;

    public DataSeeder(UsersRepository usersRepository,
                      RoleRepository roleRepository,
                      BooksRepository booksRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.seed.admin-username}") String adminUsername,
                      @Value("${app.seed.admin-password}") String adminPassword) {
        this.usersRepository = usersRepository;
        this.roleRepository = roleRepository;
        this.booksRepository = booksRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    // Une seule transaction pour tout le seeding : `Users.role` est en
    // CascadeType.ALL, donc les Role rattaches a un nouvel utilisateur doivent
    // encore etre geres par le contexte de persistance. Hors transaction ils
    // sont detaches et Hibernate leve PersistentObjectException.
    @Override
    @Transactional
    public void run(String... args) {
        Role adminRole = findOrCreateRole("Admin");
        Role userRole = findOrCreateRole("User");

        if (usersRepository.findByUsername(adminUsername).isEmpty()) {
            Users admin = new Users();
            admin.setUsername(adminUsername);
            admin.setName("Administrateur");
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(Set.of(adminRole));
            usersRepository.save(admin);
            log.info("Compte administrateur '{}' cree par le seeder.", adminUsername);
        }

        if (usersRepository.findByUsername("lecteur").isEmpty()) {
            Users reader = new Users();
            reader.setUsername("lecteur");
            reader.setName("Lecteur de demonstration");
            reader.setPassword(passwordEncoder.encode("lecteur123"));
            reader.setRole(Set.of(userRole));
            usersRepository.save(reader);
            log.info("Compte lecteur de demonstration cree par le seeder.");
        }

        if (booksRepository.count() == 0) {
            booksRepository.saveAll(List.of(
                    book("Le Petit Prince", "Antoine de Saint-Exupery", "Conte", 5),
                    book("L'Etranger", "Albert Camus", "Roman", 3),
                    book("Une saison au Congo", "Aime Cesaire", "Theatre", 2),
                    book("Structure and Interpretation of Computer Programs", "Abelson & Sussman", "Informatique", 4)
            ));
            log.info("Quatre livres de demonstration inseres par le seeder.");
        }
    }

    private Role findOrCreateRole(String roleName) {
        return roleRepository.findByRoleName(roleName).orElseGet(() -> {
            Role role = new Role();
            role.setRoleName(roleName);
            return roleRepository.save(role);
        });
    }

    private Books book(String name, String author, String genre, int copies) {
        Books book = new Books();
        book.setBookName(name);
        book.setBookAuthor(author);
        book.setBookGenre(genre);
        book.setNoOfCopies(copies);
        return book;
    }
}
