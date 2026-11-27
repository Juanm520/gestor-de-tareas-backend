package com.gestor_tareas_backend.dto.response;

import com.gestor_tareas_backend.model.Priority;

import java.time.Instant;
import java.util.UUID;

// Mismos nombres de campo que el modelo Task del front (Task.fromJSON).
public record TaskResponse(
        UUID id,
        String title,
        String description,
        Priority priority,
        Instant createdAt,
        Instant deadline,
        boolean inProgress,
        boolean completed,
        Instant completedAt
) {
}
