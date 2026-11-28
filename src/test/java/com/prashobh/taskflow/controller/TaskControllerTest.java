
package com.prashobh.taskflow.controller;

import com.prashobh.taskflow.dto.TaskCreateRequest;
import com.prashobh.taskflow.dto.TaskResponse;
import com.prashobh.taskflow.dto.TaskUpdateRequest;
import com.prashobh.taskflow.exception.DuplicateTaskException;
import com.prashobh.taskflow.exception.TaskNotFoundException;
import com.prashobh.taskflow.model.TaskPriority;
import com.prashobh.taskflow.model.TaskStatus;
import com.prashobh.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService service;

    private TaskResponse response(
            Long id,
            String title,
            String description,
            TaskStatus status,
            TaskPriority priority
    ) {
        TaskResponse response = new TaskResponse();
        response.setId(id);
        response.setTitle(title);
        response.setDescription(description);
        response.setStatus(status);
        response.setPriority(priority);
        response.setCreatedAt(Instant.parse("2026-11-28T10:00:00Z"));
        response.setUpdatedAt(Instant.parse("2026-11-28T10:30:00Z"));
        response.setDueDate(LocalDate.of(2026, 12, 15));
        return response;
    }

    @Test
    void getTasksReturnsEmptyList() throws Exception {
        when(service.getTasks()).thenReturn(List.of());

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(service).getTasks();
    }

    @Test
    void getTasksReturnsListWithTaskDetails() throws Exception {
        when(service.getTasks()).thenReturn(List.of(
                response(1L, "Learn JUnit", "Write tests",
                        TaskStatus.IN_PROGRESS, TaskPriority.HIGH),
                response(2L, "Learn Mockito", null,
                        TaskStatus.TODO, TaskPriority.NONE)
        ));

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Learn JUnit"))
                .andExpect(jsonPath("$[0].description").value("Write tests"))
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[0].priority").value("HIGH"))
                .andExpect(jsonPath("$[0].createdAt").exists())
                .andExpect(jsonPath("$[0].updatedAt").exists())
                .andExpect(jsonPath("$[0].dueDate").value("2026-12-15"))
                .andExpect(jsonPath("$[1].title").value("Learn Mockito"))
                .andExpect(jsonPath("$[1].description").doesNotExist())
                .andExpect(jsonPath("$[1].status").value("TODO"))
                .andExpect(jsonPath("$[1].priority").value("NONE"));

        verify(service).getTasks();
    }

    @Test
    void getTaskReturnsTaskWhenItExists() throws Exception {
        when(service.getTask(1L)).thenReturn(
                response(1L, "Learn JUnit", "Write tests",
                        TaskStatus.IN_PROGRESS, TaskPriority.HIGH)
        );

        mockMvc.perform(get("/api/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Learn JUnit"))
                .andExpect(jsonPath("$.description").value("Write tests"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andExpect(jsonPath("$.dueDate").value("2026-12-15"));

        verify(service).getTask(1L);
    }

    @Test
    void getTaskReturnsNotFoundWhenTaskDoesNotExist() throws Exception {
        when(service.getTask(99L)).thenThrow(new TaskNotFoundException(99L));

        mockMvc.perform(get("/api/tasks/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("TASK_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Task 99 doesn't exist"))
                .andExpect(jsonPath("$.path").value("/api/tasks/99"));

        verify(service).getTask(99L);
    }

    @Test
    void getTaskReturnsBadRequestWhenIdIsNotNumeric() throws Exception {
        mockMvc.perform(get("/api/tasks/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Task ID must be a number"));

        verifyNoInteractions(service);
    }

    @Test
    void createTaskReturnsCreatedResponse() throws Exception {
        when(service.createTask(any(TaskCreateRequest.class))).thenReturn(
                response(10L, "Learn Spring", "Build an API",
                        TaskStatus.TODO, TaskPriority.MEDIUM)
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Learn Spring",
                                  "description": "Build an API",
                                  "status": "TODO",
                                  "priority": "MEDIUM",
                                  "dueDate": "2026-12-15"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Learn Spring"))
                .andExpect(jsonPath("$.description").value("Build an API"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-15"));

        verify(service).createTask(any(TaskCreateRequest.class));
    }

    @Test
    void createTaskReturnsBadRequestWhenTitleIsBlank() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "   ",
                                  "description": "Some description"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors", hasSize(1)));

        verifyNoInteractions(service);
    }

    @Test
    void createTaskReturnsBadRequestWhenTitleIsMissing() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Some description"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        verifyNoInteractions(service);
    }

    @Test
    void createTaskReturnsConflictWhenTitleAlreadyExists() throws Exception {
        when(service.createTask(any(TaskCreateRequest.class)))
                .thenThrow(new DuplicateTaskException(
                        "Task with title 'Learn Java' already exists!"
                ));

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Learn Java"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message")
                        .value("Task with title 'Learn Java' already exists!"));
    }

    @Test
    void updateTaskReturnsUpdatedResponse() throws Exception {
        when(service.updateTask(any(Long.class), any(TaskUpdateRequest.class)))
                .thenReturn(response(
                        10L, "Updated title", "Updated description",
                        TaskStatus.COMPLETED, TaskPriority.HIGH
                ));

        mockMvc.perform(put("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated title",
                                  "description": "Updated description",
                                  "status": "COMPLETED",
                                  "priority": "HIGH",
                                  "dueDate": "2026-12-15"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Updated title"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.priority").value("HIGH"));

        verify(service).updateTask(any(Long.class), any(TaskUpdateRequest.class));
    }

    @Test
    void updateTaskReturnsBadRequestWhenTitleIsBlank() throws Exception {
        mockMvc.perform(put("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        verifyNoInteractions(service);
    }

    @Test
    void updateTaskReturnsNotFoundWhenTaskDoesNotExist() throws Exception {
        when(service.updateTask(eq(99L), any(TaskUpdateRequest.class)))
                .thenThrow(new TaskNotFoundException(99L, "Unable to update!"));

        mockMvc.perform(put("/api/tasks/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated title"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("TASK_NOT_FOUND"))
                .andExpect(jsonPath("$.message")
                        .value("Unable to update! Task 99 doesn't exist"));
    }

    @Test
    void updateTaskReturnsConflictWhenTitleIsAlreadyUsed() throws Exception {
        when(service.updateTask(eq(10L), any(TaskUpdateRequest.class)))
                .thenThrow(new DuplicateTaskException(
                        "Task with title 'Existing title' already exists!"
                ));

        mockMvc.perform(put("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Existing title"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    @Test
    void updateTaskReturnsBadRequestForInvalidEnumValue() throws Exception {
        mockMvc.perform(put("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated title",
                                  "status": "INVALID_STATUS"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        verifyNoInteractions(service);
    }

    @Test
    void deleteTaskReturnsNoContent() throws Exception {
        doNothing().when(service).deleteTask(10L);

        mockMvc.perform(delete("/api/tasks/10"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(service).deleteTask(10L);
    }

    @Test
    void deleteTaskReturnsNotFoundWhenTaskDoesNotExist() throws Exception {
        doThrow(new TaskNotFoundException(99L, "Unable to delete!"))
                .when(service).deleteTask(99L);

        mockMvc.perform(delete("/api/tasks/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("TASK_NOT_FOUND"))
                .andExpect(jsonPath("$.message")
                        .value("Unable to delete! Task 99 doesn't exist"));

        verify(service).deleteTask(99L);
    }
}
