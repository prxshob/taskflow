
package com.prashobh.taskflow.repository;

import com.prashobh.taskflow.model.Task;
import com.prashobh.taskflow.model.TaskPriority;
import com.prashobh.taskflow.model.TaskStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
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

        Optional<Task> result = repository.findByTitle("Learn Spring Boot JPA");

        assertTrue(result.isPresent());

        Task retrieved = result.orElseThrow();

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
    void findByTitleReturnsEmptyWhenTitleDoesNotExist() {
        assertTrue(repository.findByTitle("This task does not exist").isEmpty());
    }
}
