package com.gestor_tareas_backend.dto.request;

import com.gestor_tareas_backend.model.Priority;
import com.gestor_tareas_backend.model.TaskStatus;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// Actualizacion parcial: solo se modifican los campos que llegan (no null).
// @Pattern y @Size aceptan null, asi que un campo ausente no se valida.
// changedAt (opcional): momento real del cambio de estado cuando se hizo sin conexion.
// Se usa como completedAt. No cuenta como campo a actualizar.
public record TaskPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "El título no puede estar vacío.")
        @Size(max = 50, message = "El título no puede exceder los 50 caracteres.")
        String title,

        @Pattern(regexp = "(?s).*\\S.*", message = "La descripción no puede estar vacía.")
        @Size(max = 500, message = "La descripción no puede exceder los 500 caracteres.")
        String description,

        Priority priority,

        Instant deadline,

        TaskStatus status,

        Instant changedAt
) {

    public TaskPatchRequest(String title, String description, Priority priority,
                            Instant deadline, TaskStatus status) {
        this(title, description, priority, deadline, status, null);
    }

    public boolean isEmpty() {
        return title == null && description == null && priority == null
                && deadline == null && status == null;
    }
}
