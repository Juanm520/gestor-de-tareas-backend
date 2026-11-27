package com.gestor_tareas_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tasks", indexes = @Index(name = "idx_tasks_created_at", columnList = "created_at"))
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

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
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.createdAt = createdAt;
        this.deadline = deadline;
    }

    public UUID getId() {
        return id;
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
