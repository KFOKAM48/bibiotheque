package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Statut;

import java.util.List;

public interface ReservationService {

    ReservationResponseDTO create(ReservationRequestDTO requestDTO);

    List<ReservationResponseDTO> findAll(Statut statut, Integer adherentId);

    ReservationResponseDTO findById(Integer id);

    ReservationResponseDTO annuler(Integer id);

    void delete(Integer id);

    // liste des réservations expirées
    List<ReservationResponseDTO> findExpirees();
}
