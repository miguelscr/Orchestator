# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a Spring Boot microservices demo showing the **Orchestrator pattern** with reactive resilience. It consists of four independent Maven modules — each is its own Spring Boot application with its own `pom.xml`.

## Building and Running

Each module is built and run independently from its own directory. There is no root-level parent POM.

**Build any module:**
```bash
cd orchestrator-app   # or service-a / service-b / service-c
./mvnw clean package
```

**Run a module:**
```bash
./mvnw spring-boot:run
```

All four services must be running simultaneously for the orchestrator to function:
| Module | Port |
|---|---|
| service-a | 8081 |
| service-b | 8082 |
| service-c | 8083 |
| orchestrator-app | 8080 |

**Test the full pipeline:**
```
GET http://localhost:8080/orchestrate?input=hello
```
Expected success response: `{ "status": "ok", "result": "serviceC_serviceB_serviceA_hello" }`

## Architecture

### Call Flow

```
Client → OrchestrateController (8080)
           → OrchestrationService
               → service-a (8081) GET /process?input=X   → returns "serviceA_X"
               → service-b (8082) GET /process?input=X   → returns "serviceB_X"
               → service-c (8083) GET /process?input=X   → returns "serviceC_X"
```

The chain is strictly sequential (A → B → C): each service's output becomes the next service's input. The pipeline is implemented as a reactive `Mono` chain using Spring WebFlux and Project Reactor.

### Resilience Layers (orchestrator-app only)

Applied per downstream service call in `OrchestrationService.callService()`:
1. **Per-attempt timeout** — 2 seconds per HTTP call
2. **Retry with exponential backoff** — up to 3 retries, 500ms base, doubles each time, max 2s
3. **Circuit breaker** — wraps the fully-retried call; one independent instance per service (named "A", "B", "C")
4. **Total pipeline timeout** — 5 seconds hard limit over the entire A→B→C chain

Circuit breaker config (`ResilienceConfig`): 5-call sliding window, 50% failure rate opens the circuit, 5s open state, 2 test calls in half-open.

### Error Handling

- `ServiceCallException` — wraps retries-exhausted or unexpected errors, carries the failing `serviceName`
- `OrchestrationResponse` — a record with `status` ("ok"/"error"), `result`, `at` (failing service), `message`
- HTTP 200 on success, HTTP 502 on any downstream failure

### Key Files

- [orchestrator-app/src/main/java/com/example/orchestrator/service/OrchestrationService.java](orchestrator-app/src/main/java/com/example/orchestrator/service/OrchestrationService.java) — core reactive pipeline and resilience logic
- [orchestrator-app/src/main/java/com/example/orchestrator/config/ResilienceConfig.java](orchestrator-app/src/main/java/com/example/orchestrator/config/ResilienceConfig.java) — circuit breaker configuration
- [orchestrator-app/src/main/java/com/example/orchestrator/config/WebClientConfig.java](orchestrator-app/src/main/java/com/example/orchestrator/config/WebClientConfig.java) — `WebClient` beans with hardcoded `localhost` base URLs

## MCP Configuration

The **GitHub MCP** is already configured in `C:\Users\Miguel Salvador\.claude\settings.json` using `@modelcontextprotocol/server-github`. It is available for GitHub operations (issues, PRs, repos, code search) in all conversations.

### Technology Stack

- Java 18, Spring Boot 3.4.3
- **orchestrator-app**: Spring WebFlux (reactive), Resilience4j 2.2.0 (`resilience4j-spring-boot3` + `resilience4j-reactor`)
- **service-a/b/c**: Spring MVC (blocking, `spring-boot-starter-web`) — simple single-endpoint stubs
