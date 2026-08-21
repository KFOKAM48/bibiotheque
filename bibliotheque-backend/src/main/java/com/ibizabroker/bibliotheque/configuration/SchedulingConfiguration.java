package com.ibizabroker.bibliotheque.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Active les taches planifiees, necessaires au passage automatique des
 * reservations depassees au statut EXPIREE.
 */
@Configuration
@EnableScheduling
public class SchedulingConfiguration {
}
