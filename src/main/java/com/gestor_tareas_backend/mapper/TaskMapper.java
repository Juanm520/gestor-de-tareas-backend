package com.gestor_tareas_backend.mapper;

import com.gestor_tareas_backend.dto.request.TaskRequest;
import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.model.Task;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class TaskMapper {

    public TaskResponse toResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getPriority(),
                task.getCreatedAt(),
                task.getDeadline(),
                task.isInProgress(),
                task.isCompleted(),
                task.getCompletedAt()
        );
    }

    // id y createdAt los resuelve el servicio (del cliente o generados).
    public Task toEntity(TaskRequest request, UUID id, Instant createdAt) {
        return new Task(
                id,
                request.title().trim(),
                request.description().trim(),
                request.priority(),
                createdAt,
                request.deadline()
        );
    }
}
