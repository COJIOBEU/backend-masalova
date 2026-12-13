
package tracker.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tracker.controller.ProjectInfoResponse;
import tracker.controller.ProjectResponse;
import tracker.controller.TaskInfoResponse;
import tracker.controller.TaskResponse;
import tracker.exception.TrackerNotFoundException;
import tracker.model.BugTask;
import tracker.model.FeatureTask;
import tracker.model.Project;
import tracker.model.Rejectable;
import tracker.model.Task;
import tracker.model.TaskStatus;
import tracker.repository.jpa.JpaProjectRepository;
import tracker.repository.jpa.JpaTaskRepository;

@Service
@Transactional
public class TrackerService {
    private final JpaProjectRepository projectRepository;
    private final JpaTaskRepository taskRepository;

    public TrackerService(
            JpaProjectRepository projectRepository,
            JpaTaskRepository taskRepository) {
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

    @Transactional(readOnly = true)
    public Project getProject(String projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new TrackerNotFoundException(
                        "Проект не найден: %s".formatted(projectId)
                ));
    }

    @Transactional(readOnly = true)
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

        project.validateCanBeDeleted();
        taskRepository.deleteAll(project.getTasks());
        projectRepository.delete(project);
    }

    public Task createTask(
            String title,
            String projectId,
            String type,
            String severity,
            Integer storyPoints,
            String description) {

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
                task = new BugTask(title, project, severity);
                break;

            case "FeatureTask":
                if (storyPoints == null || storyPoints <= 0) {
                    throw new IllegalArgumentException(
                            "Для фичи нужно указать storyPoints > 0"
                    );
                }
                task = new FeatureTask(title, project, storyPoints);
                break;

            default:
                throw new IllegalArgumentException(
                        "Неизвестный тип задачи: %s".formatted(type)
                );
        }

        task.setDescription(description);
        taskRepository.save(task);
        project.incrementOpenTasks();
        projectRepository.save(project);

        return task;
    }

    @Transactional(readOnly = true)
    public Task getTask(String taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new TrackerNotFoundException(
                        "Задача не найдена: %s".formatted(taskId)
                ));
    }

    @Transactional(readOnly = true)
    public List<Task> getTasks(
            String projectId,
            String type,
            String status) {

        TaskStatus taskStatus = null;

        if (status != null) {
            try {
                taskStatus = TaskStatus.valueOf(status);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                        "Неизвестный статус задачи: %s".formatted(status)
                );
            }
        }

        Class<? extends Task> taskType = null;

        if (type != null) {
            taskType = switch (type) {
                case "BugTask" -> BugTask.class;
                case "FeatureTask" -> FeatureTask.class;
                default -> throw new IllegalArgumentException(
                        "Неизвестный тип задачи: %s".formatted(type)
                );
            };
        }

        return taskRepository.searchTasks(
                projectId,
                taskStatus,
                taskType
        );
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
            Integer storyPoints,
            String description) {

        Task task = getTask(taskId);

        if (task.getStatus() != TaskStatus.OPEN) {
            throw new IllegalStateException(
                    "Можно изменять только задачи со статусом OPEN"
            );
        }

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

        if (title != null) {
            task.setTitle(title);
        }

        if (task instanceof BugTask bugTask && severity != null) {
            bugTask.setSeverity(severity);
        }

        if (task instanceof FeatureTask featureTask && storyPoints != null) {
            featureTask.setStoryPoints(storyPoints);
        }

        if (description != null) {
            task.setDescription(description);
        }
        taskRepository.save(task);
        return task;
    }

    public Task moveTask(String taskId, String targetProjectId) {
        Task task = getTask(taskId);

        if (task.getStatus() == TaskStatus.DONE) {
            throw new IllegalStateException(
                    "Нельзя переносить завершённую задачу"
            );
        }

        Project sourceProject = task.getProject();
        Project targetProject = getProject(targetProjectId);

        if (sourceProject.getId().equals(targetProject.getId())) {
            throw new IllegalArgumentException(
                    "Задача уже находится в этом проекте"
            );
        }

        if (!targetProject.isActive()) {
            throw new IllegalStateException(
                    "Нельзя перенести задачу в неактивный проект"
            );
        }

        if (sourceProject.getOpenTasksCount() <= 0) {
            throw new IllegalStateException(
                    "Счётчик открытых задач исходного проекта уже равен нулю"
            );
        }

        sourceProject.decrementOpenTasks();
        targetProject.incrementOpenTasks();

        task.setProject(targetProject);

        projectRepository.save(sourceProject);
        projectRepository.save(targetProject);
        taskRepository.save(task);

        return task;
    }

    public Task completeTask(String taskId) {
        Task task = getTask(taskId);

        if (task.getStatus() == TaskStatus.DONE) {
            throw new IllegalStateException("Задача уже завершена");
        }

        Project project = task.getProject();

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

        Project project = task.getProject();

        if (project.getOpenTasksCount() <= 0) {
            throw new IllegalStateException(
                    "Счётчик открытых задач проекта уже равен нулю"
            );
        }

        project.decrementOpenTasks();

        taskRepository.delete(task);
        projectRepository.save(project);
    }

    private TaskResponse toTaskResponse(Task task) {
        Project project = task.getProject();

        String severity = null;
        Integer storyPoints = null;

        if (task instanceof BugTask bugTask) {
            severity = bugTask.getSeverity();
        } else if (task instanceof FeatureTask featureTask) {
            storyPoints = featureTask.getStoryPoints();
        }

        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getType(),
                task.getStatus(),
                severity,
                storyPoints,
                new ProjectInfoResponse(
                        project.getId(),
                        project.getName(),
                        project.isActive()
                )
        );
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskResponse(String taskId) {
        Task task = taskRepository.findByIdWithProject(taskId)
                .orElseThrow(() -> new TrackerNotFoundException(
                        "Задача не найдена: %s".formatted(taskId)
                ));

        return toTaskResponse(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTaskResponses(
            String projectId,
            String type,
            String status) {

        return getTasks(projectId, type, status)
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    private ProjectResponse toProjectResponse(Project project) {
        List<TaskInfoResponse> tasks = project.getTasks()
                .stream()
                .map(task -> new TaskInfoResponse(
                        task.getId(),
                        task.getTitle(),
                        task.getType(),
                        task.getStatus()
                ))
                .toList();

        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.isActive(),
                project.getOpenTasksCount(),
                tasks
        );
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectResponse(String projectId) {
        Project project = projectRepository.findByIdWithTasks(projectId)
                .orElseThrow(() -> new TrackerNotFoundException(
                        "Проект не найден: %s".formatted(projectId)
                ));

        return toProjectResponse(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectResponses() {
        return projectRepository.findAllWithTasks()
                .stream()
                .map(this::toProjectResponse)
                .toList();
    }

    @Transactional
    public ProjectResponse createProjectResponse(String name) {
        return toProjectResponse(createProject(name));
    }

    @Transactional
    public ProjectResponse updateProjectResponse(
            String projectId,
            String newName) {
        return toProjectResponse(updateProject(projectId, newName));
    }
}
