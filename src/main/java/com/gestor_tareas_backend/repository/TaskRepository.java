package com.gestor_tareas_backend.repository;

import com.gestor_tareas_backend.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    // Tareas creadas en [from, to), de la mas reciente a la mas antigua.
    @Query("SELECT t FROM Task t WHERE t.createdAt >= :from AND t.createdAt < :to ORDER BY t.createdAt DESC")
    List<Task> findCreatedBetween(Instant from, Instant to);
}
