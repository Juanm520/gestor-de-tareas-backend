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

// El id lo puede generar el cliente (crea tareas sin conexion y las sincroniza despues).
// Persistable le indica a Spring Data que una entidad nueva con id ya asignado
// se inserta con persist, no con merge.
@Entity
@Table(name = "tasks", indexes = @Index(name = "idx_tasks_created_at", columnList = "created_at"))
public class Task implements Persistable<UUID> {

    @Id
    private UUID id;

    @Transient
    private boolean isNew = true;

    @Column(nullable = false, length = 50)
    private String title;

    @Column(nullable = false, length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant deadline;

    @Column(name = "in_progress", nullable = false)
    private boolean inProgress = false;

    @Column(nullable = false)
    private boolean completed = false;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected Task() {
        // Requerido por JPA.
    }

    public Task(String title, String description, Priority priority, Instant createdAt, Instant deadline) {
        this(UUID.randomUUID(), title, description, priority, createdAt, deadline);
    }

    public Task(UUID id, String title, String description, Priority priority, Instant createdAt, Instant deadline) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.createdAt = createdAt;
        this.deadline = deadline;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDeadline() {
        return deadline;
    }

    public void setDeadline(Instant deadline) {
        this.deadline = deadline;
    }

    public boolean isInProgress() {
        return inProgress;
    }

    public boolean isCompleted() {
        return completed;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    // Transiciones de estado: mismas reglas que Task.js del front.
    // Mantienen consistentes inProgress, completed y completedAt.
    public void changeStatus(TaskStatus status, Instant now) {
        switch (status) {
            case open -> {
                this.inProgress = false;
                this.completed = false;
                this.completedAt = null;
            }
            case inProgress -> {
                this.inProgress = true;
                this.completed = false;
                this.completedAt = null;
            }
            case completed -> {
                // Si ya estaba completada, conserva la fecha original.
                if (!this.completed) {
                    this.completedAt = now;
                }
                this.inProgress = false;
                this.completed = true;
            }
        }
    }
}
