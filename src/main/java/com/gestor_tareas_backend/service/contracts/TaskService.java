package com.gestor_tareas_backend.service.contracts;

import com.gestor_tareas_backend.dto.request.TaskPatchRequest;
import com.gestor_tareas_backend.dto.request.TaskRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.TaskResponse;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

public interface TaskService {

    List<TaskResponse> findAll();

    // Tareas creadas hoy y ayer, segun la zona horaria indicada.
    List<TaskResponse> findRecent(ZoneId zone);

    // Crea una tarea. El deadline debe caer en el dia de creacion (zona indicada).
    // Idempotente: si ya existe una tarea con el id enviado, la retorna con created = false.
    CreateResult<TaskResponse> create(TaskRequest request, ZoneId zone);

    // Actualiza solo los campos presentes. Un nuevo deadline debe caer en el dia de creacion.
    TaskResponse update(UUID id, TaskPatchRequest request, ZoneId zone);

    // Elimina la tarea. Lanza TaskNotFoundException si no existe.
    void delete(UUID id);
}
