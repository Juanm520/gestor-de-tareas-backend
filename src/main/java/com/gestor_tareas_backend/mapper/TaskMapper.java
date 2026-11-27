package com.gestor_tareas_backend.mapper;

import com.gestor_tareas_backend.dto.request.TaskRequest;
import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.model.Task;
import org.springframework.stereotype.Component;

import java.time.Instant;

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

    // createdAt lo decide el servicio (con su Clock), no el cliente.
    public Task toEntity(TaskRequest request, Instant createdAt) {
        return new Task(
                request.title().trim(),
                request.description().trim(),
                request.priority(),
                createdAt,
                request.deadline()
        );
    }
}
