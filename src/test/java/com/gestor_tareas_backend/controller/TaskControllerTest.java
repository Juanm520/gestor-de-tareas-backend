package com.gestor_tareas_backend.controller;

import com.gestor_tareas_backend.dto.request.TaskPatchRequest;
import com.gestor_tareas_backend.dto.request.TaskRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.exception.InvalidTaskException;
import com.gestor_tareas_backend.exception.TaskNotFoundException;
import com.gestor_tareas_backend.model.Priority;
import com.gestor_tareas_backend.model.TaskStatus;
import com.gestor_tareas_backend.service.contracts.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @Test
    void getAllReturnsTasks() throws Exception {
        UUID id = UUID.randomUUID();
        TaskResponse task = new TaskResponse(
                id, "Comprar pan", "Integral", Priority.high,
                Instant.parse("2026-11-27T10:00:00Z"), Instant.parse("2026-11-27T18:00:00Z"),
                false, false, null);
        when(taskService.findAll()).thenReturn(List.of(task));

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].priority").value("high"))
                .andExpect(jsonPath("$[0].deadline").value("2026-11-27T18:00:00Z"))
                .andExpect(jsonPath("$[0].inProgress").value(false))
                .andExpect(jsonPath("$[0].completedAt").isEmpty());
    }

    @Test
    void getRecentUsesZoneParam() throws Exception {
        when(taskService.findRecent(ZoneId.of("Europe/Madrid"))).thenReturn(List.of());

        mockMvc.perform(get("/api/tasks/recent").param("zone", "Europe/Madrid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(taskService).findRecent(ZoneId.of("Europe/Madrid"));
    }

    @Test
    void getRecentDefaultsToConfiguredZone() throws Exception {
        mockMvc.perform(get("/api/tasks/recent"))
                .andExpect(status().isOk());

        verify(taskService).findRecent(ZoneId.of("America/Bogota"));
    }

    @Test
    void createReturns201WithCreatedTask() throws Exception {
        UUID id = UUID.randomUUID();
        TaskResponse created = new TaskResponse(
                id, "Comprar pan", "Integral", Priority.medium,
                Instant.parse("2026-11-27T15:00:00Z"), Instant.parse("2026-11-27T20:00:00Z"),
                false, false, null);
        when(taskService.create(any(TaskRequest.class), eq(ZoneId.of("America/Bogota")))).thenReturn(new CreateResult<>(created, true));

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Comprar pan","description":"Integral",
                                 "priority":"medium","deadline":"2026-11-27T20:00:00Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.priority").value("medium"))
                .andExpect(jsonPath("$.completed").value(false));
    }

    @Test
    void createReturns200WhenTaskAlreadyExisted() throws Exception {
        UUID id = UUID.randomUUID();
        TaskResponse existing = new TaskResponse(
                id, "Comprar pan", "Integral", Priority.medium,
                Instant.parse("2026-11-27T15:00:00Z"), Instant.parse("2026-11-27T20:00:00Z"),
                false, false, null);
        when(taskService.create(any(TaskRequest.class), any())).thenReturn(new CreateResult<>(existing, false));

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"%s","title":"Comprar pan","description":"Integral",
                                 "priority":"medium","deadline":"2026-11-27T20:00:00Z",
                                 "createdAt":"2026-11-27T15:00:00Z"}
                                """.formatted(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));

        verify(taskService).create(eq(new TaskRequest(id, "Comprar pan", "Integral", Priority.medium,
                Instant.parse("2026-11-27T20:00:00Z"), Instant.parse("2026-11-27T15:00:00Z"))), any());
    }

    @Test
    void createRejectsInvalidFields() throws Exception {
        String longTitle = "x".repeat(51);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","description":"  "}
                                """.formatted(longTitle)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.priority").exists())
                .andExpect(jsonPath("$.errors.deadline").exists());

        verifyNoInteractions(taskService);
    }

    @Test
    void createRejectsUnknownPriority() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"A","description":"B",
                                 "priority":"urgent","deadline":"2026-11-27T20:00:00Z"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void createReturns400WhenServiceRejectsDeadline() throws Exception {
        when(taskService.create(any(), any()))
                .thenThrow(new InvalidTaskException("deadline", "fuera del día"));

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"A","description":"B",
                                 "priority":"low","deadline":"2026-12-01T20:00:00Z"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deadline").value("fuera del día"));
    }

    @Test
    void patchReturnsUpdatedTask() throws Exception {
        UUID id = UUID.randomUUID();
        TaskResponse updated = new TaskResponse(
                id, "A", "B", Priority.low,
                Instant.parse("2026-11-27T15:00:00Z"), Instant.parse("2026-11-27T20:00:00Z"),
                false, true, Instant.parse("2026-11-27T17:00:00Z"));
        when(taskService.update(eq(id), any(TaskPatchRequest.class), eq(ZoneId.of("America/Bogota"))))
                .thenReturn(updated);

        mockMvc.perform(patch("/api/tasks/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"completed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.completedAt").value("2026-11-27T17:00:00Z"));

        verify(taskService).update(eq(id),
                eq(new TaskPatchRequest(null, null, null, null, TaskStatus.completed)),
                eq(ZoneId.of("America/Bogota")));
    }

    @Test
    void patchRejectsBlankOrTooLongFields() throws Exception {
        mockMvc.perform(patch("/api/tasks/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"   \",\"description\":\"%s\"}".formatted("x".repeat(501))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists());

        verifyNoInteractions(taskService);
    }

    @Test
    void patchRejectsUnknownStatus() throws Exception {
        mockMvc.perform(patch("/api/tasks/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"overdue\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchReturns404WhenTaskDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();
        when(taskService.update(eq(id), any(), any())).thenThrow(new TaskNotFoundException(id));

        mockMvc.perform(patch("/api/tasks/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"A\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void patchRejectsInvalidId() throws Exception {
        mockMvc.perform(patch("/api/tasks/{id}", "no-es-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"A\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
    }

    @Test
    void deleteReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/tasks/{id}", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(taskService).delete(id);
    }

    @Test
    void deleteReturns404WhenTaskDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new TaskNotFoundException(id)).when(taskService).delete(id);

        mockMvc.perform(delete("/api/tasks/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteRejectsInvalidId() throws Exception {
        mockMvc.perform(delete("/api/tasks/{id}", "no-es-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verifyNoInteractions(taskService);
    }

    @Test
    void getRecentRejectsInvalidZone() throws Exception {
        mockMvc.perform(get("/api/tasks/recent").param("zone", "No/Existe"))
                .andExpect(status().isBadRequest());
    }
}
