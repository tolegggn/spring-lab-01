package kz.iitu.testinglab;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TaskService {
    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Task create(String title) {
        return repository.save(new Task(title.strip()));
    }

    public Task find(long id) {
        return repository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }

    public List<Task> list() {
        return repository.findAll(Sort.by("id"));
    }

    @Transactional
    public Task setCompletion(long id, boolean completed) {
        Task task = find(id);
        if (task.isCompleted() == completed) {
            return task;
        }
        task.setCompleted(completed);
        return repository.save(task);
    }

    @Transactional
    public void delete(long id) {
        if (repository.deleteMatchingId(id) == 0) {
            throw new TaskNotFoundException(id);
        }
    }
}
