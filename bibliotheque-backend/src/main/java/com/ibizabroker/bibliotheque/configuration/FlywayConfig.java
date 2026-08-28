package com.ibizabroker.bibliotheque.configuration;

import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class FlywayConfig {

    /**
     * Flyway 9 est configuré manuellement car l'auto-configuration de
     * Spring Boot 2.4.5 appelle des méthodes supprimées dans Flyway 9
     * (nécessaire pour le support de PostgreSQL 15).
     * Les migrations vivent dans src/main/resources/db/migration.
     */
    @Bean(initMethod = "migrate")
    public Flyway flyway(DataSource dataSource) {
        return Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load();
    }
}
