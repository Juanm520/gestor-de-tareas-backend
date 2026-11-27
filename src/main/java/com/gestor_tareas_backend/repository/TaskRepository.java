package com.gestor_tareas_backend.repository;

import com.gestor_tareas_backend.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    // Tareas creadas en el rango de la mas reciente a la mas antigua.
    List<Task> findByCreatedYesterdayAndToday(Instant from, Instant to);
}
