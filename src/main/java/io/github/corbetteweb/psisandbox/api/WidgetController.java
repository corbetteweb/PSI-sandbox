package io.github.corbetteweb.psisandbox.api;

import java.net.URI;
import java.time.Instant;
import java.util.List;

import io.github.corbetteweb.psisandbox.widget.WidgetInfo;
import io.github.corbetteweb.psisandbox.widget.WidgetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/widgets")
public class WidgetController {
    private final WidgetService widgetService;

    public WidgetController(WidgetService widgetService) {
        this.widgetService = widgetService;
    }

    @Operation(summary = "Create a widget")
    @PostMapping
    public ResponseEntity<WidgetResponse> create(@Valid @RequestBody CreateWidgetRequest request) {
        WidgetInfo widget = widgetService.create(request.name().trim());
        WidgetResponse response = toResponse(widget);
        return ResponseEntity.created(URI.create("/api/widgets/" + widget.id())).body(response);
    }

    @Operation(summary = "List widgets")
    @GetMapping
    public List<WidgetResponse> findAll() {
        return widgetService.findAll().stream()
                .map(WidgetController::toResponse)
                .toList();
    }

    private static WidgetResponse toResponse(WidgetInfo widget) {
        return new WidgetResponse(widget.id(), widget.name(), widget.createdAt());
    }

    public record CreateWidgetRequest(
            @Schema(description = "Human-readable widget name", example = "Walking Skeleton Widget")
            @NotBlank(message = "name is required")
            @Size(max = 120, message = "name must be 120 characters or fewer")
            String name) {}

    public record WidgetResponse(Long id, String name, Instant createdAt) {}
}
