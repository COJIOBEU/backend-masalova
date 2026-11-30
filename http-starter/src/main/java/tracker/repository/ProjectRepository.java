package tracker.repository;

import tracker.model.Project;
import java.util.List;
import java.util.Optional;

public interface  ProjectRepository {
    
    void save(Project project);

    Optional<Project> findById(String id);

    List<Project> findAll();

    void deleteById(String id);
}
