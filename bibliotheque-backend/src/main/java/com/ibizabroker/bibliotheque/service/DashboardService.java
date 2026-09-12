package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.DashboardStats;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Calendar;
import java.util.List;

@Service
public class DashboardService {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    public DashboardStats getStats() {
        DashboardStats stats = new DashboardStats();
        stats.setActiveUsers(usersRepository.count());
        // Pour l'exemple on considère prestataires certifiés = nombre d'utilisateurs avec rôle "Provider" (non présent dans le projet actuel)
        stats.setCertifiedProviders(0L);
        // litiges ouverts : on réutilise les réservations en attente comme proxy
        stats.setOpenDisputes(reservationRepository.findByStatut(com.ibizabroker.bibliotheque.entity.ReservationStatut.EN_ATTENTE).size());
        // revenus : non implémenté dans le backend actuel, on met 0
        stats.setMonthlyRevenue(0.0);
        stats.setRevenuePreviousMonth(0L);
        stats.setRevenueEvolutionPercent(0.0);
        return stats;
    }
}
