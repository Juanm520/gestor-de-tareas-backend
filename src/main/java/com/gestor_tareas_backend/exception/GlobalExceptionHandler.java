package com.gestor_tareas_backend.exception;

import com.gestor_tareas_backend.dto.response.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Falla de @Valid en el body (campos vacios, muy largos, nulos).
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return badRequest("Datos inválidos.", errors);
    }

    // Reglas de negocio (ej. deadline fuera del dia de creacion).
    @ExceptionHandler(InvalidTaskException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTask(InvalidTaskException ex) {
        return badRequest(ex.getMessage(), Map.of(ex.getField(), ex.getMessage()));
    }

    // Reglas de negocio de la excusa (ej. menos de 100 caracteres sin espacios).
    @ExceptionHandler(InvalidExcuseException.class)
    public ResponseEntity<ErrorResponse> handleInvalidExcuse(InvalidExcuseException ex) {
        return badRequest(ex.getMessage(), Map.of(ex.getField(), ex.getMessage()));
    }

    // JSON mal formado, prioridad desconocida o fecha con formato invalido.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return badRequest("El cuerpo de la petición no es válido. Revise el formato del JSON, "
                + "la prioridad (low, medium, high) y las fechas (ISO-8601).", Map.of());
    }

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(TaskNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage(), Map.of()));
    }

    // Id que no es un UUID valido o parametro "zone" desconocido.
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = "Valor inválido para '" + ex.getName() + "'.";
        return badRequest(message, Map.of(ex.getName(), message));
    }

    private ResponseEntity<ErrorResponse> badRequest(String message, Map<String, String> errors) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message, errors));
    }
}
