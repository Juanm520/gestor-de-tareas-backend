package com.gestor_tareas_backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

// Texto de la excusa. Los datos de la tarea los define el servidor.
// id y createdAt son opcionales: los envia el front cuando la excusa se hizo sin conexion.
// El minimo (100 sin espacios al inicio y al final) se valida en el servicio,
// porque @Size contaria los espacios. Limites iguales a excuseModal.js del front.
public record ExcuseRequest(
        UUID id,

        @NotBlank(message = "La excusa es obligatoria.")
        @Size(max = 1000, message = "La excusa no puede exceder los 1000 caracteres.")
        String text,

        Instant createdAt
) {

    // Sin id ni createdAt: los define el servidor.
    public ExcuseRequest(String text) {
        this(null, text, null);
    }
}
