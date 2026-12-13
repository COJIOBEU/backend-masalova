package tracker.controller;

public record ProjectInfoResponse(
        String id,
        String name,
        boolean active
) {
}