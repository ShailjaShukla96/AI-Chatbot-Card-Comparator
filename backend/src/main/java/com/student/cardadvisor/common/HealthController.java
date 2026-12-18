package com.student.cardadvisor.common;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public readiness check used by run scripts. */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public HealthStatus health() {
        return new HealthStatus("UP");
    }

    public record HealthStatus(String status) {
    }
}
