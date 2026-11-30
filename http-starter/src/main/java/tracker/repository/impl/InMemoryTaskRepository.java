package tracker.repository.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import tracker.model.Task;
import tracker.repository.TaskRepository;

@Repository 
public class InMemoryTaskRepository implements TaskRepository{
    private final Map<String, Task> tasks = new HashMap<>();
    
    @Override 
    public void save(Task task){
        tasks.put(task.getId(), task);
    }

    @Override 
    public void deleteById(String id){
        tasks.remove(id);
    }

    @Override 
    public Optional<Task> findById(String id){
        return Optional.ofNullable(tasks.get(id));
    }

    @Override 
    public List<Task> findAll(){
        return new ArrayList<>(tasks.values());
    }
}
