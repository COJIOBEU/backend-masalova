package tracker.controller;

import java.util.List;

public record ProjectResponse(
        String id,
        String name,
        boolean active,
        int openTasksCount,
        List<TaskInfoResponse> tasks
) {
}