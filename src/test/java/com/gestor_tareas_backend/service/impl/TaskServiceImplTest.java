package com.gestor_tareas_backend.service.impl;

import com.gestor_tareas_backend.dto.request.TaskPatchRequest;
import com.gestor_tareas_backend.dto.request.TaskRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.exception.InvalidTaskException;
import com.gestor_tareas_backend.exception.TaskNotFoundException;
import com.gestor_tareas_backend.mapper.TaskMapper;
import com.gestor_tareas_backend.model.Priority;
import com.gestor_tareas_backend.model.Task;
import com.gestor_tareas_backend.model.TaskStatus;
import com.gestor_tareas_backend.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskServiceImplTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota"); // UTC-5

    private TaskRepository taskRepository;

    @BeforeEach
    void setUp() {
        taskRepository = mock(TaskRepository.class);
    }

    private TaskServiceImpl serviceAt(String nowUtc) {
        Clock clock = Clock.fixed(Instant.parse(nowUtc), ZoneOffset.UTC);
        return new TaskServiceImpl(taskRepository, new TaskMapper(), clock);
    }

    @Test
    void findRecentQueriesFromStartOfYesterdayToStartOfTomorrow() {
        // 27-nov 15:00 UTC = 27-nov 10:00 en Bogota -> hoy es 27, ayer 26.
        TaskServiceImpl service = serviceAt("2026-11-27T15:00:00Z");

        service.findRecent(BOGOTA);

        verify(taskRepository).findCreatedBetween(
                Instant.parse("2026-11-26T05:00:00Z"),  // 26-nov 00:00 Bogota
                Instant.parse("2026-11-28T05:00:00Z")); // 28-nov 00:00 Bogota
    }

    @Test
    void findRecentUsesTheRequestedZoneNotUtc() {
        // 27-nov 03:00 UTC sigue siendo 26-nov (22:00) en Bogota -> hoy es 26, ayer 25.
        TaskServiceImpl service = serviceAt("2026-11-27T03:00:00Z");

        service.findRecent(BOGOTA);

        verify(taskRepository).findCreatedBetween(
                Instant.parse("2026-11-25T05:00:00Z"),
                Instant.parse("2026-11-27T05:00:00Z"));
    }

    @Test
    void createSavesTrimmedTaskWithServerCreatedAt() {
        // 27-nov 15:00 UTC = 10:00 en Bogota. Deadline 18:00 Bogota = 23:00 UTC.
        TaskServiceImpl service = serviceAt("2026-11-27T15:00:00Z");
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
        TaskRequest request = new TaskRequest("  Comprar pan ", " Integral ", Priority.low,
                Instant.parse("2026-11-27T23:00:00Z"));

        TaskResponse result = service.create(request, BOGOTA).body();

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(saved.capture());
        assertThat(saved.getValue().getTitle()).isEqualTo("Comprar pan");
        assertThat(saved.getValue().getDescription()).isEqualTo("Integral");
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(Instant.parse("2026-11-27T15:00:00Z"));
        assertThat(result.inProgress()).isFalse();
        assertThat(result.completed()).isFalse();
        assertThat(result.completedAt()).isNull();
    }

    @Test
    void createAcceptsDeadlineAtEndOfLocalDayEvenIfNextDayInUtc() {
        // 23:30 en Bogota del 27 = 04:30 UTC del 28: sigue siendo el mismo dia local.
        TaskServiceImpl service = serviceAt("2026-11-27T15:00:00Z");
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
        TaskRequest request = new TaskRequest("A", "B", Priority.high,
                Instant.parse("2026-11-28T04:30:00Z"));

        assertThat(service.create(request, BOGOTA).body().deadline())
                .isEqualTo(Instant.parse("2026-11-28T04:30:00Z"));
    }

    @Test
    void createRejectsDeadlineOnAnotherDay() {
        TaskServiceImpl service = serviceAt("2026-11-27T15:00:00Z");
        // 28-nov 00:00 Bogota: ya es el dia siguiente.
        TaskRequest tomorrow = new TaskRequest("A", "B", Priority.high,
                Instant.parse("2026-11-28T05:00:00Z"));
        // 26-nov 23:59 Bogota: dia anterior.
        TaskRequest yesterday = new TaskRequest("A", "B", Priority.high,
                Instant.parse("2026-11-27T04:59:00Z"));

        assertThatThrownBy(() -> service.create(tomorrow, BOGOTA))
                .isInstanceOf(InvalidTaskException.class);
        assertThatThrownBy(() -> service.create(yesterday, BOGOTA))
                .isInstanceOf(InvalidTaskException.class);
        verify(taskRepository, never()).save(any());
    }

    // ---- update (PATCH) ----

    private static final UUID TASK_ID = UUID.randomUUID();

    // Tarea creada el 27-nov 10:00 Bogota, deadline 18:00 Bogota.
    private Task existingTask() {
        Task task = new Task("Original", "Desc original", Priority.low,
                Instant.parse("2026-11-27T15:00:00Z"), Instant.parse("2026-11-27T23:00:00Z"));
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        return task;
    }

    private TaskPatchRequest patch(String title, String description, Priority priority,
                                   Instant deadline, TaskStatus status) {
        return new TaskPatchRequest(title, description, priority, deadline, status);
    }

    @Test
    void updateChangesOnlyProvidedFields() {
        Task task = existingTask();
        TaskServiceImpl service = serviceAt("2026-11-27T16:00:00Z");

        TaskResponse result = service.update(TASK_ID, patch("  Nuevo  ", null, Priority.high, null, null), BOGOTA);

        assertThat(result.title()).isEqualTo("Nuevo");
        assertThat(result.priority()).isEqualTo(Priority.high);
        assertThat(result.description()).isEqualTo("Desc original");
        assertThat(result.deadline()).isEqualTo(Instant.parse("2026-11-27T23:00:00Z"));
        assertThat(task.getTitle()).isEqualTo("Nuevo");
    }

    @Test
    void updateStatusFollowsFrontTransitions() {
        Task task = existingTask();

        serviceAt("2026-11-27T16:00:00Z").update(TASK_ID, patch(null, null, null, null, TaskStatus.inProgress), BOGOTA);
        assertThat(task.isInProgress()).isTrue();
        assertThat(task.isCompleted()).isFalse();

        serviceAt("2026-11-27T17:00:00Z").update(TASK_ID, patch(null, null, null, null, TaskStatus.completed), BOGOTA);
        assertThat(task.isInProgress()).isFalse();
        assertThat(task.isCompleted()).isTrue();
        assertThat(task.getCompletedAt()).isEqualTo(Instant.parse("2026-11-27T17:00:00Z"));

        // Volver a completar no cambia la fecha original de completado.
        serviceAt("2026-11-27T18:00:00Z").update(TASK_ID, patch(null, null, null, null, TaskStatus.completed), BOGOTA);
        assertThat(task.getCompletedAt()).isEqualTo(Instant.parse("2026-11-27T17:00:00Z"));

        serviceAt("2026-11-27T19:00:00Z").update(TASK_ID, patch(null, null, null, null, TaskStatus.open), BOGOTA);
        assertThat(task.isInProgress()).isFalse();
        assertThat(task.isCompleted()).isFalse();
        assertThat(task.getCompletedAt()).isNull();
    }

    @Test
    void updateValidatesDeadlineAgainstCreationDayNotToday() {
        existingTask();
        // Hoy es 29-nov, pero la tarea se creo el 27: el deadline debe ser del 27.
        TaskServiceImpl service = serviceAt("2026-11-29T15:00:00Z");

        TaskResponse ok = service.update(TASK_ID,
                patch(null, null, null, Instant.parse("2026-11-27T20:00:00Z"), null), BOGOTA);
        assertThat(ok.deadline()).isEqualTo(Instant.parse("2026-11-27T20:00:00Z"));

        assertThatThrownBy(() -> service.update(TASK_ID,
                patch(null, null, null, Instant.parse("2026-11-29T20:00:00Z"), null), BOGOTA))
                .isInstanceOf(InvalidTaskException.class);
    }

    @Test
    void updateThrowsNotFoundForUnknownId() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt("2026-11-27T16:00:00Z")
                .update(TASK_ID, patch("A", null, null, null, null), BOGOTA))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void updateRejectsEmptyPatch() {
        assertThatThrownBy(() -> serviceAt("2026-11-27T16:00:00Z")
                .update(TASK_ID, patch(null, null, null, null, null), BOGOTA))
                .isInstanceOf(InvalidTaskException.class);
        verify(taskRepository, never()).findById(any());
    }

    // ---- delete ----

    @Test
    void deleteRemovesExistingTask() {
        Task task = existingTask();

        serviceAt("2026-11-27T16:00:00Z").delete(TASK_ID);

        verify(taskRepository).delete(task);
    }

    @Test
    void deleteThrowsNotFoundAndDeletesNothing() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt("2026-11-27T16:00:00Z").delete(TASK_ID))
                .isInstanceOf(TaskNotFoundException.class);
        verify(taskRepository, never()).delete(any());
    }

    @Test
    void findRecentMapsRepositoryResultsToResponses() {
        TaskServiceImpl service = serviceAt("2026-11-27T15:00:00Z");
        Task task = new Task("Comprar pan", "Integral", Priority.high,
                Instant.parse("2026-11-27T14:00:00Z"), Instant.parse("2026-11-27T20:00:00Z"));
        when(taskRepository.findCreatedBetween(any(), any()))
                .thenReturn(List.of(task));

        List<TaskResponse> result = service.findRecent(BOGOTA);

        assertThat(result).singleElement()
                .satisfies(r -> {
                    assertThat(r.title()).isEqualTo("Comprar pan");
                    assertThat(r.priority()).isEqualTo(Priority.high);
                    assertThat(r.createdAt()).isEqualTo(Instant.parse("2026-11-27T14:00:00Z"));
                });
    }

    // ---- sincronizacion sin conexion ----

    @Test
    void createUsesClientIdAndCreatedAt() {
        // Creada sin conexion ayer 26-nov 23:00 Bogota (27-nov 04:00 UTC); se sincroniza el 27.
        TaskServiceImpl service = serviceAt("2026-11-27T15:00:00Z");
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
        TaskRequest request = new TaskRequest(TASK_ID, "A", "B", Priority.low,
                Instant.parse("2026-11-27T04:30:00Z"), Instant.parse("2026-11-27T04:00:00Z"));

        CreateResult<TaskResponse> result = service.create(request, BOGOTA);

        assertThat(result.created()).isTrue();
        assertThat(result.body().id()).isEqualTo(TASK_ID);
        assertThat(result.body().createdAt()).isEqualTo(Instant.parse("2026-11-27T04:00:00Z"));
    }

    @Test
    void createReturnsExistingTaskWhenIdAlreadyExists() {
        Task task = existingTask();
        TaskRequest retry = new TaskRequest(TASK_ID, "Otro", "Otra", Priority.high,
                Instant.parse("2026-11-27T23:00:00Z"), null);

        CreateResult<TaskResponse> result = serviceAt("2026-11-27T16:00:00Z").create(retry, BOGOTA);

        assertThat(result.created()).isFalse();
        assertThat(result.body().title()).isEqualTo(task.getTitle());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createRejectsClientCreatedAtOutsideAllowedRange() {
        TaskServiceImpl service = serviceAt("2026-11-27T15:00:00Z");
        // Antes de ayer (25-nov Bogota).
        TaskRequest tooOld = new TaskRequest(null, "A", "B", Priority.low,
                Instant.parse("2026-11-25T20:00:00Z"), Instant.parse("2026-11-25T15:00:00Z"));
        // Una hora en el futuro (fuera de la tolerancia de 5 min).
        TaskRequest future = new TaskRequest(null, "A", "B", Priority.low,
                Instant.parse("2026-11-27T20:00:00Z"), Instant.parse("2026-11-27T16:00:00Z"));

        assertThatThrownBy(() -> service.create(tooOld, BOGOTA))
                .isInstanceOf(InvalidTaskException.class);
        assertThatThrownBy(() -> service.create(future, BOGOTA))
                .isInstanceOf(InvalidTaskException.class);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateUsesChangedAtAsCompletedAt() {
        Task task = existingTask();

        serviceAt("2026-11-27T20:00:00Z").update(TASK_ID,
                new TaskPatchRequest(null, null, null, null, TaskStatus.completed,
                        Instant.parse("2026-11-27T17:30:00Z")), BOGOTA);

        assertThat(task.getCompletedAt()).isEqualTo(Instant.parse("2026-11-27T17:30:00Z"));
    }

    @Test
    void updateRejectsChangedAtBeforeCreationOrInFuture() {
        existingTask();
        TaskServiceImpl service = serviceAt("2026-11-27T20:00:00Z");

        assertThatThrownBy(() -> service.update(TASK_ID,
                new TaskPatchRequest(null, null, null, null, TaskStatus.completed,
                        Instant.parse("2026-11-27T14:00:00Z")), BOGOTA))
                .isInstanceOf(InvalidTaskException.class);
        assertThatThrownBy(() -> service.update(TASK_ID,
                new TaskPatchRequest(null, null, null, null, TaskStatus.completed,
                        Instant.parse("2026-11-27T21:00:00Z")), BOGOTA))
                .isInstanceOf(InvalidTaskException.class);
    }
}
