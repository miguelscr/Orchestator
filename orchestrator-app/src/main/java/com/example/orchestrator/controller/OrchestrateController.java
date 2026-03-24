package com.example.orchestrator.controller;

import com.example.orchestrator.dto.OrchestrationResponse;
import com.example.orchestrator.service.OrchestrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class OrchestrateController {

    private final OrchestrationService orchestrationService;

    @Autowired
    public OrchestrateController(OrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    /**
     * GET /orchestrate?input=X
     * Returns 200 on success, 502 on any downstream failure.
     */
    @GetMapping("/orchestrate")
    public Mono<ResponseEntity<OrchestrationResponse>> orchestrate(@RequestParam String input) {
        return orchestrationService.orchestrate(input)
                .map(response -> "ok".equals(response.status())
                        ? ResponseEntity.ok(response)
                        : ResponseEntity.status(502).body(response));
    }
}
