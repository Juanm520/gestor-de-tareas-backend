package com.gestor_tareas_backend.model;

// Estado solicitado en un PATCH. Equivale a los metodos del front:
// open -> toUncompleted(), inProgress -> toProgress(), completed -> complete().
// "Vencida" no se envia: el front la calcula a partir del deadline.
public enum TaskStatus {
    open,
    inProgress,
    completed
}
