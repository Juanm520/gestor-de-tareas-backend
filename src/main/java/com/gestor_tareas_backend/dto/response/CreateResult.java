package com.gestor_tareas_backend.dto.response;

// Resultado de una creacion idempotente.
// created = false cuando el recurso ya existia (reintento del cliente): responde 200 en vez de 201.
public record CreateResult<T>(T body, boolean created) {
}
