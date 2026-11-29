package com.prashobh.taskflow.service;

import com.prashobh.taskflow.dto.PageResponse;
import com.prashobh.taskflow.dto.TaskCreateRequest;
import com.prashobh.taskflow.dto.TaskResponse;
import com.prashobh.taskflow.dto.TaskUpdateRequest;
import com.prashobh.taskflow.exception.DuplicateTaskException;
import com.prashobh.taskflow.exception.TaskNotFoundException;
import com.prashobh.taskflow.mapper.TaskMapper;
import com.prashobh.taskflow.model.Task;
import com.prashobh.taskflow.model.TaskPriority;
import com.prashobh.taskflow.model.TaskStatus;
import com.prashobh.taskflow.repository.TaskRepository;
import com.prashobh.taskflow.specification.TaskSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

@Service
public class TaskService {
    private final TaskRepository repository;
    private final TaskMapper mapper;

    public TaskService(TaskRepository repository, TaskMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public PageResponse<TaskResponse> getTasks(
            TaskStatus status,
            TaskPriority priority,
            String search,
            Pageable pageable
    ) {
        var specification = TaskSpecification.withFilters(
                status,
                priority,
                search
        );

        Page<Task> taskPage = repository.findAll(specification, pageable);

        Page<TaskResponse> responsePage = taskPage.map(mapper::toTaskResponse);

        return new PageResponse<>(responsePage);
    }

    public TaskResponse getTask(Long id){

        return mapper.toTaskResponse(repository.findById(id).orElseThrow(
                () ->  new TaskNotFoundException(id)
        ));
    }

    @Transactional
    public TaskResponse createTask(TaskCreateRequest request){
        Task task = mapper.toTask(request);
        if(repository.findByTitle(task.getTitle()).isPresent()){
            throw new DuplicateTaskException("Task with title '"+task.getTitle()+"' already exists!");
        }
        return mapper.toTaskResponse(repository.save(task));
    }

    @Transactional
    public TaskResponse updateTask(Long id, TaskUpdateRequest request){

        Task existingTask = repository.findById(id).orElseThrow(
                () ->  new TaskNotFoundException(id,"Unable to update!")
        );

        var taskWithTitle = repository.findByTitle(request.getTitle());

        if (taskWithTitle.isPresent() && !taskWithTitle.get().getId().equals(id)) {
            throw new DuplicateTaskException("Task with title '"+request.getTitle()+"' already exists!");
        }

        mapper.updateTask(request,existingTask);

        repository.flush();
        return mapper.toTaskResponse(existingTask);
    }


    @Transactional
    public void deleteTask(Long id){
        if(!repository.existsById(id)){
            throw new TaskNotFoundException(id,"Unable to delete!");
        }
        repository.deleteById(id);
    }
}
