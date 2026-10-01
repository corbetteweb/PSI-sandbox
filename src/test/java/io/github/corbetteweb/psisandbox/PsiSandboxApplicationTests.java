package io.github.corbetteweb.psisandbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PsiSandboxApplicationTests {

    @LocalServerPort
    int port;

    @Autowired
    BuildProperties buildProperties;

    @Autowired
    Tracer tracer;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void helloEndpointOutputsHelloWorld() throws Exception {
        var response = get("/api/hello");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"message\":\"Hello world\"")
                .contains("\"service\":\"psi-sandbox\"")
                .contains("\"status\":\"ok\"")
                .contains("\"version\":\"" + buildProperties.getVersion() + "\"");
    }

    @Test
    void widgetEndpointPersistsAndReadsData() throws Exception {
        var created = post("/api/widgets", "{\"name\":\"Walking Skeleton Widget\"}");

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.headers().firstValue("Location"))
                .hasValueSatisfying(location -> assertThat(location).startsWith("/api/widgets/"));
        assertThat(created.body())
                .contains("\"name\":\"Walking Skeleton Widget\"")
                .contains("\"id\":");

        var widgets = get("/api/widgets");

        assertThat(widgets.statusCode()).isEqualTo(200);
        assertThat(widgets.body()).contains("\"name\":\"Walking Skeleton Widget\"");
    }

    @Test
    void widgetEndpointRejectsInvalidRequests() throws Exception {
        var response = post("/api/widgets", "{\"name\":\"   \"}");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body())
                .contains("\"title\":\"Request validation failed\"")
                .contains("\"name\":\"name is required\"");
    }

    @Test
    void openApiContractIsPublished() throws Exception {
        var response = get("/v3/api-docs");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"openapi\":")
                .contains("/api/widgets")
                .contains("CreateWidgetRequest");
    }

    @Test
    void observabilityBaselineExposesMetricsAndTracing() throws Exception {
        var created = post("/api/widgets", "{\"name\":\"Observable Widget\"}");
        assertThat(created.statusCode()).isEqualTo(201);

        var metric = get("/actuator/metrics/psi.widget.created");
        assertThat(metric.statusCode()).isEqualTo(200);
        assertThat(metric.body()).contains("\"name\":\"psi.widget.created\"");

        var prometheus = get("/actuator/prometheus");
        assertThat(prometheus.statusCode()).isEqualTo(200);
        assertThat(prometheus.body()).contains("psi_widget_total");

        assertThat(tracer).isNotNull();
    }

    @Test
    void statusEndpointConfirmsDatabaseConnection() throws Exception {
        var response = get("/api/status");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"status\":\"UP\"")
                .contains("\"database\":\"UP\"");
    }

    @Test
    void localActuatorHealthStillShowsDatabaseComponentForAcceptanceEvidence() throws Exception {
        var response = get("/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"status\":\"UP\"")
                .contains("\"db\":")
                .contains("\"database\":\"H2\"");
    }

    private HttpResponse<String> get(String path) throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET()
                .build();

        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
