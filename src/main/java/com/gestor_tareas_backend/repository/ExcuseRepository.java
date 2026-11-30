package com.gestor_tareas_backend.repository;

import com.gestor_tareas_backend.model.Excuse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExcuseRepository extends JpaRepository<Excuse, UUID> {

    // Excusas de tareas creadas en [from, to), de la mas reciente a la mas antigua.
    @Query("SELECT e FROM Excuse e WHERE e.taskCreatedAt >= :from AND e.taskCreatedAt < :to "
            + "ORDER BY e.taskCreatedAt DESC")
    List<Excuse> findByTaskCreatedBetween(Instant from, Instant to);

    // Excusa de una tarea ya eliminada (reintento del cliente despues de un exito).
    Optional<Excuse> findFirstByTaskId(UUID taskId);
}
