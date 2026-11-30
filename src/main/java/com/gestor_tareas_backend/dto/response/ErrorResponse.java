package com.gestor_tareas_backend.dto.response;

import java.util.Map;

// Formato comun de errores. "errors" asocia cada campo con su mensaje.
public record ErrorResponse(
        int status,
        String message,
        Map<String, String> errors
) {
}
