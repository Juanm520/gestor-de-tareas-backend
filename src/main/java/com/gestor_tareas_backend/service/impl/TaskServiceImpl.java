package com.gestor_tareas_backend.service.impl;

import com.gestor_tareas_backend.dto.response.TaskResponse;
import com.gestor_tareas_backend.mapper.TaskMapper;
import com.gestor_tareas_backend.repository.TaskRepository;
import com.gestor_tareas_backend.service.contracts.TaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;

    public TaskServiceImpl(TaskRepository taskRepository, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskResponse> findAll() {
        return taskRepository.findAll()
                .stream()
                .map(taskMapper::toResponse)
                .toList();
    }
}
