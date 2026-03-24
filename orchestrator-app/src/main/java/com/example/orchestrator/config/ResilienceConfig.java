package com.example.orchestrator.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class ResilienceConfig {

    /**
     * Shared CircuitBreaker configuration:
     * - slidingWindowSize: 5 calls tracked at a time
     * - failureRateThreshold: 50% failures opens the circuit
     * - waitDurationInOpenState: circuit stays open 5s before trying half-open
     * - permittedNumberOfCallsInHalfOpenState: 2 test calls allowed in half-open
     */
    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowSize(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(5))
                .permittedNumberOfCallsInHalfOpenState(2)
                .build();

        return CircuitBreakerRegistry.of(config);
    }
}
