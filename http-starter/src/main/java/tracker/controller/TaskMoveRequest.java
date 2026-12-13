package tracker.controller;

import jakarta.validation.constraints.NotBlank;

public record TaskMoveRequest(
        @NotBlank(message = "ID целевого проекта не может быть пустым")
        String projectId
) {
}