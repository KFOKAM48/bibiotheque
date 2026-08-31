package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** Corps de {@code PUT /borrow} : seul l'identifiant de l'emprunt est lu. */
@Data
@Schema(description = "Emprunt a clore.")
public class ReturnRequest {

    @Schema(description = "Identifiant de l'emprunt a rendre.", example = "1")
    private Integer borrowId;
}
