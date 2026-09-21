package io.github.corbetteweb.psisandbox.api;

import io.github.corbetteweb.psisandbox.service.HelloInfo;
import io.github.corbetteweb.psisandbox.service.HelloService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HelloController {

    private final HelloService helloService;

    public HelloController(HelloService helloService) {
        this.helloService = helloService;
    }

    @GetMapping("/hello")
    public HelloResponse hello() {
        HelloInfo info = helloService.hello();
        return new HelloResponse(info.message(), info.service(), info.status(), info.version());
    }

    public record HelloResponse(String message, String service, String status, String version) {}
}
