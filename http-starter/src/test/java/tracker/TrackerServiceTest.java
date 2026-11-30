
package tracker;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tracker.exception.TrackerNotFoundException;
import tracker.model.Project;
import tracker.model.Task;
import tracker.repository.impl.InMemoryProjectRepository;
import tracker.repository.impl.InMemoryTaskRepository;
import tracker.service.TrackerService;

class TrackerServiceTest {

    private TrackerService service;

    @BeforeEach
    void setUp() {
        service = new TrackerService(
                new InMemoryProjectRepository(),
                new InMemoryTaskRepository()
        );
    }

    @Test
    void shouldCreateProjectSuccessfully() {
        Project project = service.createProject("Test Project");

        assertNotNull(project);
        assertEquals("Test Project", project.getName());
        assertNotNull(project.getId());
    }

    @Test
    void shouldThrowExceptionWhenProjectNameIsEmpty() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.createProject("   ")
        );
    }

    @Test
    void shouldCreateTaskSuccessfully() {
        Project project = service.createProject("Project for Task");

        Task task = service.createTask(
                "Fix bug",
                project.getId(),
                "BugTask",
                "High",
                5
        );

        assertNotNull(task);
        assertEquals("Fix bug", task.getTitle());
        assertEquals(project.getId(), task.getProjectId());
        assertEquals("BugTask", task.getType());
    }

    @Test
    void shouldThrowExceptionWhenCompletingNonExistentTask() {
        assertThrows(
                TrackerNotFoundException.class,
                () -> service.completeTask("fake-id-123")
        );
    }

    @Test
    void shouldReturnTasksFilteredByProjectId() {
        Project project1 = service.createProject("Project 1");
        Project project2 = service.createProject("Project 2");

        service.createTask(
                "Task 1",
                project1.getId(),
                "BugTask",
                "Low",
                null
        );

        service.createTask(
                "Task 2",
                project2.getId(),
                "FeatureTask",
                null,
                3
        );

        service.createTask(
                "Task 3",
                project1.getId(),
                "BugTask",
                "High",
                null
        );

        List<Task> tasksForProject1 =
                service.getTasks(project1.getId(), null, null);

        assertEquals(2, tasksForProject1.size());

        for (Task task : tasksForProject1) {
            assertEquals(project1.getId(), task.getProjectId());
        }
    }

    @Test
    void shouldThrowExceptionWhenFilteringByUnknownStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getTasks(null, null, "UNKNOWN")
        );
    }
}
