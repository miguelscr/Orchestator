package com.example.orchestrator.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrchestrationResponse(String status, String result, String at, String message) {

    public static OrchestrationResponse ok(String result) {
        return new OrchestrationResponse("ok", result, null, null);
    }

    public static OrchestrationResponse error(String at, String message) {
        return new OrchestrationResponse("error", null, at, message);
    }
}
