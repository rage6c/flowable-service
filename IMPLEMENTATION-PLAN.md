# Flowable Workflow Service — TDD Implementation Plan

> Based on spec v0.4. Each gate follows test-first: write failing test → implement to pass → refactor → commit. Max 5 iterations per gate. If a gate cannot pass within 5 iterations, stop and reassess approach.

---

## Gate 0: Project Scaffold

**Goal:** Bootable Spring Boot project with Flowable, SQL Server, and Maven. No business logic.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | `@SpringBootTest` loads context with Flowable enabled and no custom business beans | `pom.xml`, `Application.java`, empty `application.yml` | `scaffold: initialize Spring Boot 4.x + Flowable 8.x + Maven` |
| 2 | Testcontainers test connects Flowable engine to SQL Server and creates a `ProcessEngine` | `application-integration.yml`, SQL Server Docker config, `FlowableConfig.java` | `scaffold: configure Flowable engine with SQL Server via Testcontainers` |
| 3 | Health endpoint returns 200 — `/actuator/health/liveness` | Spring Actuator dependency, `application.yml` exposes health endpoint | `scaffold: add health actuator endpoints` |
| 4 | Build produces executable JAR, `mvn clean verify` passes | Maven wrapper, `spring-boot-maven-plugin` | `scaffold: add Maven wrapper and verify build` |

---

## Gate 1: Authentication & Security

**Goal:** JWT Bearer validation is enforced on every endpoint. Unauthenticated requests return 401.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | Request with no `Authorization` header returns 401 | `SecurityConfig.java`, `JwtAuthenticationFilter` skeleton, permit `/actuator/**` | `auth: reject unauthenticated requests with 401` |
| 2 | Request with valid JWT (signed, not expired, correct issuer/audience) passes through and populates `SecurityContext` | `JwtTokenProvider.java`, JWKS mock endpoint, token validation logic | `auth: validate JWT signature, expiry, issuer, and audience` |
| 3 | Request with expired JWT returns 401 | Add expiry check to `JwtTokenProvider` | `auth: reject expired JWTs` |
| 4 | Request with invalid signature returns 401 | Add signature verification against JWKS | `auth: reject JWTs with invalid signature` |
| 5 | Service-to-service client credentials token with correct audience is accepted | `JwtAuthenticationFilter` audience check | `auth: accept service-to-service tokens with dedicated audience` |

---

## Gate 2: Authorization

**Goal:** Group-based permission enforcement matches the permission rules table in spec section 9.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | Extract `groups` claim from JWT and expose via `Authentication.getAuthorities()` | `JwtGrantedAuthoritiesConverter`, wire into security config | `authz: extract group claims from JWT into granted authorities` |
| 2 | Deploy endpoint returns 403 for user without admin group | `@PreAuthorize` on deploy controller, admin group config property | `authz: restrict BPMN deployment to admin group` |
| 3 | Start instance returns 403 for process definition key the user lacks permission for | Permission registry (in-memory map), `ProcessDefinitionPermissionEvaluator` | `authz: restrict start-instance by process definition permission` |
| 4 | User cannot view another user's instance unless admin or participant | Instance ownership check in controller layer before calling Flowable API | `authz: enforce instance visibility based on initiator and participant` |
| 5 | Candidate-group task claim, task complete, history view, cancel, retry, and terminate checks are covered by shared authorization helpers | `WorkflowAuthorizationService` with reusable checks used by later controllers | `authz: centralize workflow authorization rules` |

Later API gates MUST include at least one negative authorization test for each controller action they introduce. Administrator bypass is verified in Gates 3-6 where admin-only actions are implemented.

---

## Gate 3: API Foundation & Deployments

**Goal:** API contract foundation is in place, then BPMN can be deployed, listed, and retrieved via the REST API. Inline request/response schemas from spec section 7.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | `/v3/api-docs` exposes OpenAPI and all responses use uniform `{data,error}` envelope | `springdoc-openapi`, `ResponseEnvelope`, `GlobalExceptionHandler` | `api: add OpenAPI and uniform response envelope` |
| 2 | `POST /api/v1/workflow/deployments` with valid BPMN returns 201 and expected response body | `DeploymentController.java`, `DeploymentService.java`, BPMN test resource | `api: deploy BPMN resource returns 201 with deployment metadata` |
| 3 | `POST /api/v1/workflow/deployments` with invalid BPMN returns 400 through structured error envelope | Pre-deployment BPMN validation | `api: reject invalid BPMN with 400` |
| 4 | `GET /api/v1/workflow/deployments` returns paginated list with deterministic sorting | Controller with `page`/`size`/`sort` params, Flowable `RepositoryService` query | `api: list deployments with pagination` |
| 5 | `GET /api/v1/workflow/deployments/{id}` returns single deployment; uploading same BPMN twice creates a new version | Controller method, 404 when not found, integration test verifying version increment | `api: get deployment and verify versioned redeploy` |

---

## Gate 4: API — Process Instances

**Goal:** Start, query, and cancel process instances.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | `POST /api/v1/workflow/instances` with valid key starts instance, returns 201 with expected JSON | `InstanceController.java`, `RuntimeService` integration | `api: start process instance returns 201` |
| 2 | Start with explicit `processDefinitionVersion` pins to specific version | Version resolution logic in `InstanceService` | `api: start instance with pinned version` |
| 3 | Start with null version uses latest active | Default version resolution | `api: start instance defaults to latest version` |
| 4 | `GET /api/v1/workflow/instances` lists only authorized running instances with status/businessKey filters | Controller + Flowable `ProcessInstanceQuery` + authorization filter | `api: list authorized instances with filters` |
| 5 | `DELETE /api/v1/workflow/instances/{id}` cancels running instance for initiator/owner/admin and returns 200; unauthorized user gets 403 | Controller + `RuntimeService.deleteProcessInstance` + authz test | `api: cancel running instance with authorization` |

---

## Gate 5: API — Tasks

**Goal:** Query, claim, unclaim, and complete user tasks.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | `GET /api/v1/workflow/tasks` returns tasks for authenticated user | `TaskController.java`, `TaskService.createTaskQuery().taskCandidateOrAssigned()` | `api: list tasks for authenticated user` |
| 2 | `POST /api/v1/workflow/tasks/{id}/claim` assigns task only when user is candidate user/group member | `TaskService.claim()` + candidate authorization check | `api: claim task with candidate authorization` |
| 3 | `POST /api/v1/workflow/tasks/{id}/unclaim` releases task only for assignee or admin | `TaskService.unclaim()` + authorization check | `api: unclaim task with authorization` |
| 4 | `POST /api/v1/workflow/tasks/{id}/complete` completes task only for current assignee/admin, with variables and structured response | `TaskService.complete()` with variable map + authorization check | `api: complete task with authorization` |
| 5 | Complete an already-completed task returns 409 | Conflict detection before `complete()` call | `api: return 409 on already-completed task` |

---

## Gate 6: API — History & Administration

**Goal:** History queries and admin recovery endpoints.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | `GET /api/v1/workflow/history/instances` returns only authorized completed instances | `HistoryService.createHistoricProcessInstanceQuery().finished()` + authorization filter | `api: query authorized completed instances` |
| 2 | `GET /api/v1/workflow/history/instances/{id}` returns full audit trail only for authorized user/admin | Historic instance + activity instances + authorization check | `api: get authorized instance audit trail by id` |
| 3 | `GET /api/v1/workflow/admin/dead-letter-jobs` lists dead letter jobs for admin only | `ManagementService.createDeadLetterJobQuery()` + admin authorization test | `api: list dead letter jobs` |
| 4 | `POST /api/v1/workflow/admin/dead-letter-jobs/{jobId}/retry` moves job back to executable queue | `ManagementService.moveDeadLetterJobToExecutableJob()` | `api: retry dead letter job` |
| 5 | `POST /api/v1/workflow/instances/{id}/retry` and `/terminate` work end-to-end | Combined retry/terminate logic in `AdminService` | `api: retry and terminate failed instances` |

---

## Gate 7: Service Task Integration

**Goal:** HTTP Service Tasks execute against .NET APIs with correct headers, allowlisting, and response mapping.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | `flowable:http` service task succeeds and response is mapped to process variable | `FlowableHttpConfig.java`, REST client bean, BPMN with service task | `integration: execute HTTP service task and map response` |
| 2 | Required outbound headers (`traceparent`, `X-Correlation-Id`, `X-Process-Instance-Id`, `Idempotency-Key`) are present | `HttpServiceTaskInterceptor` adds headers before each call | `integration: add required outbound headers to service tasks` |
| 3 | Outbound HTTP to non-allowlisted host is blocked | RestTemplate interceptor checks `flowable.service-task.allowlist` | `integration: block service tasks to non-allowlisted hosts` |
| 4 | Async HTTP service task failure creates a retryable Flowable job using BPMN retry cycle/backoff configuration | BPMN uses `flowable:asyncBefore="true"` and retry cycle configuration; Flowable job executor performs retries | `integration: retry async service tasks with configured backoff` |
| 5 | Authorization header uses service-to-service token, not forwarded user JWT | Token resolution in interceptor | `integration: use service-to-service token for outbound calls` |

---

## Gate 8: Error Handling & Dead Letter

**Goal:** Service task failures flow through retry → dead letter → auto-suspend → admin recovery.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | Retry count exhausted moves async job to dead letter table | Integration test: configure 1 retry, force failure, assert dead letter | `error: exhausted retries move job to dead letter` |
| 2 | Scheduled dead-letter detector marks instance `FAILED` and suspends it when `flowable.dead-letter.auto-suspend=true` | `DeadLetterRecoveryMonitor` scheduled component using `ManagementService.createDeadLetterJobQuery()` and `RuntimeService.suspendProcessInstanceById()` | `error: auto-suspend process instance on dead letter` |
| 3 | Suspended instance can be retried via admin API | `POST /instances/{id}/retry` activates + retries | `error: admin retry resumes suspended instance` |
| 4 | Suspended instance can be terminated with audit reason | `POST /instances/{id}/terminate` records reason in history | `error: admin terminate with audit reason` |
| 5 | 4xx service task response bypasses retry, handled by BPMN error boundary event | Wire 4xx to BPMN error, test boundary event catches it | `error: 4xx mapped to BPMN error boundary event` |

---

## Gate 9: Transaction & Saga

**Goal:** Async service task behavior, compensation support, and idempotency.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | Service Task with `asyncBefore="true"` executes in separate transaction | Flowable async executor configured, test verifies async job created | `txn: asyncBefore service task executes as separate job` |
| 2 | Compensation handler is called when compensation event is triggered | BPMN with compensation boundary + handler, test triggers compensate | `txn: compensation handler invoked on compensate event` |
| 3 | Retried service task execution sends the same stable `Idempotency-Key` across attempts | Force retry against mock .NET API and assert repeated requests share key | `txn: keep service task idempotency key stable across retries` |
| 4 | Workflow across multiple service tasks with compensation rolls back partially completed work | Integration test: fail on step 3, verify step 1 and 2 compensation fired | `txn: saga compensation rolls back completed steps on failure` |

---

## Gate 10: Deployment Validation

**Goal:** Deployments are validated before activation per spec section 15.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | Deploy invalid BPMN (malformed XML) — rejected before engine processes it | XML schema validation in `DeploymentService` | `deploy: reject malformed BPMN XML` |
| 2 | Deploy BPMN with service task referencing non-allowlisted host — rejected | Parse `flowable:http` URLs, check against allowlist | `deploy: reject service tasks targeting unlisted hosts` |
| 3 | Deploy BPMN with process definition key that violates naming convention — warning logged | Regex pattern match on key, logged warning, deployment still succeeds | `deploy: warn on process key naming convention violation` |
| 4 | Deploy BPMN references a duplicate process key across deployments — new version created | Integration test verifies version increment | `deploy: duplicate process key creates new version` |

---

## Gate 11: Monitoring & Observability

**Goal:** OpenTelemetry traces, metrics, and structured logging as spec section 18.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | Process instance start creates an OpenTelemetry span | `SpanAspect` or Flowable `ProcessEngineCfg` listener | `observability: create trace span on instance start` |
| 2 | Each activity execution creates sub-span, trace context propagated to .NET | Activity listener adds sub-span, `traceparent` in outbound headers already covered in Gate 7 | `observability: sub-spans per activity with W3C trace context` |
| 3 | Metrics exported: active instance count, task completion rate, error rate | Micrometer + OtlpMeterRegistry, `MeterBinder` beans | `observability: export process engine metrics via OpenTelemetry` |
| 4 | Structured JSON logging includes `processInstanceId` and `correlationId` | Logback/Micrometer MDC integration | `observability: structured JSON logs with process context` |
| 5 | Metric labels exclude high-cardinality values (instance IDs, business keys) | Verify metrics emitted with cardinality-safe labels | `observability: enforce cardinality-safe metric labels` |

---

## Gate 12: Configuration & Environment

**Goal:** Spring Boot profile-based configuration, secrets management, feature flags per spec section 17.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | `dev` profile uses H2 only for fast local smoke tests and explicitly excludes engine integration coverage | `application-dev.yml`, H2 dependency, README note; SQL Server Testcontainers remains required for integration tests | `config: add dev smoke profile with H2` |
| 2 | `staging` profile connects to staging SQL Server | `application-staging.yml` | `config: add staging profile with external database` |
| 3 | `prod` profile reads datasource credentials from environment variables | `application-prod.yml`, `@ConfigurationProperties` binding | `config: prod profile resolves secrets from env vars` |
| 4 | Feature flag gates new workflow version | `FlowableFeatureFlags` bean, checked in `DeploymentService` | `config: feature flag controls workflow version activation` |

---

## Gate 13: High Availability & Graceful Shutdown

**Goal:** Multi-pod safe operation per spec section 19.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | Flowable job executor uses pessimistic locking (default behavior — validate) | Integration test with two `ProcessEngine` instances competing for same timer job | `ha: validate job executor pessimistic locking across pods` |
| 2 | Graceful shutdown drains in-flight work within 30s grace period | `@PreDestroy` on `FlowableConfig`, `TaskExecutor` shutdown hook | `ha: graceful shutdown drains in-flight executions` |
| 3 | Pod termination releases unclaimed jobs for other pods | Termination hook verifies job unlock | `ha: remaining jobs unlocked on pod shutdown` |
| 4 | Health probes respond correctly during startup, live, and when DB is down | `HealthContributor` tests | `ha: liveness, readiness, startup probes reflect engine state` |

---

## Gate 14: Contract Regression Testing

**Goal:** API contracts continue to match spec section 7 exactly. Request/response schemas, status codes, and error envelope are regression-verified after all endpoints exist.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | OpenAPI spec includes every endpoint implemented in Gates 3-6 | Snapshot or schema validation against `/v3/api-docs` | `contract: verify OpenAPI includes all workflow endpoints` |
| 2 | All endpoints still return uniform envelope (`{data, error}`) | Cross-controller REST-assured tests | `contract: verify uniform JSON response envelope` |
| 3 | Each endpoint returns correct status codes from common status codes table | REST-assured or `WebTestClient` tests per endpoint | `contract: verify status codes match spec` |
| 4 | Error responses include `code` and `message` fields | `GlobalExceptionHandler` maps exceptions to error codes | `contract: error responses include structured code and message` |

---

## Gate 15: BPMN Functional Tests

**Goal:** End-to-end workflow scenarios covering the complete lifecycle — deploy, start, complete tasks, verify completion.

| Iteration | Test | Code | Commit message |
|-----------|------|------|----------------|
| 1 | Simple linear workflow: deploy → start → complete user task → instance completes | BPMN with single user task, Testcontainers, `@SpringBootTest` | `e2e: linear workflow deploys, starts, completes` |
| 2 | Parallel gateway workflow: multiple user tasks complete in any order | BPMN with parallel gateway, two user tasks | `e2e: parallel gateway workflow completes all branches` |
| 3 | Exclusive gateway workflow: condition routes to correct branch | BPMN with `xor` gateway driven by process variable | `e2e: exclusive gateway routes by process variable` |
| 4 | Timer boundary event escalates task after timeout | BPMN with timer on user task, `ClockTestUtil` to advance time | `e2e: timer boundary event escalates timed-out task` |
| 5 | Service task → user task → complete: full lifecycle with HTTP call | MockWireMock server for .NET API, verify call and response mapping | `e2e: service task + user task full lifecycle` |

---

## Execution Rules

1. **Order**: Gates are sequential within a phase. 0 → 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10 → 11 → 12 → 13 → 14 → 15.
2. **Iteration limit**: 5 attempts per gate. If all 5 fail, stop and reassess (design gap, missing dependency, incorrect approach).
3. **Commit discipline**: Commit at red-test checkpoints when the failing test is useful context, and at each green gate. Squash or clean up WIP commits before opening a pull request.
4. **Test categories**: Use `@Tag("unit")` for pure unit tests, `@Tag("integration")` for Testcontainers/SQL Server tests, `@Tag("e2e")` for full lifecycle tests.
5. **Recovery**: If a gate cannot pass, the last passing commit from the previous gate is the rollback point.
