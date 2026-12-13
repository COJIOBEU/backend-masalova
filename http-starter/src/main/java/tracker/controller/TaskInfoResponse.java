package tracker.controller;

import tracker.model.TaskStatus;

public record TaskInfoResponse(
        String id,
        String title,
        String type,
        TaskStatus status
) {
}