package com.gestor_tareas_backend.controller;

import com.gestor_tareas_backend.dto.request.ExcuseRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.ExcuseResponse;
import com.gestor_tareas_backend.service.contracts.ExcuseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api")
public class ExcuseController {

    private final ExcuseService excuseService;

    public ExcuseController(ExcuseService excuseService) {
        this.excuseService = excuseService;
    }

    @GetMapping("/excuses")
    public ResponseEntity<List<ExcuseResponse>> getAll() {
        return ResponseEntity.ok(excuseService.findAll());
    }

    // Excusas de tareas creadas hoy y ayer. Ej: GET /api/excuses/recent?zone=America/Bogota
    @GetMapping("/excuses/recent")
    public ResponseEntity<List<ExcuseResponse>> getRecent(
            @RequestParam(defaultValue = "${app.default-zone}") ZoneId zone) {
        return ResponseEntity.ok(excuseService.findRecent(zone));
    }

    // Elimina la tarea dejando una excusa. Ej: POST /api/tasks/{taskId}/excuse  {"text":"..."}
    // 201 con la excusa, 200 si ya existia (reintento), 404 si la tarea no existe,
    // 400 si el texto no es valido.
    @PostMapping("/tasks/{taskId}/excuse")
    public ResponseEntity<ExcuseResponse> create(
            @PathVariable UUID taskId,
            @Valid @RequestBody ExcuseRequest request) {
        CreateResult<ExcuseResponse> result = excuseService.createAndDeleteTask(taskId, request);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(result.body());
    }
}
