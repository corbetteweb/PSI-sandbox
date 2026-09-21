package io.github.corbetteweb.psisandbox.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HelloServiceTests {

    private final HelloService helloService = new HelloService();

    @Test
    void helloReturnsExpectedServiceMetadata() {
        var response = helloService.hello();

        assertThat(response.service()).isEqualTo("psi-sandbox");
        assertThat(response.status()).isEqualTo("ok");
        assertThat(response.version()).isEqualTo("0.1.0-SNAPSHOT");
    }
}
