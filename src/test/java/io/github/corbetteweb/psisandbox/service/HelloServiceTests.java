package io.github.corbetteweb.psisandbox.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.info.BuildProperties;

class HelloServiceTests {

    @Test
    void helloReturnsHelloWorldAndBuildVersion() {
        var helloService = new HelloService(Optional.of(buildProperties("1.2.3")));

        var response = helloService.hello();

        assertThat(response.message()).isEqualTo("Hello world");
        assertThat(response.service()).isEqualTo("psi-sandbox");
        assertThat(response.status()).isEqualTo("ok");
        assertThat(response.version()).isEqualTo("1.2.3");
    }

    @Test
    void helloFallsBackToUnknownVersionWhenBuildPropertiesAreUnavailable() {
        var helloService = new HelloService(Optional.empty());

        var response = helloService.hello();

        assertThat(response.message()).isEqualTo("Hello world");
        assertThat(response.version()).isEqualTo("unknown");
    }

    private static BuildProperties buildProperties(String version) {
        var properties = new Properties();
        properties.put("version", version);
        return new BuildProperties(properties);
    }
}
