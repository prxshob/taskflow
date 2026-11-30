
package com.prashobh.taskflow.mapper;

import com.prashobh.taskflow.dto.TaskCreateRequest;
import com.prashobh.taskflow.dto.TaskPatchRequest;
import com.prashobh.taskflow.dto.TaskResponse;
import com.prashobh.taskflow.dto.TaskUpdateRequest;
import com.prashobh.taskflow.model.Task;
import com.prashobh.taskflow.model.TaskPriority;
import com.prashobh.taskflow.model.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class TaskMapperTest {

    private TaskMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new TaskMapper();
    }

    @Test
    void mapsCreateRequestAndPreservesEntityDefaultsWhenOptionalFieldsAreNull() {
        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("Learn Spring Boot");
        request.setDescription("Build a REST API");

        Task task = mapper.toTask(request);

        assertEquals("Learn Spring Boot", task.getTitle());
        assertEquals("Build a REST API", task.getDescription());
        assertEquals(TaskStatus.TODO, task.getStatus());
        assertEquals(TaskPriority.NONE, task.getPriority());
        assertNull(task.getDueDate());
    }

    @Test
    void mapsAllProvidedCreateRequestFields() {
        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("Prepare for interview");
        request.setDescription("Revise Java and Spring");
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setPriority(TaskPriority.HIGH);
        request.setDueDate(LocalDate.of(2027, 1, 15));

        Task task = mapper.toTask(request);

        assertEquals("Prepare for interview", task.getTitle());
        assertEquals("Revise Java and Spring", task.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
        assertEquals(TaskPriority.HIGH, task.getPriority());
        assertEquals(LocalDate.of(2027, 1, 15), task.getDueDate());
    }

    @Test
    void mapsTaskToResponseIncludingDescriptionAndTimestamps() {
        Task task = new Task();
        ReflectionTestUtils.setField(task, "id", 42L);

        Instant createdAt = Instant.parse("2026-11-28T10:00:00Z");
        Instant updatedAt = Instant.parse("2026-11-28T11:00:00Z");

        task.setTitle("Learn JUnit");
        task.setDescription("Write meaningful tests");
        task.setStatus(TaskStatus.IN_PROGRESS);
        task.setPriority(TaskPriority.MEDIUM);
        task.setDueDate(LocalDate.of(2026, 12, 15));
        ReflectionTestUtils.setField(task, "createdAt", createdAt);
        ReflectionTestUtils.setField(task, "updatedAt", updatedAt);

        TaskResponse response = mapper.toTaskResponse(task);

        assertEquals(42L, response.getId());
        assertEquals("Learn JUnit", response.getTitle());
        assertEquals("Write meaningful tests", response.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, response.getStatus());
        assertEquals(TaskPriority.MEDIUM, response.getPriority());
        assertEquals(LocalDate.of(2026, 12, 15), response.getDueDate());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(updatedAt, response.getUpdatedAt());
    }

    @Test
    void replacesAllEditableFields() {
        Task task = new Task();
        task.setTitle("Old title");
        task.setDescription("Old description");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setDueDate(LocalDate.of(2026, 12, 1));

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("New title");
        request.setDescription("New description");
        request.setStatus(TaskStatus.COMPLETED);
        request.setPriority(TaskPriority.HIGH);
        request.setDueDate(LocalDate.of(2026, 12, 20));

        mapper.replaceTask(request, task);

        assertEquals("New title", task.getTitle());
        assertEquals("New description", task.getDescription());
        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        assertEquals(TaskPriority.HIGH, task.getPriority());
        assertEquals(LocalDate.of(2026, 12, 20), task.getDueDate());
    }

    @Test
    void replacesNullableFieldsWithNull() {
        Task task = new Task();
        task.setTitle("Old title");
        task.setDescription("Old description");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setDueDate(LocalDate.of(2026, 12, 1));

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("New title");
        request.setDescription(null);
        request.setStatus(TaskStatus.COMPLETED);
        request.setPriority(TaskPriority.HIGH);
        request.setDueDate(null);

        mapper.replaceTask(request, task);

        assertNull(task.getDescription());
        assertNull(task.getDueDate());
    }

    @Test
    void patchesOnlyFieldsProvidedInRequest() {
        Task task = new Task();
        task.setTitle("Old title");
        task.setDescription("Existing description");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setDueDate(LocalDate.of(2026, 12, 1));

        TaskPatchRequest request = new TaskPatchRequest();
        request.setTitle("New title");

        mapper.patchTask(request, task);

        assertEquals("New title", task.getTitle());
        assertEquals("Existing description", task.getDescription());
        assertEquals(TaskStatus.TODO, task.getStatus());
        assertEquals(TaskPriority.LOW, task.getPriority());
        assertEquals(LocalDate.of(2026, 12, 1), task.getDueDate());
    }

    @Test
    void preservesAllFieldsWhenPatchRequestContainsOnlyNullValues() {
        Task task = new Task();
        task.setTitle("Existing title");
        task.setDescription("Existing description");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.MEDIUM);
        task.setDueDate(LocalDate.of(2026, 12, 1));

        TaskPatchRequest request = new TaskPatchRequest();

        mapper.patchTask(request, task);

        assertEquals("Existing title", task.getTitle());
        assertEquals("Existing description", task.getDescription());
        assertEquals(TaskStatus.TODO, task.getStatus());
        assertEquals(TaskPriority.MEDIUM, task.getPriority());
        assertEquals(LocalDate.of(2026, 12, 1), task.getDueDate());
    }
}
