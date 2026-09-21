package io.github.corbetteweb.psisandbox.widget;

import java.util.List;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WidgetService {

    private static final Logger LOGGER = LoggerFactory.getLogger(WidgetService.class);

    private final WidgetRepository widgetRepository;
    private final ObservationRegistry observationRegistry;
    private final Counter widgetCreatedCounter;

    public WidgetService(
            WidgetRepository widgetRepository,
            ObservationRegistry observationRegistry,
            MeterRegistry meterRegistry) {
        this.widgetRepository = widgetRepository;
        this.observationRegistry = observationRegistry;
        this.widgetCreatedCounter = Counter.builder("psi.widget.created")
                .description("Number of widgets created")
                .register(meterRegistry);
    }

    @Transactional
    public WidgetInfo create(String name) {
        return Observation.createNotStarted("psi.widget.create", observationRegistry)
                .lowCardinalityKeyValue("component", "widget")
                .observe(() -> {
                    Widget saved = widgetRepository.save(new Widget(name));
                    widgetCreatedCounter.increment();
                    LOGGER.atInfo()
                            .addKeyValue("widgetId", saved.getId())
                            .addKeyValue("widgetName", saved.getName())
                            .log("Widget created");
                    return toInfo(saved);
                });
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
