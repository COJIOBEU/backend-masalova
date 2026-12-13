package tracker.repository.jpa;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tracker.model.Project;

public interface JpaProjectRepository
        extends JpaRepository<Project, String> {

    @EntityGraph(attributePaths = "tasks")
    @Query("SELECT DISTINCT p FROM Project p")
    List<Project> findAllWithTasks();

    @EntityGraph(attributePaths = "tasks")
    @Query("SELECT p FROM Project p WHERE p.id = :projectId")
    Optional<Project> findByIdWithTasks(@Param("projectId") String projectId);
}