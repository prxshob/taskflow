
package com.prashobh.taskflow.repository;

import com.prashobh.taskflow.model.Task;
import com.prashobh.taskflow.model.TaskPriority;
import com.prashobh.taskflow.model.TaskStatus;
import com.prashobh.taskflow.specification.TaskSpecification;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskRepositoryTest {

    @Autowired
    private TaskRepository repository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void savesAndRetrievesTaskWithAllFields() {
        Task task = new Task();
        task.setTitle("Learn Spring Boot JPA");
        task.setDescription("Understand persistence and repositories");
        task.setStatus(TaskStatus.IN_PROGRESS);
        task.setPriority(TaskPriority.HIGH);
        task.setDueDate(LocalDate.of(2026, 12, 20));

        Task savedTask = repository.saveAndFlush(task);
        Long savedId = savedTask.getId();

        assertNotNull(savedId);

        // Force the following lookup to read from the database.
        entityManager.clear();

        Task retrieved = repository.findById(savedId).orElseThrow();

        assertEquals(savedId, retrieved.getId());
        assertEquals("Learn Spring Boot JPA", retrieved.getTitle());
        assertEquals("Understand persistence and repositories", retrieved.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, retrieved.getStatus());
        assertEquals(TaskPriority.HIGH, retrieved.getPriority());
        assertEquals(LocalDate.of(2026, 12, 20), retrieved.getDueDate());
        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    @Test
    void persistsDefaultStatusAndPriorityWhenNotSpecified() {
        Task task = new Task();
        task.setTitle("Task with defaults");

        Task savedTask = repository.saveAndFlush(task);
        Long savedId = savedTask.getId();

        entityManager.clear();

        Task retrieved = repository.findById(savedId).orElseThrow();

        assertEquals(TaskStatus.TODO, retrieved.getStatus());
        assertEquals(TaskPriority.NONE, retrieved.getPriority());
        assertNull(retrieved.getDescription());
        assertNull(retrieved.getDueDate());
    }

    @Test
    void persistsNullDescriptionAndDueDate() {
        Task task = new Task();
        task.setTitle("Task without optional fields");
        task.setDescription(null);
        task.setDueDate(null);

        Task savedTask = repository.saveAndFlush(task);
        Long savedId = savedTask.getId();

        entityManager.clear();

        Task retrieved = repository.findById(savedId).orElseThrow();

        assertNull(retrieved.getDescription());
        assertNull(retrieved.getDueDate());
    }

    @Test
    void updatesExistingTaskAndPersistsChanges() {
        Task task = new Task();
        task.setTitle("Original title");
        task.setDescription("Original description");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);

        Task savedTask = repository.saveAndFlush(task);
        Long savedId = savedTask.getId();

        entityManager.clear();

        Task retrieved = repository.findById(savedId).orElseThrow();
        retrieved.setTitle("Updated title");
        retrieved.setDescription("Updated description");
        retrieved.setStatus(TaskStatus.COMPLETED);
        retrieved.setPriority(TaskPriority.HIGH);
        retrieved.setDueDate(LocalDate.of(2027, 1, 10));

        repository.flush();
        entityManager.clear();

        Task updated = repository.findById(savedId).orElseThrow();

        assertEquals("Updated title", updated.getTitle());
        assertEquals("Updated description", updated.getDescription());
        assertEquals(TaskStatus.COMPLETED, updated.getStatus());
        assertEquals(TaskPriority.HIGH, updated.getPriority());
        assertEquals(LocalDate.of(2027, 1, 10), updated.getDueDate());
        assertNotNull(updated.getCreatedAt());
        assertNotNull(updated.getUpdatedAt());
    }


    @Test
    void deletesTask() {
        Task task = new Task();
        task.setTitle("Task to delete");

        Task savedTask = repository.saveAndFlush(task);
        Long savedId = savedTask.getId();

        repository.deleteById(savedId);
        repository.flush();
        entityManager.clear();

        assertFalse(repository.findById(savedId).isPresent());
    }

    @Test
    void allowsMultipleTasksWithTheSameTitle() {
        long initialCount = repository.count();

        Task first = new Task("Buy groceries");
        Task second = new Task("Buy groceries");

        Task savedFirst = repository.saveAndFlush(first);
        Task savedSecond = repository.saveAndFlush(second);

        assertNotNull(savedFirst.getId());
        assertNotNull(savedSecond.getId());
        assertNotEquals(savedFirst.getId(), savedSecond.getId());

        assertEquals(initialCount + 2, repository.count());
    }

    @Test
    void filtersTasksByStatus() {
        Task todoTask = new Task("Prepare documentation");
        todoTask.setStatus(TaskStatus.TODO);

        Task completedTask = new Task("Finish documentation");
        completedTask.setStatus(TaskStatus.COMPLETED);

        repository.saveAll(List.of(todoTask, completedTask));

        Page<Task> result = repository.findAll(
                TaskSpecification.withFilters(
                        TaskStatus.TODO,
                        null,
                        null
                ),
                PageRequest.of(0, 10)
        );

        assertEquals(1, result.getTotalElements());
        assertEquals("Prepare documentation", result.getContent().get(0).getTitle());
    }

    @Test
    void filtersTasksByPriority() {
        Task highPriorityTask = new Task("Fix critical bug");
        highPriorityTask.setPriority(TaskPriority.HIGH);

        Task lowPriorityTask = new Task("Update notes");
        lowPriorityTask.setPriority(TaskPriority.LOW);

        repository.saveAll(List.of(highPriorityTask, lowPriorityTask));

        Page<Task> result = repository.findAll(
                TaskSpecification.withFilters(
                        null,
                        TaskPriority.HIGH,
                        null
                ),
                PageRequest.of(0, 10)
        );

        assertEquals(1, result.getTotalElements());
        assertEquals("Fix critical bug", result.getContent().get(0).getTitle());
    }

    @Test
    void searchesTaskTitlesIgnoringCase() {
        Task task = new Task("Learn Spring Boot");
        repository.save(task);

        Page<Task> result = repository.findAll(
                TaskSpecification.withFilters(
                        null,
                        null,
                        "sPrInG"
                ),
                PageRequest.of(0, 10)
        );

        assertTrue(result.getContent().stream()
                .anyMatch(t -> t.getTitle().equals("Learn Spring Boot")));
    }

    @Test
    void combinesStatusPriorityAndSearchFilters() {
        Task matchingTask = new Task("Learn Spring Boot");
        matchingTask.setStatus(TaskStatus.IN_PROGRESS);
        matchingTask.setPriority(TaskPriority.HIGH);

        Task wrongStatus = new Task("Learn Spring Security");
        wrongStatus.setStatus(TaskStatus.COMPLETED);
        wrongStatus.setPriority(TaskPriority.HIGH);

        Task wrongPriority = new Task("Learn Spring Framework");
        wrongPriority.setStatus(TaskStatus.IN_PROGRESS);
        wrongPriority.setPriority(TaskPriority.LOW);

        repository.saveAll(List.of(
                matchingTask,
                wrongStatus,
                wrongPriority
        ));

        Page<Task> result = repository.findAll(
                TaskSpecification.withFilters(
                        TaskStatus.IN_PROGRESS,
                        TaskPriority.HIGH,
                        "spring"
                ),
                PageRequest.of(0, 10)
        );

        assertEquals(1, result.getTotalElements());
        assertEquals("Learn Spring Boot", result.getContent().get(0).getTitle());
    }

    @Test
    void returnsAllTasksWhenNoFiltersAreProvided() {
        repository.saveAll(List.of(
                new Task("Learn Java"),
                new Task("Learn Spring")
        ));

        Page<Task> result = repository.findAll(
                TaskSpecification.withFilters(null, null, null),
                PageRequest.of(0, 10)
        );

        assertEquals(2, result.getTotalElements());
    }
}
