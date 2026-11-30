package com.gestor_tareas_backend.service.impl;

import com.gestor_tareas_backend.dto.request.TaskPatchRequest;
import com.gestor_tareas_backend.dto.request.TaskRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.exception.InvalidTaskException;
import com.gestor_tareas_backend.exception.TaskNotFoundException;
import com.gestor_tareas_backend.mapper.TaskMapper;
import com.gestor_tareas_backend.model.Task;
import com.gestor_tareas_backend.repository.TaskRepository;
import com.gestor_tareas_backend.service.contracts.TaskService;
import com.gestor_tareas_backend.util.ClientTime;
import com.gestor_tareas_backend.util.DayRange;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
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
        DayRange range = DayRange.yesterdayAndToday(clock, zone);

        return taskRepository
                .findCreatedBetween(range.from(), range.to())
                .stream()
                .map(taskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CreateResult<TaskResponse> create(TaskRequest request, ZoneId zone) {
        // Reintento del cliente: la tarea ya se guardo antes.
        if (request.id() != null) {
            Optional<Task> existing = taskRepository.findById(request.id());
            if (existing.isPresent()) {
                return new CreateResult<>(taskMapper.toResponse(existing.get()), false);
            }
        }

        Instant createdAt = resolveCreatedAt(request.createdAt(), zone);
        validateDeadlineSameDay(request.deadline(), createdAt, zone);

        UUID id = request.id() != null ? request.id() : UUID.randomUUID();
        Task saved = taskRepository.save(taskMapper.toEntity(request, id, createdAt));
        return new CreateResult<>(taskMapper.toResponse(saved), true);
    }

    // createdAt del cliente (tarea creada sin conexion): solo hoy o ayer y no en el futuro.
    private Instant resolveCreatedAt(Instant clientCreatedAt, ZoneId zone) {
        Instant now = clock.instant();
        if (clientCreatedAt == null) {
            return now;
        }
        Instant startOfYesterday = DayRange.yesterdayAndToday(clock, zone).from();
        if (!ClientTime.isWithin(clientCreatedAt, startOfYesterday, now)) {
            throw new InvalidTaskException("createdAt",
                    "La fecha de creación debe ser de hoy o de ayer y no puede estar en el futuro.");
        }
        return clientCreatedAt;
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
            task.changeStatus(request.status(), resolveChangedAt(request.changedAt(), task));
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

    // Momento real del cambio de estado: entre la creacion de la tarea y ahora.
    private Instant resolveChangedAt(Instant clientChangedAt, Task task) {
        Instant now = clock.instant();
        if (clientChangedAt == null) {
            return now;
        }
        if (!ClientTime.isWithin(clientChangedAt, task.getCreatedAt(), now)) {
            throw new InvalidTaskException("changedAt",
                    "La fecha del cambio debe estar entre la creación de la tarea y el momento actual.");
        }
        return clientChangedAt;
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
