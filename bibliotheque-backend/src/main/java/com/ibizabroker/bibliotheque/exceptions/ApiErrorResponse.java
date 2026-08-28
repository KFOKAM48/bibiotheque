package com.ibizabroker.bibliotheque.exceptions;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Réponse d'erreur retournée par l'API")
public class ApiErrorResponse {

    @Schema(example = "409")
    private final int status;

    @Schema(example = "Conflict")
    private final String error;

    @Schema(example = "RG-01 : On ne peut réserver qu'un livre indisponible.")
    private final String message;

    @Schema(example = "2026-08-28T10:00:00Z")
    private final Instant timestamp;

    public ApiErrorResponse(int status, String error, String message) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.timestamp = Instant.now();
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
