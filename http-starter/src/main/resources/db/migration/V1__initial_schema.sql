CREATE TABLE projects (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    open_tasks_count INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT chk_projects_name
        CHECK (LENGTH(TRIM(name)) > 0),

    CONSTRAINT chk_projects_open_tasks_count
        CHECK (open_tasks_count >= 0)
);

CREATE TABLE tasks (
    id VARCHAR(36) PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL,
    project_id VARCHAR(36) NOT NULL,

    task_type VARCHAR(30) NOT NULL,

    severity VARCHAR(50),

    story_points INTEGER,

    CONSTRAINT chk_tasks_title
        CHECK (LENGTH(TRIM(title)) > 0),

    CONSTRAINT chk_tasks_status
        CHECK (status IN ('OPEN', 'IN_PROGRESS', 'TESTING', 'DONE')),

    CONSTRAINT chk_tasks_type
        CHECK (task_type IN ('BugTask', 'FeatureTask')),

    CONSTRAINT chk_tasks_type_fields
        CHECK (
            (task_type = 'BugTask'
                AND severity IS NOT NULL
                AND LENGTH(TRIM(severity)) > 0
                AND story_points IS NULL)
            OR
            (task_type = 'FeatureTask'
                AND story_points IS NOT NULL
                AND story_points > 0
                AND severity IS NULL)
        ),

    CONSTRAINT fk_tasks_project
        FOREIGN KEY (project_id)
        REFERENCES projects(id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_tasks_project_id ON tasks(project_id);