package tracker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import tracker.exception.TrackerNotFoundException;
import tracker.model.Project;
import tracker.model.Task;
import tracker.repository.jpa.JpaProjectRepository;
import tracker.repository.jpa.JpaTaskRepository;
import tracker.service.TrackerService;

@SpringBootTest
class TrackerIntegrationTest {

    @Autowired
    private TrackerService service;

    @Autowired
    private JpaProjectRepository projectRepository;

    @Autowired
    private JpaTaskRepository taskRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldPersistProjectAndTaskWithRelationship() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            Project project = service.createProject("Интеграционный проект");

            Task task = service.createTask(
                    "Интеграционная задача",
                    project.getId(),
                    "BugTask",
                    "HIGH",
                    null,
                    "Описание для проверки PostgreSQL"
            );

            entityManager.flush();
            entityManager.clear();

            Task loadedTask = taskRepository
                    .findByIdWithProject(task.getId())
                    .orElseThrow();

            assertNotNull(loadedTask);
            assertEquals(task.getId(), loadedTask.getId());
            assertEquals(
                    "Описание для проверки PostgreSQL",
                    loadedTask.getDescription()
            );
            assertEquals(project.getId(), loadedTask.getProject().getId());

            Project loadedProject = projectRepository
                    .findByIdWithTasks(project.getId())
                    .orElseThrow();

            assertEquals(1, loadedProject.getTasks().size());
            assertEquals(1, loadedProject.getOpenTasksCount());
        });
    }

    @Test
    void shouldNotCreateTaskForNonexistentProject() {
        long tasksBefore = taskRepository.count();

        assertThrows(
                TrackerNotFoundException.class,
                () -> service.createTask(
                        "Задача без проекта",
                        "missing-project",
                        "BugTask",
                        "HIGH",
                        null,
                        "Описание"
                )
        );

        assertEquals(tasksBefore, taskRepository.count());
    }

    @Test
    void shouldNotChangeProjectWhenTaskCreationFails() {
        Project project = service.createProject("Проект для проверки");

        long tasksBefore = taskRepository.count();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createTask(
                        "Некорректная задача",
                        project.getId(),
                        "UnknownTask",
                        null,
                        null,
                        null
                )
        );

        Project unchangedProject = projectRepository
                .findById(project.getId())
                .orElseThrow();

        assertEquals(0, unchangedProject.getOpenTasksCount());
        assertEquals(tasksBefore, taskRepository.count());
    }

    @Test
    void shouldRollbackTaskTransferWhenTransactionFails() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        // Создаём проекты и задачу. Эта транзакция успешно завершится.
        String[] ids = transaction.execute(status -> {
            Project source = service.createProject("Исходный проект");
            Project target = service.createProject("Целевой проект");

            Task task = service.createTask(
                    "Задача для переноса",
                    source.getId(),
                    "BugTask",
                    "HIGH",
                    null,
                    "Проверка отката транзакции"
            );

            return new String[]{
                    source.getId(),
                    target.getId(),
                    task.getId()
            };
        });

        assertNotNull(ids);

        String sourceProjectId = ids[0];
        String targetProjectId = ids[1];
        String taskId = ids[2];

        // Выполняем перенос, а затем искусственно вызываем ошибку.
        // Вся транзакция должна откатиться.
        assertThrows(
                IllegalStateException.class,
                () -> transaction.executeWithoutResult(status -> {
                    service.moveTask(taskId, targetProjectId);

                    throw new IllegalStateException(
                            "Принудительная ошибка для проверки отката"
                    );
                })
        );

        // Проверяем состояние базы в новой транзакции после отката.
        transaction.executeWithoutResult(status -> {
            Project source = projectRepository
                    .findById(sourceProjectId)
                    .orElseThrow();

            Project target = projectRepository
                    .findById(targetProjectId)
                    .orElseThrow();

            Task task = taskRepository
                    .findByIdWithProject(taskId)
                    .orElseThrow();

            assertEquals(sourceProjectId, task.getProject().getId());
            assertEquals(1, source.getOpenTasksCount());
            assertEquals(0, target.getOpenTasksCount());
        });
    }
}
