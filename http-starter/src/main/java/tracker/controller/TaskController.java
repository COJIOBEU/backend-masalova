
package tracker.controller;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import tracker.model.Task;
import tracker.service.TrackerService;

@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final TrackerService service;

    public TaskController(TrackerService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody TaskRequest request) {

        Task task = service.createTask(
                request.title(),
                request.projectId(),
                request.type(),
                request.severity(),
                request.storyPoints(),
                request.description()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.getTaskResponse(task.getId()));
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> getTasks(
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {

        Set<String> allowedParams = Set.of(
                "projectId", "type", "status"
        );

        for (String param : request.getParameterMap().keySet()) {
            if (!allowedParams.contains(param)) {
                throw new IllegalArgumentException(
                        "Неизвестный параметр: %s".formatted(param)
                );
            }

            String[] values = request.getParameterMap().get(param);

            if (values.length > 1) {
                throw new IllegalArgumentException(
                        "Параметр нельзя передавать несколько раз: %s"
                                .formatted(param)
                );
            }
        }

        return ResponseEntity.ok(
                service.getTaskResponses(projectId, type, status)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getTaskById(
            @PathVariable String id) {

        return ResponseEntity.ok(service.getTaskResponse(id));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<TaskResponse> completeTask(
            @PathVariable String id) {

        service.completeTask(id);
        return ResponseEntity.ok(service.getTaskResponse(id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<TaskResponse> rejectTask(
            @PathVariable String id) {

        service.rejectTask(id);
        return ResponseEntity.ok(service.getTaskResponse(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable String id,
            @Valid @RequestBody TaskUpdateRequest request) {

        service.updateTask(
                id,
                request.title(),
                request.severity(),
                request.storyPoints(),
                request.description()
        );

        return ResponseEntity.ok(service.getTaskResponse(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable String id) {
        service.deleteTask(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{taskId}/project")
    public ResponseEntity<TaskResponse> moveTask(
            @PathVariable String taskId,
            @Valid @RequestBody TaskMoveRequest request) {

        service.moveTask(taskId, request.projectId());

        return ResponseEntity.ok(service.getTaskResponse(taskId));
    }

    public record TaskRequest(
            @NotBlank String title,
            @NotBlank String projectId,
            @NotBlank String type,
            String severity,
            @Min(1) Integer storyPoints,
            String description
    ) {
    }

    public record TaskUpdateRequest(
            @Pattern(regexp = ".*\\S.*") String title,
            @Pattern(regexp = ".*\\S.*") String severity,
            @Min(1) Integer storyPoints,
            String description
    ) {
    }
}
