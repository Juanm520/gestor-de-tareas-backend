package com.gestor_tareas_backend.exception;

import java.util.UUID;

// La tarea solicitada no existe (responde 404).
public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(UUID id) {
        super("No existe una tarea con id " + id + ".");
    }
}
