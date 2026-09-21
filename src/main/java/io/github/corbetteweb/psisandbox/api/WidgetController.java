package io.github.corbetteweb.psisandbox.api;

import java.net.URI;
import java.time.Instant;
import java.util.List;

import io.github.corbetteweb.psisandbox.widget.WidgetInfo;
import io.github.corbetteweb.psisandbox.widget.WidgetService;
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

    @PostMapping
    public ResponseEntity<WidgetResponse> create(@RequestBody CreateWidgetRequest request) {
        WidgetInfo widget = widgetService.create(request.name());
        WidgetResponse response = toResponse(widget);
        return ResponseEntity.created(URI.create("/api/widgets/" + widget.id())).body(response);
    }

    @GetMapping
    public List<WidgetResponse> findAll() {
        return widgetService.findAll().stream()
                .map(WidgetController::toResponse)
                .toList();
    }

    private static WidgetResponse toResponse(WidgetInfo widget) {
        return new WidgetResponse(widget.id(), widget.name(), widget.createdAt());
    }

    public record CreateWidgetRequest(String name) {}
    public record WidgetResponse(Long id, String name, Instant createdAt) {}
}
