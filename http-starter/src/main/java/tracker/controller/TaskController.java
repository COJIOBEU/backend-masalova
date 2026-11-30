package tracker.controller;

import java.util.List;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
    public ResponseEntity<Task> createTask(@Valid @RequestBody TaskRequest request) {
        Task task = service.createTask(
                request.title(),
                request.projectId(),
                request.type(),
                request.severity(),
                request.storyPoints()
        );
        return ResponseEntity.status(201).body(task);
    }

    @GetMapping
    public ResponseEntity<List<Task>> getTasks(
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status, 
            HttpServletRequest request) {

        Set<String> allowedParams = Set.of("projectId", "type", "status");

        for (String param : request.getParameterMap().keySet()) {
            if (!allowedParams.contains(param)) {
                throw new IllegalArgumentException(
                        "Неизвестный параметр: %s".formatted(param)
                );
            }

            String[] values = request.getParameterMap().get(param);

            if (values.length > 1) {
                throw new IllegalArgumentException(
                        "Параметр нельзя передавать несколько раз: %s".formatted(param)
                );
            }
        }

        return ResponseEntity.ok(service.getTasks(projectId, type, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Task> getTaskById(@PathVariable String id) {
        return ResponseEntity.ok(service.getTask(id));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<Task> completeTask(@PathVariable String id) {
        return ResponseEntity.ok(service.completeTask(id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Task> rejectTask(@PathVariable String id) {
        return ResponseEntity.ok(service.rejectTask(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Task> updateTask(
        @PathVariable String id, 
        @Valid @RequestBody TaskUpdateRequest request) {
            return ResponseEntity.ok(service.updateTask(
                id, 
                request.title(), 
                request.severity(), 
                request.storyPoints()
            ));
        }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable String id) {
        service.deleteTask(id);
        return ResponseEntity.noContent().build();
    }

    public record TaskRequest(
            @NotBlank String title,
            @NotBlank String projectId,
            @NotBlank String type,
            String severity,
            @Min(1) Integer storyPoints
    ) {}

    public record TaskUpdateRequest(
            @Pattern(regexp = ".*\\S.*") String title,
            @Pattern(regexp = ".*\\S.*") String severity,
            @Min(1) Integer storyPoints
    ) {}
}