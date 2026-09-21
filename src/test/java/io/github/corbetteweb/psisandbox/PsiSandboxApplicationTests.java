package io.github.corbetteweb.psisandbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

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

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void helloEndpointCompletesTheVerticalSlice() throws Exception {
        var response = get("/api/hello");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"service\":\"psi-sandbox\"")
                .contains("\"status\":\"ok\"")
                .contains("\"version\":\"" + buildProperties.getVersion() + "\"");
    }

    @Test
    void actuatorHealthIsUp() throws Exception {
        var response = get("/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"status\":\"UP\"");
    }

    private HttpResponse<String> get(String path) throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET()
                .build();

        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
