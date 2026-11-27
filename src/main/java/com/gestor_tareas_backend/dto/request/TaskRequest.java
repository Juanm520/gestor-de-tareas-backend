package com.gestor_tareas_backend.dto.request;

import com.gestor_tareas_backend.model.Priority;

import java.time.Instant;

// Datos que envia el cliente para crear/actualizar una tarea.
// El id, createdAt y los estados los define el servidor.
public record TaskRequest(
        String title,
        String description,
        Priority priority,
        Instant deadline
) {
}
