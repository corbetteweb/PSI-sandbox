package io.github.corbetteweb.psisandbox.service;

import java.util.Optional;

import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;

@Service
public class HelloService {

    private static final String UNKNOWN_VERSION = "unknown";
    private static final String MESSAGE = "Hello world";

    private final String version;

    public HelloService(Optional<BuildProperties> buildProperties) {
        this.version = buildProperties.map(BuildProperties::getVersion).orElse(UNKNOWN_VERSION);
    }

    public HelloInfo hello() {
        return new HelloInfo(MESSAGE, "psi-sandbox", "ok", version);
    }
}
