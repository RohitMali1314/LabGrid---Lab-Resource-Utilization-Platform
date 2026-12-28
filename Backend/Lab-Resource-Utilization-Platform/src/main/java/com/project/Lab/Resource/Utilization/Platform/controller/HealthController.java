package com.project.Lab.Resource.Utilization.Platform.controller;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class HealthController {
    private final JdbcTemplate jdbc;
    public HealthController(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @GetMapping("/api/health")
    public Map<String,String> health() { return Map.of("status","UP","service","LabGrid"); }
    @GetMapping("/api/ready")
    public ResponseEntity<Map<String,String>> ready() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of("status","UP","database","UP"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(503).body(Map.of("status","DOWN","database","DOWN"));
        }
    }
}
