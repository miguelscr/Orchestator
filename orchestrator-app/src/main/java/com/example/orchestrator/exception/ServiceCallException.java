package com.example.orchestrator.exception;

public class ServiceCallException extends RuntimeException {

    private final String serviceName;

    public ServiceCallException(String message, String serviceName) {
        super(message);
        this.serviceName = serviceName;
    }

    public String getServiceName() {
        return serviceName;
    }
}
