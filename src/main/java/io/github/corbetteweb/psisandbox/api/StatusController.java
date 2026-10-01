package io.github.corbetteweb.psisandbox.api;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/status")
public class StatusController {
    private final DataSource dataSource;

    public StatusController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping
    public ResponseEntity<SystemStatus> status() {
        try (Connection connection = dataSource.getConnection()) {
            boolean databaseUp = connection.isValid(2);
            SystemStatus body = new SystemStatus(databaseUp ? "UP" : "DEGRADED", databaseUp ? "UP" : "DOWN");
            return databaseUp
                    ? ResponseEntity.ok(body)
                    : ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        } catch (SQLException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new SystemStatus("DEGRADED", "DOWN"));
        }
    }

    public record SystemStatus(String status, String database) {}
}
