package com.gestor_tareas_backend.exception;

// Regla de negocio de una tarea no cumplida (responde 400).
public class InvalidTaskException extends RuntimeException {

    private final String field;

    public InvalidTaskException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
