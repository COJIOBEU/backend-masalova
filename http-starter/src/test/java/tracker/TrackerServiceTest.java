package tracker;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tracker.exception.TrackerNotFoundException;
import tracker.model.BugTask;
import tracker.model.FeatureTask;
import tracker.model.Project;
import tracker.model.Task;
import tracker.model.TaskStatus;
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
        assertEquals(0, project.getOpenTasksCount());
        assertTrue(project.isActive());
    }

    @Test
    void shouldRejectBlankProjectName() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.createProject("   ")
        );
        assertTrue(service.getProjects().isEmpty());
    }

    @Test
    void shouldCreateTaskAndIncrementProjectCounter() {
        Project project = service.createProject("Project");

        Task task = service.createTask(
                "Fix bug", project.getId(), "BugTask", "High", null
        );

        assertNotNull(task);
        assertEquals("Fix bug", task.getTitle());
        assertEquals(project.getId(), task.getProjectId());
        assertEquals("BugTask", task.getType());
        assertEquals(1, project.getOpenTasksCount());
    }

    @Test
    void shouldNotIncrementCounterWhenTaskCreationFails() {
        Project project = service.createProject("Project");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createTask(
                        "Feature", project.getId(), "FeatureTask", null, 0
                )
        );

        assertEquals(0, project.getOpenTasksCount());
        assertTrue(service.getTasks(project.getId(), null, null).isEmpty());
    }

    @Test
    void shouldFollowFeatureTaskTransitionsAndReject() {
        Project project = service.createProject("Project");
        FeatureTask task = (FeatureTask) service.createTask(
                "Feature", project.getId(), "FeatureTask", null, 5
        );

        assertEquals(TaskStatus.OPEN, task.getStatus());
        assertEquals(1, project.getOpenTasksCount());

        service.completeTask(task.getId());
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
        assertEquals(1, project.getOpenTasksCount());

        service.completeTask(task.getId());
        assertEquals(TaskStatus.TESTING, task.getStatus());
        assertEquals(1, project.getOpenTasksCount());

        service.rejectTask(task.getId());
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
        assertEquals(1, project.getOpenTasksCount());

        service.completeTask(task.getId());
        assertEquals(TaskStatus.TESTING, task.getStatus());

        service.completeTask(task.getId());
        assertEquals(TaskStatus.DONE, task.getStatus());
        assertEquals(0, project.getOpenTasksCount());
    }

    @Test
    void shouldNotRejectFeatureTaskBeforeTesting() {
        Project project = service.createProject("Project");
        Task task = service.createTask(
                "Feature", project.getId(), "FeatureTask", null, 3
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.rejectTask(task.getId())
        );

        assertEquals(TaskStatus.OPEN, task.getStatus());
        assertEquals(1, project.getOpenTasksCount());
    }

    @Test
    void shouldNotRejectBugTask() {
        Project project = service.createProject("Project");
        Task task = service.createTask(
                "Bug", project.getId(), "BugTask", "High", null
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.rejectTask(task.getId())
        );

        assertEquals(TaskStatus.OPEN, task.getStatus());
        assertEquals(1, project.getOpenTasksCount());
    }

    @Test
    void shouldCompleteBugTaskAndDecrementCounterOnce() {
        Project project = service.createProject("Project");
        Task task = service.createTask(
                "Bug", project.getId(), "BugTask", "High", null
        );

        service.completeTask(task.getId());

        assertEquals(TaskStatus.DONE, task.getStatus());
        assertEquals(0, project.getOpenTasksCount());
        assertThrows(
                IllegalStateException.class,
                () -> service.completeTask(task.getId())
        );
        assertEquals(0, project.getOpenTasksCount());
    }

    @Test
    void shouldNotCompleteTaskWhenProjectCounterCannotBeDecremented() {
        Project project = service.createProject("Project");
        Task task = service.createTask(
                "Bug", project.getId(), "BugTask", "High", null
        );
        project.decrementOpenTasks();

        assertThrows(
                IllegalStateException.class,
                () -> service.completeTask(task.getId())
        );

        assertEquals(TaskStatus.OPEN, task.getStatus());
        assertEquals(0, project.getOpenTasksCount());
    }

    @Test
    void shouldUpdateBugTask() {
        Project project = service.createProject("Project");
        BugTask task = (BugTask) service.createTask(
                "Old title", project.getId(), "BugTask", "Low", null
        );

        service.updateTask(task.getId(), "New title", "Critical", null);

        assertEquals("New title", task.getTitle());
        assertEquals("Critical", task.getSeverity());
        assertEquals(1, project.getOpenTasksCount());
    }

    @Test
    void shouldUpdateFeatureTask() {
        Project project = service.createProject("Project");
        FeatureTask task = (FeatureTask) service.createTask(
                "Old title", project.getId(), "FeatureTask", null, 2
        );

        service.updateTask(task.getId(), "New title", null, 8);

        assertEquals("New title", task.getTitle());
        assertEquals(8, task.getStoryPoints());
        assertEquals(1, project.getOpenTasksCount());
    }

    @Test
    void shouldNotPartiallyUpdateFeatureWhenStoryPointsAreInvalid() {
        Project project = service.createProject("Project");
        FeatureTask task = (FeatureTask) service.createTask(
                "Original title", project.getId(), "FeatureTask", null, 5
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateTask(task.getId(), "Changed title", null, -1)
        );

        assertEquals("Original title", task.getTitle());
        assertEquals(5, task.getStoryPoints());
        assertEquals(1, project.getOpenTasksCount());
    }

    @Test
    void shouldNotPartiallyUpdateBugWhenSeverityIsInvalid() {
        Project project = service.createProject("Project");
        BugTask task = (BugTask) service.createTask(
                "Original title", project.getId(), "BugTask", "Low", null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateTask(task.getId(), "Changed title", " ", null)
        );

        assertEquals("Original title", task.getTitle());
        assertEquals("Low", task.getSeverity());
    }

    @Test
    void shouldNotUpdateTaskAfterItHasStarted() {
        Project project = service.createProject("Project");
        FeatureTask task = (FeatureTask) service.createTask(
                "Original title", project.getId(), "FeatureTask", null, 5
        );
        service.completeTask(task.getId());

        assertThrows(
                IllegalStateException.class,
                () -> service.updateTask(task.getId(), "Changed title", null, 8)
        );

        assertEquals("Original title", task.getTitle());
        assertEquals(5, task.getStoryPoints());
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
    }

    @Test
    void shouldDeleteOpenTaskAndDecrementCounter() {
        Project project = service.createProject("Project");
        Task task = service.createTask(
                "Task", project.getId(), "BugTask", "Low", null
        );

        service.deleteTask(task.getId());

        assertEquals(0, project.getOpenTasksCount());
        assertThrows(
                TrackerNotFoundException.class,
                () -> service.getTask(task.getId())
        );
    }

    @Test
    void shouldNotDeleteCompletedTask() {
        Project project = service.createProject("Project");
        Task task = service.createTask(
                "Task", project.getId(), "BugTask", "Low", null
        );
        service.completeTask(task.getId());

        assertThrows(
                IllegalStateException.class,
                () -> service.deleteTask(task.getId())
        );

        assertNotNull(service.getTask(task.getId()));
        assertEquals(0, project.getOpenTasksCount());
    }

    @Test
    void shouldNotDeleteProjectWithOpenTasks() {
        Project project = service.createProject("Project");
        Task task = service.createTask(
                "Task", project.getId(), "BugTask", "Low", null
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.deleteProject(project.getId())
        );

        assertNotNull(service.getProject(project.getId()));
        assertNotNull(service.getTask(task.getId()));
        assertEquals(1, project.getOpenTasksCount());
    }

    @Test
    void shouldDeleteCompletedTasksWhenTheirProjectIsDeleted() {
        Project project = service.createProject("Project");
        Task task = service.createTask(
                "Task", project.getId(), "BugTask", "Low", null
        );
        service.completeTask(task.getId());

        assertEquals(0, project.getOpenTasksCount());

        service.deleteProject(project.getId());

        assertThrows(
                TrackerNotFoundException.class,
                () -> service.getProject(project.getId())
        );
        assertThrows(
                TrackerNotFoundException.class,
                () -> service.getTask(task.getId())
        );
        assertTrue(service.getTasks(null, null, null).isEmpty());
    }

    @Test
    void shouldThrowNotFoundForMissingTask() {
        assertThrows(
                TrackerNotFoundException.class,
                () -> service.completeTask("missing-task")
        );
    }

    @Test
    void shouldFilterTasksByProject() {
        Project first = service.createProject("First");
        Project second = service.createProject("Second");

        service.createTask("One", first.getId(), "BugTask", "Low", null);
        service.createTask("Two", second.getId(), "FeatureTask", null, 3);
        service.createTask("Three", first.getId(), "BugTask", "High", null);

        List<Task> filtered = service.getTasks(first.getId(), null, null);

        assertEquals(2, filtered.size());
        assertTrue(filtered.stream().allMatch(
                task -> first.getId().equals(task.getProjectId())
        ));
    }

    @Test
    void shouldRejectUnknownStatusFilter() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getTasks(null, null, "UNKNOWN")
        );
    }
}
