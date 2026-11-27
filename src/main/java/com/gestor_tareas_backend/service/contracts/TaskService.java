package com.gestor_tareas_backend.service.contracts;

import com.gestor_tareas_backend.dto.response.TaskResponse;

import java.util.List;

public interface TaskService {

    List<TaskResponse> findAll();
}
