package com.gestor_tareas_backend.service.contracts;

import com.gestor_tareas_backend.dto.request.ExcuseRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.ExcuseResponse;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

public interface ExcuseService {

    List<ExcuseResponse> findAll();

    // Excusas de tareas creadas hoy y ayer, segun la zona horaria indicada.
    List<ExcuseResponse> findRecent(ZoneId zone);

    // Guarda la excusa y elimina la tarea en una sola transaccion.
    // Idempotente: si la excusa ya existe (por id o por tarea), la retorna con created = false.
    // Lanza TaskNotFoundException si la tarea no existe y no tiene excusa.
    CreateResult<ExcuseResponse> createAndDeleteTask(UUID taskId, ExcuseRequest request);
}
