package com.gestor_tareas_backend.service.impl;

import com.gestor_tareas_backend.dto.request.TaskPatchRequest;
import com.gestor_tareas_backend.dto.request.TaskRequest;
import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.exception.InvalidTaskException;
import com.gestor_tareas_backend.exception.TaskNotFoundException;
import com.gestor_tareas_backend.mapper.TaskMapper;
import com.gestor_tareas_backend.model.Task;
import com.gestor_tareas_backend.repository.TaskRepository;
import com.gestor_tareas_backend.service.contracts.TaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;
    private final Clock clock;

    public TaskServiceImpl(TaskRepository taskRepository, TaskMapper taskMapper, Clock clock) {
        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskResponse> findAll() {
        return taskRepository.findAll()
                .stream()
                .map(taskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskResponse> findRecent(ZoneId zone) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        // atStartOfDay respeta cambios de horario (no siempre son 24 h exactas).
        Instant from = today.minusDays(1).atStartOfDay(zone).toInstant(); // ayer 00:00
        Instant to = today.plusDays(1).atStartOfDay(zone).toInstant();    // mañana 00:00 (excluido)

        return taskRepository
                .findByCreatedYesterdayAndToday(from, to)
                .stream()
                .map(taskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public TaskResponse create(TaskRequest request, ZoneId zone) {
        Instant createdAt = clock.instant();
        validateDeadlineSameDay(request.deadline(), createdAt, zone);

        Task saved = taskRepository.save(taskMapper.toEntity(request, createdAt));
        return taskMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public TaskResponse update(UUID id, TaskPatchRequest request, ZoneId zone) {
        if (request.isEmpty()) {
            throw new InvalidTaskException("body", "Debe enviar al menos un campo para actualizar.");
        }

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));

        if (request.deadline() != null) {
            validateDeadlineSameDay(request.deadline(), task.getCreatedAt(), zone);
            task.setDeadline(request.deadline());
        }
        if (request.title() != null) {
            task.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            task.setDescription(request.description().trim());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.status() != null) {
            task.changeStatus(request.status(), clock.instant());
        }

        // La entidad esta gestionada: JPA guarda los cambios al cerrar la transaccion.
        return taskMapper.toResponse(task);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        taskRepository.delete(task);
    }

    // El deadline debe ser del dia de creacion.
    private void validateDeadlineSameDay(Instant deadline, Instant createdAt, ZoneId zone) {
        LocalDate creationDay = LocalDate.ofInstant(createdAt, zone);
        Instant startOfDay = creationDay.atStartOfDay(zone).toInstant();
        Instant startOfNextDay = creationDay.plusDays(1).atStartOfDay(zone).toInstant();

        if (deadline.isBefore(startOfDay) || !deadline.isBefore(startOfNextDay)) {
            throw new InvalidTaskException("deadline",
                    "La hora de finalización debe ser del mismo día en que se creó la tarea.");
        }
    }
}
