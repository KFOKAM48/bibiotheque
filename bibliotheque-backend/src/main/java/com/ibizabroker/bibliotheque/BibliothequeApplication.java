package com.ibizabroker.bibliotheque;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// @EnableScheduling alimente ReservationExpirationScheduler, qui applique RG-04
// en passant les reservations echues en EXPIREE.
@SpringBootApplication
@EnableScheduling
public class BibliothequeApplication {

	public static void main(String[] args) {
		SpringApplication.run(BibliothequeApplication.class, args);
	}

}
