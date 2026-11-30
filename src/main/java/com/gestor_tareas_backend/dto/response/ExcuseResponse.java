package com.gestor_tareas_backend.dto.response;

import com.gestor_tareas_backend.model.Priority;

import java.time.Instant;
import java.util.UUID;

// Mismos nombres de campo que el modelo Excuse del front (Excuse.fromJSON).
public record ExcuseResponse(
        UUID id,
        UUID taskId,
        String taskTitle,
        Priority taskPriority,
        Instant taskCreatedAt,
        String text,
        Instant createdAt
) {
}
