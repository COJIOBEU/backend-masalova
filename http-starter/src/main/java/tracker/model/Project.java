package tracker.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "is_active", nullable = false)
    private boolean isActive;

    @Column(name = "open_tasks_count", nullable = false)
    private int openTasksCount;

    @OneToMany(mappedBy = "project")
    private List<Task> tasks = new ArrayList<>();

    protected Project(){
    }

    public Project(String name) {
        this.id = UUID.randomUUID().toString();
        setName(name);
        this.isActive = true;
        this.openTasksCount = 0;
    }

    public String getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { 
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Название проекта не может быть пустым");
        }
        this.name = name; 
    }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { 
        if (!active && openTasksCount > 0) {
            throw new IllegalStateException("Нельзя деактивировать проект с открытыми задачами");
        }
        this.isActive = active; 
    }
    
    public int getOpenTasksCount() { return openTasksCount; }
    public void incrementOpenTasks() { 
        if (!isActive) {
            throw new IllegalStateException("Нельзя создать задачу в неактивном проекте");
        }
        this.openTasksCount++; 
    }
    public void decrementOpenTasks() {
        if (openTasksCount <= 0) {
            throw new IllegalStateException("Счётчик задач не может быть отрицательным");
        }
        openTasksCount--;
    }

    public void validateCanBeDeleted() {
        if (openTasksCount > 0) {
            throw new IllegalStateException("Нельзя удалить проект с открытыми задачами");
        }
    }

    public void addTask(Task task) {
        if (!tasks.contains(task)) {
            tasks.add(task);
        }
    }

    public void removeTask(Task task) {
        tasks.remove(task);
    }

    @JsonIgnore
    public List<Task> getTasks() {
        return tasks;
    }
}