package com.gestor_tareas_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

// Excusa registrada al eliminar una tarea.
// Copia los datos de la tarea porque la tarea ya no existe (taskId no es FK).
// Una excusa no se edita: no tiene setters.
// El id lo puede generar el cliente (ver Task).
@Entity
@Table(name = "excuses", indexes = {
        @Index(name = "idx_excuses_task_created_at", columnList = "task_created_at"),
        @Index(name = "idx_excuses_task_id", columnList = "task_id")
})
public class Excuse implements Persistable<UUID> {

    @Id
    private UUID id;

    @Transient
    private boolean isNew = true;

    @Column(name = "task_id", nullable = false)
    private UUID taskId;

    @Column(name = "task_title", nullable = false, length = 50)
    private String taskTitle;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_priority", nullable = false, length = 10)
    private Priority taskPriority;

    @Column(name = "task_created_at", nullable = false)
    private Instant taskCreatedAt;

    @Column(nullable = false, length = 1000)
    private String text;

    // Momento en que se elimino la tarea.
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Excuse() {
        // Requerido por JPA.
    }

    public Excuse(UUID taskId, String taskTitle, Priority taskPriority, Instant taskCreatedAt,
                  String text, Instant createdAt) {
        this(UUID.randomUUID(), taskId, taskTitle, taskPriority, taskCreatedAt, text, createdAt);
    }

    public Excuse(UUID id, UUID taskId, String taskTitle, Priority taskPriority, Instant taskCreatedAt,
                  String text, Instant createdAt) {
        this.id = id;
        this.taskId = taskId;
        this.taskTitle = taskTitle;
        this.taskPriority = taskPriority;
        this.taskCreatedAt = taskCreatedAt;
        this.text = text;
        this.createdAt = createdAt;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    // Una vez guardada o leida de la base, ya no es nueva.
    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    public UUID getTaskId() {
        return taskId;
    }

    public String getTaskTitle() {
        return taskTitle;
    }

    public Priority getTaskPriority() {
        return taskPriority;
    }

    public Instant getTaskCreatedAt() {
        return taskCreatedAt;
    }

    public String getText() {
        return text;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
