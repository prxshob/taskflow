
package com.prashobh.taskflow.service;

import com.prashobh.taskflow.dto.*;
import com.prashobh.taskflow.exception.TaskNotFoundException;
import com.prashobh.taskflow.mapper.TaskMapper;
import com.prashobh.taskflow.model.Task;
import com.prashobh.taskflow.model.TaskPriority;
import com.prashobh.taskflow.model.TaskStatus;
import com.prashobh.taskflow.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository repository;

    private TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService(repository, new TaskMapper());
    }

    private Task taskWithId(Long id, String title) {
        Task task = new Task();
        ReflectionTestUtils.setField(task, "id", id);
        task.setTitle(title);
        return task;
    }

    @Test
    void returnsPaginatedTasks() {
        List<Task> tasks = List.of(
                taskWithId(1L, "Learn Java"),
                taskWithId(2L, "Learn Spring")
        );

        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<Task> taskPage = new PageImpl<>(
                tasks,
                pageable,
                5
        );

        when(repository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(taskPage);

        PageResponse<TaskResponse> response = service.getTasks(
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH,
                "spring",
                pageable
        );

        assertEquals(2, response.getContent().size());
        assertEquals("Learn Java", response.getContent().get(0).getTitle());
        assertEquals("Learn Spring", response.getContent().get(1).getTitle());

        assertEquals(0, response.getPage());
        assertEquals(2, response.getSize());
        assertEquals(5, response.getTotalElements());
        assertEquals(3, response.getTotalPages());
        assertTrue(response.isFirst());
        assertFalse(response.isLast());

        verify(repository).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    void returnsEmptyPageWhenNoTasksExist() {
        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> emptyPage = Page.empty(pageable);

        when(repository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(emptyPage);

        PageResponse<TaskResponse> response = service.getTasks(
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH,
                "spring",
                pageable
        );

        assertNotNull(response);
        assertTrue(response.getContent().isEmpty());
        assertEquals(0, response.getTotalElements());
        assertEquals(0, response.getTotalPages());
        assertTrue(response.isFirst());
        assertTrue(response.isLast());

        verify(repository).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    void returnsTaskWhenItExists() {
        Task task = taskWithId(1L, "Learn Mockito");
        task.setDescription("Practice mocking");
        when(repository.findById(1L)).thenReturn(Optional.of(task));

        TaskResponse response = service.getTask(1L);

        assertEquals(1L, response.getId());
        assertEquals("Learn Mockito", response.getTitle());
        assertEquals("Practice mocking", response.getDescription());
        verify(repository).findById(1L);
    }

    @Test
    void throwsNotFoundWhenGettingTaskThatDoesNotExist() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        TaskNotFoundException exception = assertThrows(
                TaskNotFoundException.class,
                () -> service.getTask(99L)
        );

        assertEquals("Task 99 doesn't exist", exception.getMessage());
        verify(repository).findById(99L);
    }

    @Test
    void createsTaskWithProvidedFields() {
        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("Learn Mockito");
        request.setDescription("Practice unit testing");
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setPriority(TaskPriority.HIGH);
        request.setDueDate(LocalDate.of(2026, 12, 20));

        when(repository.save(any(Task.class))).thenAnswer(invocation -> {
            Task saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        TaskResponse response = service.createTask(request);

        assertEquals(10L, response.getId());
        assertEquals("Learn Mockito", response.getTitle());
        assertEquals("Practice unit testing", response.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, response.getStatus());
        assertEquals(TaskPriority.HIGH, response.getPriority());
        assertEquals(LocalDate.of(2026, 12, 20), response.getDueDate());

        verify(repository).save(any(Task.class));
    }

    @Test
    void createsTasksWithDuplicateTitles() {
        TaskCreateRequest firstRequest = new TaskCreateRequest();
        firstRequest.setTitle("Buy groceries");

        TaskCreateRequest secondRequest = new TaskCreateRequest();
        secondRequest.setTitle("Buy groceries");

        when(repository.save(any(Task.class))).thenAnswer(
                new org.mockito.stubbing.Answer<Task>() {
                    private Long nextId = 1L;

                    @Override
                    public Task answer(
                            org.mockito.invocation.InvocationOnMock invocation
                    ) {
                        Task task = invocation.getArgument(0);

                        ReflectionTestUtils.setField(
                                task,
                                "id",
                                nextId++
                        );

                        return task;
                    }
                }
        );

        TaskResponse first = service.createTask(firstRequest);
        TaskResponse second = service.createTask(secondRequest);

        assertEquals("Buy groceries", first.getTitle());
        assertEquals("Buy groceries", second.getTitle());

        assertNotNull(first.getId());
        assertNotNull(second.getId());
        assertNotEquals(first.getId(), second.getId());

        assertEquals(1L, first.getId());
        assertEquals(2L, second.getId());

        verify(repository, times(2)).save(any(Task.class));
    }

    @Test
    void createsTaskWithDefaultStatusAndPriorityWhenNotProvided() {
        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("Default values");

        when(repository.save(any(Task.class))).thenAnswer(invocation -> {
            Task saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });

        TaskResponse response = service.createTask(request);

        assertEquals(TaskStatus.TODO, response.getStatus());
        assertEquals(TaskPriority.NONE, response.getPriority());
        assertNull(response.getDescription());
        assertNull(response.getDueDate());
    }
    @Test
    void replacesNullableFieldsWithNullWhenUpdatingTask() {
        Task existing = taskWithId(5L, "Old title");
        existing.setDescription("Old description");
        existing.setStatus(TaskStatus.TODO);
        existing.setPriority(TaskPriority.LOW);
        existing.setDueDate(LocalDate.of(2026, 12, 1));

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("New title");
        request.setDescription(null);
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setPriority(TaskPriority.HIGH);
        request.setDueDate(null);

        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        TaskResponse response = service.updateTask(5L, request);

        assertEquals("New title", response.getTitle());
        assertNull(response.getDescription());
        assertNull(response.getDueDate());

        assertNull(existing.getDescription());
        assertNull(existing.getDueDate());

        verify(repository).flush();
    }

    @Test
    void replacesAllEditableFieldsWhenUpdatingTask() {
        Task existing = taskWithId(5L, "Old title");
        existing.setDescription("Old description");
        existing.setStatus(TaskStatus.TODO);
        existing.setPriority(TaskPriority.LOW);
        existing.setDueDate(LocalDate.of(2026, 12, 1));

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("New title");
        request.setDescription("New description");
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setPriority(TaskPriority.HIGH);
        request.setDueDate(LocalDate.of(2026, 12, 25));

        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        TaskResponse response = service.updateTask(5L, request);

        assertEquals("New title", response.getTitle());
        assertEquals("New description", response.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, response.getStatus());
        assertEquals(TaskPriority.HIGH, response.getPriority());
        assertEquals(LocalDate.of(2026, 12, 25), response.getDueDate());

        InOrder order = inOrder(repository);
        order.verify(repository).findById(5L);
        order.verify(repository).flush();

        verify(repository, never()).save(any(Task.class));
    }

    @Test
    void allowsUpdatingTaskWithoutChangingItsTitle() {
        Task existing = taskWithId(5L, "Same title");

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("Same title");
        request.setDescription("Updated description");

        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        TaskResponse response = service.updateTask(5L, request);

        assertEquals("Same title", response.getTitle());
        assertEquals("Updated description", response.getDescription());
        verify(repository).flush();
        verify(repository, never()).save(any(Task.class));
    }

    @Test
    void patchesOnlyProvidedFields() {
        Task existing = taskWithId(5L, "Old title");
        existing.setDescription("Existing description");
        existing.setStatus(TaskStatus.TODO);
        existing.setPriority(TaskPriority.LOW);
        existing.setDueDate(LocalDate.of(2026, 12, 1));

        TaskPatchRequest request = new TaskPatchRequest();
        request.setTitle("New title");

        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        TaskResponse response = service.patchTask(5L, request);

        assertEquals("New title", response.getTitle());
        assertEquals("Existing description", response.getDescription());
        assertEquals(TaskStatus.TODO, response.getStatus());
        assertEquals(TaskPriority.LOW, response.getPriority());
        assertEquals(LocalDate.of(2026, 12, 1), response.getDueDate());

        verify(repository).flush();
        verify(repository, never()).save(any(Task.class));
    }

    @Test
    void patchesMultipleProvidedFieldsAndPreservesUnspecifiedFields() {
        Task existing = taskWithId(5L, "Old title");
        existing.setDescription("Existing description");
        existing.setStatus(TaskStatus.TODO);
        existing.setPriority(TaskPriority.LOW);
        existing.setDueDate(LocalDate.of(2026, 12, 1));

        TaskPatchRequest request = new TaskPatchRequest();
        request.setStatus(TaskStatus.COMPLETED);
        request.setPriority(TaskPriority.HIGH);

        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        TaskResponse response = service.patchTask(5L, request);

        assertEquals("Old title", response.getTitle());
        assertEquals("Existing description", response.getDescription());
        assertEquals(TaskStatus.COMPLETED, response.getStatus());
        assertEquals(TaskPriority.HIGH, response.getPriority());
        assertEquals(LocalDate.of(2026, 12, 1), response.getDueDate());

        verify(repository).flush();
    }

    @Test
    void throwsNotFoundWhenPatchingTaskThatDoesNotExist() {
        TaskPatchRequest request = new TaskPatchRequest();
        request.setTitle("New title");

        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                TaskNotFoundException.class,
                () -> service.patchTask(99L, request)
        );

        verify(repository, never()).flush();
    }

    @Test
    void throwsNotFoundWhenUpdatingTaskThatDoesNotExist() {
        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("New title");

        when(repository.findById(99L)).thenReturn(Optional.empty());

        TaskNotFoundException exception = assertThrows(
                TaskNotFoundException.class,
                () -> service.updateTask(99L, request)
        );

        assertEquals("Unable to update! Task 99 doesn't exist", exception.getMessage());
        verify(repository, never()).flush();
    }

    @Test
    void deletesExistingTask() {
        when(repository.existsById(7L)).thenReturn(true);

        service.deleteTask(7L);

        verify(repository).existsById(7L);
        verify(repository).deleteById(7L);
    }

    @Test
    void throwsNotFoundWhenDeletingMissingTask() {
        when(repository.existsById(7L)).thenReturn(false);

        TaskNotFoundException exception = assertThrows(
                TaskNotFoundException.class,
                () -> service.deleteTask(7L)
        );

        assertEquals("Unable to delete! Task 7 doesn't exist", exception.getMessage());
        verify(repository, never()).deleteById(7L);
    }
}
