package com.gestor_tareas_backend.controller;

import com.gestor_tareas_backend.dto.request.TaskPatchRequest;
import com.gestor_tareas_backend.dto.request.TaskRequest;
import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.service.contracts.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> getAll() {
        return ResponseEntity.ok(taskService.findAll());
    }

    // Tareas de hoy y ayer. Ej: GET /api/tasks/recent?zone=America/Bogota
    @GetMapping("/recent")
    public ResponseEntity<List<TaskResponse>> getRecent(
            @RequestParam(defaultValue = "${app.default-zone}") ZoneId zone) {
        return ResponseEntity.ok(taskService.findRecent(zone));
    }

    // Crea una tarea. Ej: POST /api/tasks?zone=America/Bogota
    @PostMapping
    public ResponseEntity<TaskResponse> create(
            @Valid @RequestBody TaskRequest request,
            @RequestParam(defaultValue = "${app.default-zone}") ZoneId zone) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.create(request, zone));
    }

    // Actualizacion parcial. Ej: PATCH /api/tasks/{id}  {"status":"completed"}
    @PatchMapping("/{id}")
    public ResponseEntity<TaskResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody TaskPatchRequest request,
            @RequestParam(defaultValue = "${app.default-zone}") ZoneId zone) {
        return ResponseEntity.ok(taskService.update(id, request, zone));
    }

    // Elimina una tarea. 204 si se borro, 404 si no existe.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        taskService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
