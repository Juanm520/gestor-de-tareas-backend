package com.gestor_tareas_backend.controller;

import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.model.Priority;
import com.gestor_tareas_backend.service.contracts.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
}
