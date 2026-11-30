package com.gestor_tareas_backend.controller;

import com.gestor_tareas_backend.dto.request.ExcuseRequest;
import com.gestor_tareas_backend.dto.response.CreateResult;
import com.gestor_tareas_backend.dto.response.ExcuseResponse;
import com.gestor_tareas_backend.exception.InvalidExcuseException;
import com.gestor_tareas_backend.exception.TaskNotFoundException;
import com.gestor_tareas_backend.model.Priority;
import com.gestor_tareas_backend.service.contracts.ExcuseService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExcuseController.class)
class ExcuseControllerTest {

    private static final String TEXT = "x".repeat(100);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExcuseService excuseService;

    private ExcuseResponse sampleExcuse(UUID taskId) {
        return new ExcuseResponse(UUID.randomUUID(), taskId, "Comprar pan", Priority.high,
                Instant.parse("2026-11-27T15:00:00Z"), TEXT, Instant.parse("2026-11-27T18:00:00Z"));
    }

    @Test
    void createReturns201WithExcuse() throws Exception {
        UUID taskId = UUID.randomUUID();
        when(excuseService.createAndDeleteTask(eq(taskId), any(ExcuseRequest.class)))
                .thenReturn(new CreateResult<>(sampleExcuse(taskId), true));

        mockMvc.perform(post("/api/tasks/{id}/excuse", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"%s\"}".formatted(TEXT)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taskId").value(taskId.toString()))
                .andExpect(jsonPath("$.taskTitle").value("Comprar pan"))
                .andExpect(jsonPath("$.taskPriority").value("high"))
                .andExpect(jsonPath("$.taskCreatedAt").value("2026-11-27T15:00:00Z"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-27T18:00:00Z"));

        verify(excuseService).createAndDeleteTask(taskId, new ExcuseRequest(TEXT));
    }

    @Test
    void createReturns200WhenExcuseAlreadyExisted() throws Exception {
        UUID taskId = UUID.randomUUID();
        UUID excuseId = UUID.randomUUID();
        when(excuseService.createAndDeleteTask(eq(taskId), any(ExcuseRequest.class)))
                .thenReturn(new CreateResult<>(sampleExcuse(taskId), false));

        mockMvc.perform(post("/api/tasks/{id}/excuse", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"%s\",\"text\":\"%s\",\"createdAt\":\"2026-11-27T16:00:00Z\"}"
                                .formatted(excuseId, TEXT)))
                .andExpect(status().isOk());

        verify(excuseService).createAndDeleteTask(taskId,
                new ExcuseRequest(excuseId, TEXT, Instant.parse("2026-11-27T16:00:00Z")));
    }

    @Test
    void createRejectsBlankOrTooLongText() throws Exception {
        mockMvc.perform(post("/api/tasks/{id}/excuse", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.text").exists());

        mockMvc.perform(post("/api/tasks/{id}/excuse", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"%s\"}".formatted("x".repeat(1001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.text").exists());

        verifyNoInteractions(excuseService);
    }

    @Test
    void createReturns400WhenServiceRejectsText() throws Exception {
        when(excuseService.createAndDeleteTask(any(), any()))
                .thenThrow(new InvalidExcuseException("text", "muy corta"));

        mockMvc.perform(post("/api/tasks/{id}/excuse", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"corta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.text").value("muy corta"));
    }

    @Test
    void createReturns404WhenTaskDoesNotExist() throws Exception {
        UUID taskId = UUID.randomUUID();
        when(excuseService.createAndDeleteTask(eq(taskId), any()))
                .thenThrow(new TaskNotFoundException(taskId));

        mockMvc.perform(post("/api/tasks/{id}/excuse", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"%s\"}".formatted(TEXT)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void createRejectsInvalidId() throws Exception {
        mockMvc.perform(post("/api/tasks/{id}/excuse", "no-es-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"%s\"}".formatted(TEXT)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.taskId").exists());

        verifyNoInteractions(excuseService);
    }

    @Test
    void getAllReturnsExcuses() throws Exception {
        UUID taskId = UUID.randomUUID();
        when(excuseService.findAll()).thenReturn(List.of(sampleExcuse(taskId)));

        mockMvc.perform(get("/api/excuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].taskId").value(taskId.toString()))
                .andExpect(jsonPath("$[0].text").value(TEXT));
    }

    @Test
    void getRecentUsesZoneParamOrDefault() throws Exception {
        mockMvc.perform(get("/api/excuses/recent").param("zone", "Europe/Madrid"))
                .andExpect(status().isOk());
        verify(excuseService).findRecent(ZoneId.of("Europe/Madrid"));

        mockMvc.perform(get("/api/excuses/recent"))
                .andExpect(status().isOk());
        verify(excuseService).findRecent(ZoneId.of("America/Bogota"));
    }
}
