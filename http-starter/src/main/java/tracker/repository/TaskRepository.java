package tracker.repository;

import tracker.model.Task;

import java.util.Optional;
import java.util.List;

public interface TaskRepository {
    
    void save(Task task);

    void deleteById(String id);

    Optional<Task> findById(String id);

    List<Task> findAll();
}
