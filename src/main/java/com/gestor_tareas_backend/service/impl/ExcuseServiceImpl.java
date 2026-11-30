package com.gestor_tareas_backend.service.impl;

import com.gestor_tareas_backend.dto.request.ExcuseRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.ExcuseResponse;
import com.gestor_tareas_backend.exception.InvalidExcuseException;
import com.gestor_tareas_backend.exception.TaskNotFoundException;
import com.gestor_tareas_backend.mapper.ExcuseMapper;
import com.gestor_tareas_backend.model.Excuse;
import com.gestor_tareas_backend.model.Task;
import com.gestor_tareas_backend.repository.ExcuseRepository;
import com.gestor_tareas_backend.repository.TaskRepository;
import com.gestor_tareas_backend.service.contracts.ExcuseService;
import com.gestor_tareas_backend.util.ClientTime;
import com.gestor_tareas_backend.util.DayRange;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ExcuseServiceImpl implements ExcuseService {

    // Igual que MIN_CHARS en excuseModal.js del front.
    static final int MIN_CHARS = 100;

    private final ExcuseRepository excuseRepository;
    private final TaskRepository taskRepository;
    private final ExcuseMapper excuseMapper;
    private final Clock clock;

    public ExcuseServiceImpl(ExcuseRepository excuseRepository, TaskRepository taskRepository,
                             ExcuseMapper excuseMapper, Clock clock) {
        this.excuseRepository = excuseRepository;
        this.taskRepository = taskRepository;
        this.excuseMapper = excuseMapper;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExcuseResponse> findAll() {
        return excuseRepository.findAll()
                .stream()
                .map(excuseMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExcuseResponse> findRecent(ZoneId zone) {
        DayRange range = DayRange.yesterdayAndToday(clock, zone);
        return excuseRepository.findByTaskCreatedBetween(range.from(), range.to())
                .stream()
                .map(excuseMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CreateResult<ExcuseResponse> createAndDeleteTask(UUID taskId, ExcuseRequest request) {
        // Reintento del cliente: la excusa ya se guardo antes.
        if (request.id() != null) {
            Optional<Excuse> existing = excuseRepository.findById(request.id());
            if (existing.isPresent()) {
                return new CreateResult<>(excuseMapper.toResponse(existing.get()), false);
            }
        }

        String text = request.text().trim();
        if (text.length() < MIN_CHARS) {
            throw new InvalidExcuseException("text",
                    "La excusa debe tener al menos " + MIN_CHARS + " caracteres.");
        }

        Optional<Task> found = taskRepository.findById(taskId);
        if (found.isEmpty()) {
            // La tarea ya se elimino con una excusa (el cliente no recibio la respuesta).
            return excuseRepository.findFirstByTaskId(taskId)
                    .map(excuse -> new CreateResult<>(excuseMapper.toResponse(excuse), false))
                    .orElseThrow(() -> new TaskNotFoundException(taskId));
        }
        Task task = found.get();

        Instant createdAt = resolveCreatedAt(request.createdAt(), task);
        UUID id = request.id() != null ? request.id() : UUID.randomUUID();

        // Primero guarda la excusa. Si algo falla, la transaccion revierte y la tarea no se pierde.
        Excuse saved = excuseRepository.save(excuseMapper.fromTask(task, id, text, createdAt));
        taskRepository.delete(task);

        return new CreateResult<>(excuseMapper.toResponse(saved), true);
    }

    // createdAt del cliente (excusa hecha sin conexion): entre la creacion de la tarea y ahora.
    private Instant resolveCreatedAt(Instant clientCreatedAt, Task task) {
        Instant now = clock.instant();
        if (clientCreatedAt == null) {
            return now;
        }
        if (!ClientTime.isWithin(clientCreatedAt, task.getCreatedAt(), now)) {
            throw new InvalidExcuseException("createdAt",
                    "La fecha de la excusa debe estar entre la creación de la tarea y el momento actual.");
        }
        return clientCreatedAt;
    }
}
