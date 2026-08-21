package com.ibizabroker.bibliotheque.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;
import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
   private Long id;
    @ManyToOne
    @JoinColumn(name = "bookId")
    private Books books;
    @ManyToOne
    @JoinColumn(name = "userId")
    private Users adherent;
    @Temporal(TemporalType.TIMESTAMP)
    private Date dateReservation;
    @Temporal(TemporalType.TIMESTAMP)
    private Date dateExpiration;
    @Enumerated(EnumType.STRING)
    private ReservationEnum statut;

}
