package com.gestor_tareas_backend.dto.request;

import com.gestor_tareas_backend.model.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// Datos que envia el cliente para crear/actualizar una tarea.
// El id, createdAt y los estados los define el servidor.
// Limites iguales a los del front (utils/formsValidations.js).
public record TaskRequest(
        @NotBlank(message = "El título es obligatorio.")
        @Size(max = 50, message = "El título no puede exceder los 50 caracteres.")
        String title,

        @NotBlank(message = "La descripción es obligatoria.")
        @Size(max = 500, message = "La descripción no puede exceder los 500 caracteres.")
        String description,

        @NotNull(message = "Seleccione una prioridad: low, medium o high.")
        Priority priority,

        @NotNull(message = "Debe ingresar una hora de finalización.")
        Instant deadline
) {
}
