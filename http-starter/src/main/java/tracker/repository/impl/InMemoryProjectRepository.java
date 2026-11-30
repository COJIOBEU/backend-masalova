package tracker.repository.impl;

import org.springframework.stereotype.Repository;

import tracker.repository.ProjectRepository;
import tracker.model.Project;

import java.util.*;

@Repository 
public class InMemoryProjectRepository implements ProjectRepository{
    private final Map<String, Project> projects = new HashMap<>();

    @Override 
    public void save(Project project){
        projects.put(project.getId(), project);
    }

    @Override 
    public Optional<Project> findById(String id){
        return Optional.ofNullable(projects.get(id));
    }

    @Override
    public List<Project> findAll(){
        return new ArrayList<>(projects.values());
    }

    @Override
    public void deleteById(String id){
        projects.remove(id);
    }
}
