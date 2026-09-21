package io.github.corbetteweb.psisandbox.service;

import io.github.corbetteweb.psisandbox.api.HelloController.HelloResponse;
import org.springframework.stereotype.Service;

@Service
public class HelloService {

    public HelloResponse hello() {
        return new HelloResponse("psi-sandbox", "ok", "0.1.0-SNAPSHOT");
    }
}
