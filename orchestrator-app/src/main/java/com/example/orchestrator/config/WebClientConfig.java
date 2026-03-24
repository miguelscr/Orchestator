package com.example.orchestrator.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    @Qualifier("serviceAClient")
    public WebClient serviceAClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8081")
                .build();
    }

    @Bean
    @Qualifier("serviceBClient")
    public WebClient serviceBClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8082")
                .build();
    }

    @Bean
    @Qualifier("serviceCClient")
    public WebClient serviceCClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8083")
                .build();
    }
}
