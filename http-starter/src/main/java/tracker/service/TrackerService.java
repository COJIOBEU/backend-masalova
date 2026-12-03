
package tracker.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import tracker.exception.TrackerNotFoundException;
import tracker.model.BugTask;
import tracker.model.FeatureTask;
import tracker.model.Project;
import tracker.model.Rejectable;
import tracker.model.Task;
import tracker.model.TaskStatus;
import tracker.repository.ProjectRepository;
import tracker.repository.TaskRepository;

@Service
public class TrackerService {
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    public TrackerService(
            ProjectRepository projectRepository,
            TaskRepository taskRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    public Project createProject(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Название проекта не может быть пустым"
            );
        }

        Project project = new Project(name);
        projectRepository.save(project);
        return project;
    }

    public Project getProject(String projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new TrackerNotFoundException(
                        "Проект не найден: %s".formatted(projectId)
                ));
    }

    public List<Project> getProjects() {
        return projectRepository.findAll();
    }

    public Project updateProject(String projectId, String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException(
                    "Название проекта не может быть пустым"
            );
        }

        Project project = getProject(projectId);
        project.setName(newName);

        projectRepository.save(project);
        return project;
    }

    public void deleteProject(String projectId) {
        Project project = getProject(projectId);

        // Check the actual tasks as well as the counter. This protects the
        // project/task relationship even if the counter was inconsistent.
        List<Task> projectTasks = taskRepository.findAll().stream()
                .filter(task -> projectId.equals(task.getProjectId()))
                .toList();

        if (projectTasks.stream().anyMatch(
                task -> task.getStatus() != TaskStatus.DONE)) {
            throw new IllegalStateException(
                    "Нельзя удалить проект с открытыми задачами"
            );
        }

        project.validateCanBeDeleted();

        // Completed tasks are removed together with the project so that
        // no task is left referencing a project that no longer exists.
        for (Task task : projectTasks) {
            taskRepository.deleteById(task.getId());
        }

        projectRepository.deleteById(projectId);
    }

    public Task createTask(
            String title,
            String projectId,
            String type,
            String severity,
            Integer storyPoints) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Название задачи не может быть пустым"
            );
        }

        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException(
                    "Тип задачи не может быть пустым"
            );
        }

        Project project = getProject(projectId);

        if (!project.isActive()) {
            throw new IllegalStateException(
                    "Нельзя создать задачу в неактивном проекте"
            );
        }

        Task task;

        switch (type) {
            case "BugTask":
                if (severity == null || severity.isBlank()) {
                    throw new IllegalArgumentException(
                            "Для бага нужно указать severity"
                    );
                }
                task = new BugTask(title, projectId, severity);
                break;

            case "FeatureTask":
                if (storyPoints == null || storyPoints <= 0) {
                    throw new IllegalArgumentException(
                            "Для фичи нужно указать storyPoints > 0"
                    );
                }
                task = new FeatureTask(title, projectId, storyPoints);
                break;

            default:
                throw new IllegalArgumentException(
                        "Неизвестный тип задачи: %s".formatted(type)
                );
        }

        taskRepository.save(task);
        project.incrementOpenTasks();
        projectRepository.save(project);

        return task;
    }

    public Task getTask(String taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new TrackerNotFoundException(
                        "Задача не найдена: %s".formatted(taskId)
                ));
    }

    public List<Task> getTasks(
            String projectId,
            String type,
            String status) {

        if (status != null) {
            try {
                TaskStatus.valueOf(status);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                        "Неизвестный статус задачи: %s".formatted(status)
                );
            }
        }
        List<Task> result = new ArrayList<>();

        for (Task task : taskRepository.findAll()) {
            if (projectId != null
                    && !projectId.equals(task.getProjectId())) {
                continue;
            }

            if (type != null && !type.equals(task.getType())) {
                continue;
            }

            if (status != null
                    && !status.equals(task.getStatus().name())) {
                continue;
            }

            result.add(task);
        }

        return result;
    }

    public Task rejectTask(String taskId) {
        Task task = getTask(taskId);

        if (!(task instanceof Rejectable)) {
            throw new IllegalStateException(
                    "Этот тип задачи не поддерживает возврат на доработку"
            );
        }

        ((Rejectable) task).rejectTask();
        taskRepository.save(task);

        return task;
    }

    public Task updateTask(
            String taskId,
            String title,
            String severity,
            Integer storyPoints) {

        Task task = getTask(taskId);

        if (task.getStatus() != TaskStatus.OPEN) {
            throw new IllegalStateException(
                    "Можно изменять только задачи со статусом OPEN"
            );
        }

        // Validate every supplied value before changing the task.
        // This keeps the operation atomic if one of the values is invalid.
        if (title != null && title.isBlank()) {
            throw new IllegalArgumentException(
                    "Название задачи не может быть пустым"
            );
        }

        if (task instanceof BugTask) {
            if (storyPoints != null) {
                throw new IllegalArgumentException(
                        "Для BugTask нельзя изменять storyPoints"
                );
            }
            if (severity != null && severity.isBlank()) {
                throw new IllegalArgumentException(
                        "Для бага нужно указать severity"
                );
            }
        } else if (task instanceof FeatureTask) {
            if (severity != null) {
                throw new IllegalArgumentException(
                        "Для FeatureTask нельзя изменять severity"
                );
            }
            if (storyPoints != null && storyPoints <= 0) {
                throw new IllegalArgumentException(
                        "Для фичи нужно указать storyPoints > 0"
                );
            }
        } else {
            throw new IllegalArgumentException(
                    "Неизвестный тип задачи"
            );
        }

        // All validation has passed; mutations can now be applied.
        if (title != null) {
            task.setTitle(title);
        }

        if (task instanceof BugTask bugTask && severity != null) {
            bugTask.setSeverity(severity);
        }

        if (task instanceof FeatureTask featureTask && storyPoints != null) {
            featureTask.setStoryPoints(storyPoints);
        }

        taskRepository.save(task);
        return task;
    }

    public Task completeTask(String taskId) {
        Task task = getTask(taskId);

        if (task.getStatus() == TaskStatus.DONE) {
            throw new IllegalStateException("Задача уже завершена");
        }

        Project project = getProject(task.getProjectId());

        boolean willBecomeDone = task instanceof BugTask
                || (task instanceof FeatureTask
                && task.getStatus() == TaskStatus.TESTING);

        if (willBecomeDone && project.getOpenTasksCount() <= 0) {
            throw new IllegalStateException(
                    "Счётчик открытых задач проекта уже равен нулю"
            );
        }

        task.onComplete();

        if (task.getStatus() == TaskStatus.DONE) {
            project.decrementOpenTasks();
            projectRepository.save(project);
        }

        taskRepository.save(task);
        return task;
    }

    public void deleteTask(String taskId) {
        Task task = getTask(taskId);

        if (task.getStatus() == TaskStatus.DONE) {
            throw new IllegalStateException(
                    "Нельзя удалить завершённую задачу"
            );
        }

        Project project = getProject(task.getProjectId());
        project.decrementOpenTasks();
        projectRepository.save(project);

        taskRepository.deleteById(taskId);
    }
}
