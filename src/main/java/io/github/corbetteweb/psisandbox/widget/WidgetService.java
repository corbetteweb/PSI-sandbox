package io.github.corbetteweb.psisandbox.widget;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WidgetService {
    private final WidgetRepository widgetRepository;

    public WidgetService(WidgetRepository widgetRepository) {
        this.widgetRepository = widgetRepository;
    }

    @Transactional
    public WidgetInfo create(String name) {
        Widget saved = widgetRepository.save(new Widget(name));
        return toInfo(saved);
    }

    @Transactional(readOnly = true)
    public List<WidgetInfo> findAll() {
        return widgetRepository.findAll().stream()
                .map(WidgetService::toInfo)
                .toList();
    }

    private static WidgetInfo toInfo(Widget widget) {
        return new WidgetInfo(widget.getId(), widget.getName(), widget.getCreatedAt());
    }
}
