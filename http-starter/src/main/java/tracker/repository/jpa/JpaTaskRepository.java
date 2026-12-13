package tracker.repository.jpa;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tracker.model.Task;
import tracker.model.TaskStatus;

public interface JpaTaskRepository
        extends JpaRepository<Task, String> {

    @EntityGraph(attributePaths = "project")
    @Query("""
            SELECT t FROM Task t
            WHERE (:projectId IS NULL OR t.project.id = :projectId)
              AND (:status IS NULL OR t.status = :status)
              AND (:taskType IS NULL OR TYPE(t) = :taskType)
            """)
    List<Task> searchTasks(
            @Param("projectId") String projectId,
            @Param("status") TaskStatus status,
            @Param("taskType") Class<? extends Task> taskType
    );

    @EntityGraph(attributePaths = "project")
    @Query("SELECT t FROM Task t WHERE t.id = :taskId")
    Optional<Task> findByIdWithProject(
            @Param("taskId") String taskId
    );
}