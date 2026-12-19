package com.employee.attendancesystem.controller;

import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private static final RuntimeMXBean RUNTIME = ManagementFactory.getRuntimeMXBean();

    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        long uptimeSeconds = TimeUnit.MILLISECONDS.toSeconds(RUNTIME.getUptime());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new HealthResponse("UP", uptimeSeconds, Instant.now()));
    }

    public record HealthResponse(String status, long uptimeSeconds, Instant timestamp) {}
}
