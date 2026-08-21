package com.ibizabroker.bibliotheque;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;

// FlywayAutoConfiguration exclue : l'auto-config de Spring Boot 2.4.5 appelle des
// méthodes supprimées dans Flyway 9 (nécessaire pour PostgreSQL 15).
// Flyway est configuré manuellement dans FlywayConfig.
@SpringBootApplication(exclude = FlywayAutoConfiguration.class)
public class BibliothequeApplication {

	public static void main(String[] args) {
		SpringApplication.run(BibliothequeApplication.class, args);
	}

}
