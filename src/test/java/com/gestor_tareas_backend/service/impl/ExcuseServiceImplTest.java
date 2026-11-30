package com.gestor_tareas_backend.service.impl;

import com.gestor_tareas_backend.dto.request.ExcuseRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.ExcuseResponse;
import com.gestor_tareas_backend.exception.InvalidExcuseException;
import com.gestor_tareas_backend.exception.TaskNotFoundException;
import com.gestor_tareas_backend.mapper.ExcuseMapper;
import com.gestor_tareas_backend.model.Excuse;
import com.gestor_tareas_backend.model.Priority;
import com.gestor_tareas_backend.model.Task;
import com.gestor_tareas_backend.repository.ExcuseRepository;
import com.gestor_tareas_backend.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ExcuseServiceImplTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota"); // UTC-5
    private static final UUID TASK_ID = UUID.randomUUID();
    private static final String VALID_TEXT = "x".repeat(ExcuseServiceImpl.MIN_CHARS);

    private ExcuseRepository excuseRepository;
    private TaskRepository taskRepository;

    @BeforeEach
    void setUp() {
        excuseRepository = mock(ExcuseRepository.class);
        taskRepository = mock(TaskRepository.class);
    }

    private ExcuseServiceImpl serviceAt(String nowUtc) {
        Clock clock = Clock.fixed(Instant.parse(nowUtc), ZoneOffset.UTC);
        return new ExcuseServiceImpl(excuseRepository, taskRepository, new ExcuseMapper(), clock);
    }

    // Tarea creada el 27-nov 10:00 Bogota.
    private Task existingTask() {
        Task task = new Task("Comprar pan", "Integral", Priority.high,
                Instant.parse("2026-11-27T15:00:00Z"), Instant.parse("2026-11-27T23:00:00Z"));
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        return task;
    }

    @Test
    void createCopiesTaskDataSavesExcuseThenDeletesTask() {
        Task task = existingTask();
        when(excuseRepository.save(any(Excuse.class))).thenAnswer(inv -> inv.getArgument(0));

        ExcuseResponse result = serviceAt("2026-11-27T18:00:00Z")
                .createAndDeleteTask(TASK_ID, new ExcuseRequest("  " + VALID_TEXT + "  "))
                .body();

        ArgumentCaptor<Excuse> saved = ArgumentCaptor.forClass(Excuse.class);
        InOrder order = inOrder(excuseRepository, taskRepository);
        order.verify(excuseRepository).save(saved.capture());
        order.verify(taskRepository).delete(task);

        assertThat(saved.getValue().getText()).isEqualTo(VALID_TEXT);
        assertThat(result.taskTitle()).isEqualTo("Comprar pan");
        assertThat(result.taskPriority()).isEqualTo(Priority.high);
        assertThat(result.taskCreatedAt()).isEqualTo(Instant.parse("2026-11-27T15:00:00Z"));
        assertThat(result.createdAt()).isEqualTo(Instant.parse("2026-11-27T18:00:00Z"));
    }

    @Test
    void createRejectsTextShorterThanMinimumAfterTrim() {
        // 99 caracteres reales rodeados de espacios: no alcanza el minimo.
        String shortText = "   " + "x".repeat(ExcuseServiceImpl.MIN_CHARS - 1) + "   ";

        assertThatThrownBy(() -> serviceAt("2026-11-27T18:00:00Z")
                .createAndDeleteTask(TASK_ID, new ExcuseRequest(shortText)))
                .isInstanceOf(InvalidExcuseException.class);

        verifyNoInteractions(taskRepository, excuseRepository);
    }

    @Test
    void createUsesClientIdAndCreatedAt() {
        existingTask();
        when(excuseRepository.findById(any())).thenReturn(Optional.empty());
        when(excuseRepository.save(any(Excuse.class))).thenAnswer(inv -> inv.getArgument(0));
        UUID excuseId = UUID.randomUUID();

        CreateResult<ExcuseResponse> result = serviceAt("2026-11-27T18:00:00Z").createAndDeleteTask(TASK_ID,
                new ExcuseRequest(excuseId, VALID_TEXT, Instant.parse("2026-11-27T16:00:00Z")));

        assertThat(result.created()).isTrue();
        assertThat(result.body().id()).isEqualTo(excuseId);
        assertThat(result.body().createdAt()).isEqualTo(Instant.parse("2026-11-27T16:00:00Z"));
    }

    @Test
    void createReturnsExistingExcuseWhenIdAlreadyExists() {
        UUID excuseId = UUID.randomUUID();
        Excuse saved = new Excuse(excuseId, TASK_ID, "Comprar pan", Priority.high,
                Instant.parse("2026-11-27T15:00:00Z"), VALID_TEXT, Instant.parse("2026-11-27T16:00:00Z"));
        when(excuseRepository.findById(excuseId)).thenReturn(Optional.of(saved));

        CreateResult<ExcuseResponse> result = serviceAt("2026-11-27T18:00:00Z")
                .createAndDeleteTask(TASK_ID, new ExcuseRequest(excuseId, VALID_TEXT, null));

        assertThat(result.created()).isFalse();
        assertThat(result.body().id()).isEqualTo(excuseId);
        verifyNoInteractions(taskRepository);
        verify(excuseRepository, never()).save(any());
    }

    @Test
    void createReturnsExistingExcuseWhenTaskWasAlreadyDeleted() {
        // Reintento sin id de excusa: la tarea ya no existe pero tiene su excusa.
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());
        Excuse saved = new Excuse(TASK_ID, "Comprar pan", Priority.high,
                Instant.parse("2026-11-27T15:00:00Z"), VALID_TEXT, Instant.parse("2026-11-27T16:00:00Z"));
        when(excuseRepository.findFirstByTaskId(TASK_ID)).thenReturn(Optional.of(saved));

        CreateResult<ExcuseResponse> result = serviceAt("2026-11-27T18:00:00Z")
                .createAndDeleteTask(TASK_ID, new ExcuseRequest(VALID_TEXT));

        assertThat(result.created()).isFalse();
        assertThat(result.body().taskId()).isEqualTo(TASK_ID);
        verify(excuseRepository, never()).save(any());
    }

    @Test
    void createRejectsClientCreatedAtBeforeTaskOrInFuture() {
        existingTask();
        ExcuseServiceImpl service = serviceAt("2026-11-27T18:00:00Z");

        assertThatThrownBy(() -> service.createAndDeleteTask(TASK_ID,
                new ExcuseRequest(null, VALID_TEXT, Instant.parse("2026-11-27T14:00:00Z"))))
                .isInstanceOf(InvalidExcuseException.class);
        assertThatThrownBy(() -> service.createAndDeleteTask(TASK_ID,
                new ExcuseRequest(null, VALID_TEXT, Instant.parse("2026-11-27T19:00:00Z"))))
                .isInstanceOf(InvalidExcuseException.class);
        verify(excuseRepository, never()).save(any());
    }

    @Test
    void createThrowsNotFoundAndSavesNothing() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());
        when(excuseRepository.findFirstByTaskId(TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt("2026-11-27T18:00:00Z")
                .createAndDeleteTask(TASK_ID, new ExcuseRequest(VALID_TEXT)))
                .isInstanceOf(TaskNotFoundException.class);

        verify(excuseRepository, never()).save(any());
        verify(taskRepository, never()).delete(any());
    }

    @Test
    void findRecentQueriesFromStartOfYesterdayToStartOfTomorrow() {
        // 27-nov 03:00 UTC sigue siendo 26-nov (22:00) en Bogota -> hoy es 26, ayer 25.
        serviceAt("2026-11-27T03:00:00Z").findRecent(BOGOTA);

        verify(excuseRepository).findByTaskCreatedBetween(
                Instant.parse("2026-11-25T05:00:00Z"),
                Instant.parse("2026-11-27T05:00:00Z"));
    }

    @Test
    void findRecentMapsRepositoryResultsToResponses() {
        UUID taskId = UUID.randomUUID();
        Excuse excuse = new Excuse(taskId, "Comprar pan", Priority.low,
                Instant.parse("2026-11-27T14:00:00Z"), VALID_TEXT, Instant.parse("2026-11-27T16:00:00Z"));
        when(excuseRepository.findByTaskCreatedBetween(any(), any())).thenReturn(List.of(excuse));

        List<ExcuseResponse> result = serviceAt("2026-11-27T18:00:00Z").findRecent(BOGOTA);

        assertThat(result).singleElement().satisfies(r -> {
            assertThat(r.taskId()).isEqualTo(taskId);
            assertThat(r.taskTitle()).isEqualTo("Comprar pan");
            assertThat(r.text()).isEqualTo(VALID_TEXT);
        });
    }
}
