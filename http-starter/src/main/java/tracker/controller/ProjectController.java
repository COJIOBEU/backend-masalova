
package tracker.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import tracker.service.TrackerService;

@RestController
@RequestMapping("/projects")
public class ProjectController {

    private final TrackerService service;

    public ProjectController(TrackerService service) {
        this.service = service;
    }

    public record CreateProjectRequest(
            @NotBlank(message = "Название проекта не может быть пустым")
            String name
    ) {
    }

    public record UpdateProjectRequest(
            @NotBlank(message = "Название проекта не может быть пустым")
            String name
    ) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse createProject(
            @Valid @RequestBody CreateProjectRequest request) {

        return service.createProjectResponse(request.name());
    }

    @GetMapping
    public List<ProjectResponse> getProjects() {
        return service.getProjectResponses();
    }

    @GetMapping("/{projectId}")
    public ProjectResponse getProject(
            @PathVariable String projectId) {

        return service.getProjectResponse(projectId);
    }

    @PutMapping("/{projectId}")
    public ProjectResponse updateProject(
            @PathVariable String projectId,
            @Valid @RequestBody UpdateProjectRequest request) {

        return service.updateProjectResponse(
                projectId,
                request.name()
        );
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(@PathVariable String projectId) {
        service.deleteProject(projectId);
    }
}
