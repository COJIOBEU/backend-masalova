package tracker.model;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;

@Entity
@Table(name = "tasks")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(
    name = "task_type",
    discriminatorType = DiscriminatorType.STRING,
    length = 30
)
public abstract class Task {

    @Id
    @Column(name = "id", length = 36)
    protected String id;

    @Column(name = "title", nullable = false)
    protected String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    protected TaskStatus status;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    protected String description = "";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    protected Project project;

    protected Task() {
    }

    public Task(String title, Project project) {
        this.id = UUID.randomUUID().toString();
        setTitle(title);
        this.status = TaskStatus.OPEN;
        setProject(project);
        this.description = "";
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { 
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Название задачи не может быть пустым");
        }
        this.title = title; 
    }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) {
        if (status == null) {
            throw new IllegalArgumentException(
                "Статус задачи не может быть null"
            );
        }
        this.status = status;
    }

    public String getDescription() { return description;}
    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public String getProjectId() { 
        return project == null ? null : project.getId(); 
    }
    public void setProject(Project project) {
        if (project == null) {
            throw new IllegalArgumentException(
                "ID проекта не может быть пустым"
            );
        }
        if (this.project != null){
            this.project.removeTask(this);
        }

        this.project = project;
        project.addTask(this);
    }

    @JsonIgnore
    public Project getProject() {
        return project;
    }

    public abstract void onComplete();

    public abstract String getType();
}