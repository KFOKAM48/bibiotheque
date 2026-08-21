package com.ibizabroker.bibliotheque.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.persistence.*;

@Data
@Entity
@Table(name = "Books")
public class Books {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Schema(description = "Book ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    Integer bookId;

    @Schema(description = "Book name", example = "L'Etranger", requiredMode = Schema.RequiredMode.REQUIRED)
    String bookName;

    @Schema(description = "Book author", example = "Albert Camus", requiredMode = Schema.RequiredMode.REQUIRED)
    String bookAuthor;

    @Schema(description = "Book genre", example = "Roman", requiredMode = Schema.RequiredMode.REQUIRED)
    String bookGenre;

    @Schema(description = "Number of copies", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    Integer noOfCopies;

    public void borrowBook() {
        this.noOfCopies--;
    }

    public void returnBook() {
        this.noOfCopies++;
    }

}
