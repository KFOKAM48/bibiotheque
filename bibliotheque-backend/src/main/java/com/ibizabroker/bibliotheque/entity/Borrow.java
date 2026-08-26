package com.ibizabroker.bibliotheque.entity;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import lombok.Data;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.persistence.*;
import java.util.Date; // CORRECTION : Importation indispensable manquante

@Data
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "Borrow")
public class Borrow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer borrowId;
    private Integer bookId;
    private Integer userId;

    // CORRECTION : Suppression de @Temporal (obsolète avec Hibernate 7)
    @JsonSerialize(using = JsonDataSerializer.class)
    private Date issueDate;

    @JsonSerialize(using = JsonDataSerializer.class)
    private Date returnDate;

    @JsonSerialize(using = JsonDataSerializer.class)
    private Date dueDate;

}
