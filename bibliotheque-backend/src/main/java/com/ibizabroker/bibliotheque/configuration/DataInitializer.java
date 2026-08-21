package com.ibizabroker.bibliotheque.configuration;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UsersRepository usersRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (usersRepository.findByUsername("admin").isEmpty()) {
            Role adminRole = new Role();
            adminRole.setRoleName("ADMIN");

            Set<Role> roles = new HashSet<>();
            roles.add(adminRole);

            Users admin = new Users();
            admin.setUsername("admin");
            admin.setName("Administrator");
            admin.setPassword("admin123");
            admin.setRole(roles);

            usersRepository.save(admin);
            System.out.println("========================================");
            System.out.println("  Utilisateur admin cree avec succes !");
            System.out.println("  Username : admin");
            System.out.println("  Password : admin123");
            System.out.println("========================================");
        } else {
            System.out.println("L'utilisateur admin existe deja.");
        }
    }
}
