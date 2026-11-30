package com.gestor_tareas_backend.exception;

// Regla de negocio de una excusa no cumplida (responde 400).
public class InvalidExcuseException extends RuntimeException {

    private final String field;

    public InvalidExcuseException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
