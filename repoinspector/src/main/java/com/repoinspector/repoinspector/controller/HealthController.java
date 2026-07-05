package com.repoinspector.repoinspector.controller;

import com.repoinspector.repoinspector.service.HealthAnalyzerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final HealthAnalyzerService healthAnalyzerService;

    public HealthController(HealthAnalyzerService healthAnalyzerService) {
        this.healthAnalyzerService = healthAnalyzerService;
    }

    @GetMapping("/{repoName}")
    public ResponseEntity<Map<String, Object>> getHealth(@PathVariable String repoName) {
        Map<String, Object> health = healthAnalyzerService.getHealth(repoName);
        return ResponseEntity.ok(health);
    }
}
