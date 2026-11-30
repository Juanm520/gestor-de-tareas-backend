package com.gestor_tareas_backend.mapper;

import com.gestor_tareas_backend.dto.response.ExcuseResponse;
import com.gestor_tareas_backend.model.Excuse;
import com.gestor_tareas_backend.model.Task;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class ExcuseMapper {

    public ExcuseResponse toResponse(Excuse excuse) {
        return new ExcuseResponse(
                excuse.getId(),
                excuse.getTaskId(),
                excuse.getTaskTitle(),
                excuse.getTaskPriority(),
                excuse.getTaskCreatedAt(),
                excuse.getText(),
                excuse.getCreatedAt()
        );
    }

    // Copia los datos de la tarea antes de que se elimine.
    public Excuse fromTask(Task task, UUID id, String text, Instant createdAt) {
        return new Excuse(
                id,
                task.getId(),
                task.getTitle(),
                task.getPriority(),
                task.getCreatedAt(),
                text,
                createdAt
        );
    }
}
