
package tracker;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import tracker.exception.TrackerNotFoundException;
import tracker.model.BugTask;
import tracker.model.FeatureTask;
import tracker.model.Project;
import tracker.model.Task;
import tracker.model.TaskStatus;
import tracker.repository.jpa.JpaProjectRepository;
import tracker.repository.jpa.JpaTaskRepository;
import tracker.service.TrackerService;

@ExtendWith(MockitoExtension.class)
class TrackerServiceTest {

    @Mock
    private JpaProjectRepository projectRepository;

    @Mock
    private JpaTaskRepository taskRepository;

    @InjectMocks
    private TrackerService service;

    private Project project;

    @BeforeEach
    void setUp() {
        project = new Project("Тестовый проект");
    }

    private void givenProjectExists() {
        when(projectRepository.findById(project.getId()))
                .thenReturn(Optional.of(project));
    }

    // Создание проектов

    @Test
    void shouldCreateProject() {
        Project created = service.createProject("Новый проект");

        assertNotNull(created.getId());
        assertEquals("Новый проект", created.getName());

        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void shouldRejectProjectWithBlankName() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.createProject(" ")
        );

        verify(projectRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenProjectDoesNotExist() {
        when(projectRepository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThrows(
                TrackerNotFoundException.class,
                () -> service.getProject("missing")
        );
    }

    // Создание задач

    @Test
    void shouldCreateBugTaskAndIncrementProjectCounter() {
        givenProjectExists();

        Task task = service.createTask(
                "Исправить ошибку",
                project.getId(),
                "BugTask",
                "HIGH",
                null,
                "Описание ошибки"
        );

        assertInstanceOf(BugTask.class, task);
        assertEquals("Описание ошибки", task.getDescription());
        assertEquals(1, project.getOpenTasksCount());

        verify(taskRepository).save(task);
        verify(projectRepository).save(project);
    }

    @Test
    void shouldCreateFeatureTask() {
        givenProjectExists();

        Task task = service.createTask(
                "Добавить функцию",
                project.getId(),
                "FeatureTask",
                null,
                5,
                "Описание функции"
        );

        assertInstanceOf(FeatureTask.class, task);
        assertEquals("Описание функции", task.getDescription());
        assertEquals(1, project.getOpenTasksCount());

        verify(taskRepository).save(task);
    }

    @Test
    void shouldRejectBugWithoutSeverity() {
        givenProjectExists();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createTask(
                        "Ошибка",
                        project.getId(),
                        "BugTask",
                        null,
                        null,
                        null
                )
        );

        verify(taskRepository, never()).save(any());
    }

    @Test
    void shouldRejectFeatureWithoutStoryPoints() {
        givenProjectExists();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createTask(
                        "Функция",
                        project.getId(),
                        "FeatureTask",
                        null,
                        null,
                        null
                )
        );

        verify(taskRepository, never()).save(any());
    }

    @Test
    void shouldNotCreateTaskInInactiveProject() {
        project.setActive(false);
        givenProjectExists();

        assertThrows(
                IllegalStateException.class,
                () -> service.createTask(
                        "Ошибка",
                        project.getId(),
                        "BugTask",
                        "HIGH",
                        null,
                        null
                )
        );

        verify(taskRepository, never()).save(any());
    }

    @Test
    void shouldRejectUnknownTaskType() {
        givenProjectExists();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createTask(
                        "Неизвестная задача",
                        project.getId(),
                        "UnknownTask",
                        null,
                        null,
                        null
                )
        );

        assertEquals(0, project.getOpenTasksCount());
        verify(taskRepository, never()).save(any());
    }

    // Обновление задач

    @Test
    void shouldUpdateTaskDescription() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        service.updateTask(
                task.getId(),
                null,
                null,
                null,
                "Новое описание"
        );

        assertEquals("Новое описание", task.getDescription());

        verify(taskRepository).save(task);
    }

    @Test
    void shouldPreserveDescriptionWhenUpdateDoesNotContainIt() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");
        task.setDescription("Старое описание");

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        service.updateTask(
                task.getId(),
                null,
                null,
                null,
                null
        );

        assertEquals("Старое описание", task.getDescription());
    }

    @Test
    void shouldNotUpdateCompletedTask() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");
        task.onComplete();

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        assertThrows(
                IllegalStateException.class,
                () -> service.updateTask(
                        task.getId(),
                        "Новое название",
                        null,
                        null,
                        "Новое описание"
                )
        );

        assertEquals("Ошибка", task.getTitle());
        assertEquals("", task.getDescription());

        verify(taskRepository, never()).save(task);
    }

    // Завершение задач

    @Test
    void shouldCompleteBugTaskAndDecrementProjectCounter() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");
        project.incrementOpenTasks();

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        service.completeTask(task.getId());

        assertEquals(TaskStatus.DONE, task.getStatus());
        assertEquals(0, project.getOpenTasksCount());

        verify(taskRepository).save(task);
        verify(projectRepository).save(project);
    }

    @Test
    void shouldCompleteFeatureTaskThroughAllStatuses() {
        FeatureTask task = new FeatureTask("Новая функция", project, 5);
        project.incrementOpenTasks();

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        service.completeTask(task.getId());
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());

        service.completeTask(task.getId());
        assertEquals(TaskStatus.TESTING, task.getStatus());

        service.completeTask(task.getId());
        assertEquals(TaskStatus.DONE, task.getStatus());

        assertEquals(0, project.getOpenTasksCount());

        verify(taskRepository, times(3)).save(task);
        verify(projectRepository).save(project);
    }

    // Удаление задач

    @Test
    void shouldDeleteOpenTaskAndDecrementProjectCounter() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");
        project.incrementOpenTasks();

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        service.deleteTask(task.getId());

        assertEquals(0, project.getOpenTasksCount());

        verify(taskRepository).delete(task);
        verify(projectRepository).save(project);
    }

    @Test
    void shouldNotDeleteCompletedTask() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");
        task.onComplete();

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        assertThrows(
                IllegalStateException.class,
                () -> service.deleteTask(task.getId())
        );

        verify(taskRepository, never()).delete(any());
    }

    // Удаление проектов

    @Test
    void shouldNotDeleteProjectWithOpenTasks() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");
        project.incrementOpenTasks();

        givenProjectExists();

        assertThrows(
                IllegalStateException.class,
                () -> service.deleteProject(project.getId())
        );

        verify(projectRepository, never()).delete(any(Project.class));
        verify(taskRepository, never()).deleteAll(anyList());
    }

    @Test
    void shouldDeleteProjectWithCompletedTasks() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");
        task.onComplete();

        givenProjectExists();

        service.deleteProject(project.getId());

        verify(taskRepository).deleteAll(project.getTasks());
        verify(projectRepository).delete(project);
    }

    // Перенос задач между проектами

    @Test
    void shouldMoveTaskBetweenProjectsAndUpdateCounters() {
        Project targetProject = new Project("Целевой проект");

        BugTask task = new BugTask("Ошибка", project, "HIGH");
        project.incrementOpenTasks();

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        when(projectRepository.findById(targetProject.getId()))
                .thenReturn(Optional.of(targetProject));

        service.moveTask(task.getId(), targetProject.getId());

        assertEquals(targetProject, task.getProject());
        assertEquals(0, project.getOpenTasksCount());
        assertEquals(1, targetProject.getOpenTasksCount());

        verify(projectRepository).save(project);
        verify(projectRepository).save(targetProject);
        verify(taskRepository).save(task);
    }

    @Test
    void shouldNotMoveTaskToInactiveProject() {
        Project targetProject = new Project("Неактивный проект");
        targetProject.setActive(false);

        BugTask task = new BugTask("Ошибка", project, "HIGH");
        project.incrementOpenTasks();

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        when(projectRepository.findById(targetProject.getId()))
                .thenReturn(Optional.of(targetProject));

        assertThrows(
                IllegalStateException.class,
                () -> service.moveTask(task.getId(), targetProject.getId())
        );

        assertEquals(project, task.getProject());
        assertEquals(1, project.getOpenTasksCount());
        assertEquals(0, targetProject.getOpenTasksCount());

        verify(taskRepository, never()).save(task);
    }

    @Test
    void shouldNotMoveTaskToNonexistentProject() {
        BugTask task = new BugTask("Ошибка", project, "HIGH");
        project.incrementOpenTasks();

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        when(projectRepository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThrows(
                TrackerNotFoundException.class,
                () -> service.moveTask(task.getId(), "missing")
        );

        assertEquals(project, task.getProject());
        assertEquals(1, project.getOpenTasksCount());

        verify(taskRepository, never()).save(task);
    }
}
