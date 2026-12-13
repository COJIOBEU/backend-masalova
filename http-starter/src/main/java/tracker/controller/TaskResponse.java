package tracker.controller;

import tracker.model.TaskStatus;

public record TaskResponse(
        String id,
        String title,
        String description,
        String type,
        TaskStatus status,
        String severity,
        Integer storyPoints,
        ProjectInfoResponse project
) {
}