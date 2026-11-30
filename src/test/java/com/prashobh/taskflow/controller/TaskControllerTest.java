
package com.prashobh.taskflow.controller;

import com.prashobh.taskflow.dto.*;
import com.prashobh.taskflow.exception.TaskNotFoundException;
import com.prashobh.taskflow.model.TaskPriority;
import com.prashobh.taskflow.model.TaskStatus;
import com.prashobh.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.*;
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
    void getTasksReturnsPaginatedResponse() throws Exception {
        List<TaskResponse> tasks = List.of(
                response(1L, "Learn JUnit", "Write tests",
                        TaskStatus.IN_PROGRESS, TaskPriority.HIGH),
                response(2L, "Learn Mockito", null,
                        TaskStatus.TODO, TaskPriority.NONE)
        );

        Page<TaskResponse> page = new PageImpl<>(
                tasks,
                PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "createdAt")),
                5
        );

        PageResponse<TaskResponse> pageResponse = new PageResponse<>(page);

        when(service.getTasks(
                any(),
                any(),
                any(),
                any()
        )).thenReturn(pageResponse);

        mockMvc.perform(get("/api/tasks")
                        .param("page", "0")
                        .param("size", "2")
                        .param("sortBy", "createdAt")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Learn JUnit"))
                .andExpect(jsonPath("$.content[0].description").value("Write tests"))
                .andExpect(jsonPath("$.content[0].status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.content[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.content[0].createdAt").exists())
                .andExpect(jsonPath("$.content[0].updatedAt").exists())
                .andExpect(jsonPath("$.content[0].dueDate").value("2026-12-15"))
                .andExpect(jsonPath("$.content[1].title").value("Learn Mockito"))
                .andExpect(jsonPath("$.content[1].description").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        verify(service).getTasks(any(), any(), any(), any());
    }

    @Test
    void getTasksAcceptsCombinedFilters() throws Exception {
        List<TaskResponse> tasks = List.of(
                response(1L, "Learn JUnit", "Write tests",
                        TaskStatus.IN_PROGRESS, TaskPriority.HIGH),
                response(2L, "Learn Mockito", null,
                        TaskStatus.TODO, TaskPriority.NONE)
        );
        Page<TaskResponse> page = new PageImpl<>(
                tasks,
                PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "createdAt")),
                5
        );

        PageResponse<TaskResponse> pageResponse = new PageResponse<>(page);

        when(service.getTasks(any(), any(), any(), any()))
                .thenReturn(pageResponse);

        mockMvc.perform(get("/api/tasks")
                        .param("status", "IN_PROGRESS")
                        .param("priority", "HIGH")
                        .param("search", "spring")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk());

        verify(service).getTasks(
                eq(TaskStatus.IN_PROGRESS),
                eq(TaskPriority.HIGH),
                eq("spring"),
                any(Pageable.class)
        );
    }

    @Test
    void getTasksReturnsBadRequestForInvalidStatus() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("status", "INVALID"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void getTasksReturnsBadRequestForInvalidPriority() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("priority", "URGENT"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void getTasksReturnsBadRequestForNegativePage() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        verifyNoInteractions(service);
    }

    @Test
    void getTasksReturnsBadRequestForInvalidPageSize() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        verifyNoInteractions(service);
    }

    @Test
    void getTasksReturnsBadRequestForInvalidSortField() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("sortBy", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        verifyNoInteractions(service);
    }

    @Test
    void getTasksReturnsBadRequestForInvalidSortDirection() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("direction", "sideways"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        verifyNoInteractions(service);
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
                .andExpect(jsonPath("$.message").value("Invalid value for parameter: id"));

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
                              "title": "Updated title",
                              "status": "TODO",
                              "priority": "NONE"
                            }
                            """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("TASK_NOT_FOUND"))
                .andExpect(jsonPath("$.message")
                        .value("Unable to update! Task 99 doesn't exist"));

        verify(service).updateTask(eq(99L), any(TaskUpdateRequest.class));
    }

    @Test
    void createTaskReturnsCreatedWhenTitleIsDuplicate() throws Exception {
        when(service.createTask(any(TaskCreateRequest.class))).thenReturn(
                response(11L, "Learn Spring", null,
                        TaskStatus.TODO, TaskPriority.NONE)
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "title": "Learn Spring"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.title").value("Learn Spring"));

        verify(service).createTask(any(TaskCreateRequest.class));
    }

    @Test
    void updateTaskReturnsBadRequestWhenRequiredFieldsAreMissing() throws Exception {
        mockMvc.perform(put("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "title": "Updated title"
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void patchTaskReturnsUpdatedResponse() throws Exception {
        when(service.patchTask(eq(10L), any(TaskPatchRequest.class)))
                .thenReturn(response(
                        10L,
                        "Updated title",
                        "Existing description",
                        TaskStatus.TODO,
                        TaskPriority.LOW
                ));

        mockMvc.perform(patch("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "title": "Updated title"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Updated title"))
                .andExpect(jsonPath("$.description").value("Existing description"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("LOW"));

        verify(service).patchTask(eq(10L), any(TaskPatchRequest.class));
    }

    @Test
    void patchTaskReturnsUpdatedResponseWhenOnlyStatusIsProvided() throws Exception {
        when(service.patchTask(eq(10L), any(TaskPatchRequest.class)))
                .thenReturn(response(
                        10L,
                        "Existing title",
                        "Existing description",
                        TaskStatus.COMPLETED,
                        TaskPriority.LOW
                ));

        mockMvc.perform(patch("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "status": "COMPLETED"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Existing title"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        verify(service).patchTask(eq(10L), any(TaskPatchRequest.class));
    }

    @Test
    void patchTaskReturnsBadRequestWhenTitleIsBlank() throws Exception {
        mockMvc.perform(patch("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "title": "   "
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        verifyNoInteractions(service);
    }

    @Test
    void patchTaskReturnsBadRequestForInvalidStatus() throws Exception {
        mockMvc.perform(patch("/api/tasks/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "status": "INVALID_STATUS"
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void patchTaskReturnsNotFoundWhenTaskDoesNotExist() throws Exception {
        when(service.patchTask(eq(99L), any(TaskPatchRequest.class)))
                .thenThrow(new TaskNotFoundException(99L, "Unable to update!"));

        mockMvc.perform(patch("/api/tasks/99")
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

        verify(service).patchTask(eq(99L), any(TaskPatchRequest.class));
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
