package com.example.orchestrator.service;

import com.example.orchestrator.dto.OrchestrationResponse;
import com.example.orchestrator.dto.ServiceResponse;
import com.example.orchestrator.exception.ServiceCallException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

@Service
public class OrchestrationService {

    private final WebClient serviceAClient;
    private final WebClient serviceBClient;
    private final WebClient serviceCClient;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    @Autowired
    public OrchestrationService(
            @Qualifier("serviceAClient") WebClient serviceAClient,
            @Qualifier("serviceBClient") WebClient serviceBClient,
            @Qualifier("serviceCClient") WebClient serviceCClient,
            CircuitBreakerRegistry circuitBreakerRegistry) {
        this.serviceAClient = serviceAClient;
        this.serviceBClient = serviceBClient;
        this.serviceCClient = serviceCClient;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
    }

    /**
     * Orchestrates the sequential call chain: A -> B -> C.
     * A 5-second hard timeout covers the entire pipeline.
     * Each step applies per-attempt 2s timeout + 3 retries with exponential backoff
     * + circuit breaker (tracked independently per service).
     */
    public Mono<OrchestrationResponse> orchestrate(String input) {
        return callService(serviceAClient, input, "A")
                .flatMap(a1 -> callService(serviceBClient, a1, "B"))
                .flatMap(b1 -> callService(serviceCClient, b1, "C"))
                .timeout(Duration.ofSeconds(5))
                .map(OrchestrationResponse::ok)
                .onErrorResume(ServiceCallException.class, ex ->
                        Mono.just(OrchestrationResponse.error(ex.getServiceName(), ex.getMessage())))
                .onErrorResume(TimeoutException.class, ex ->
                        Mono.just(OrchestrationResponse.error("orchestrator", "total timeout exceeded 5s")))
                .onErrorResume(ex ->
                        Mono.just(OrchestrationResponse.error("unknown", ex.getMessage())));
    }

    /**
     * Calls a single downstream service with:
     * 1. Per-attempt 2s timeout
     * 2. Up to 3 retries with exponential backoff (500ms base, doubles each attempt)
     * 3. Circuit breaker wrapping the entire retried sequence
     */
    private Mono<String> callService(WebClient client, String input, String serviceName) {
        var circuitBreaker = circuitBreakerRegistry.circuitBreaker(serviceName);

        return client.get()
                .uri(uri -> uri.path("/process").queryParam("input", input).build())
                .retrieve()
                .onStatus(
                        status -> status.isError(),
                        response -> response.bodyToMono(String.class)
                                .flatMap(body -> Mono.error(
                                        new RuntimeException("HTTP " + response.statusCode().value() + ": " + body))))
                .bodyToMono(ServiceResponse.class)
                .map(ServiceResponse::result)
                // Per-attempt timeout: each individual HTTP call must respond within 2s
                .timeout(Duration.ofSeconds(2))
                // Retry up to 3 times with exponential backoff (500ms -> 1000ms -> 2000ms)
                .retryWhen(Retry.backoff(3, Duration.ofMillis(500))
                        .maxBackoff(Duration.ofSeconds(2))
                        .onRetryExhaustedThrow((spec, signal) -> {
                            String cause = signal.failure() instanceof TimeoutException
                                    ? "timeout"
                                    : signal.failure().getMessage();
                            return new ServiceCallException("retries exhausted: " + cause, serviceName);
                        }))
                // Circuit breaker sees the final outcome (after all retries)
                .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
                // Map any remaining unexpected error to a ServiceCallException with service context
                .onErrorMap(
                        ex -> !(ex instanceof ServiceCallException),
                        ex -> new ServiceCallException(ex.getMessage(), serviceName));
    }
}
