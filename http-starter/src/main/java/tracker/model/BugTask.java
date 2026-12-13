package tracker.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("BugTask")
public class BugTask extends Task {

    @Column(name = "severity", length = 50)
    private String severity;

    protected BugTask() {
    }

    public BugTask(String title, Project project, String severity) {
        super(title, project);
        setSeverity(severity);
    }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { 
        if (severity == null || severity.trim().isEmpty()) {
            throw new IllegalArgumentException("Для бага нужно указать severity");
        }
        this.severity = severity; 
    }

    @Override
    public String getType() {
        return "BugTask";
    }

    @Override
    public void onComplete(){
        if (this.status != TaskStatus.OPEN){
            throw new IllegalStateException("Нельзя завершить не открытую задачу");
        }
        this.status = TaskStatus.DONE;
    }
}