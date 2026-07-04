# Flowable Workflow Service
## Software Architecture & Design Specification (Draft)

> Version: 0.4

---

# Table of Contents

1. Introduction
2. Goals
3. Scope
4. Architecture Principles
5. Technology Stack
6. High-Level Architecture
7. API Surface
8. Authentication
9. Authorization
10. Workflow Assignment
11. Service Task Integration
12. BPMN Modeling Conventions
13. Error Handling & Retry
14. Transaction & Saga Model
15. Workflow Deployment
16. Database
17. Configuration & Environment
18. Monitoring
19. High Availability
20. Future Enhancements

# 1. Introduction

The Flowable Workflow Service is a centralized workflow orchestration platform. It executes BPMN workflows while delegating business logic to external .NET services.

# 2. Goals

- Centralized workflow management
- Workflow versioning
- Independent workflow deployment
- Stateless runtime
- Enterprise security
- Reusable workflow templates

# 3. Scope

Included:

- BPMN execution
- User Tasks
- Service Tasks
- Timers
- Approval workflows
- Workflow history

Excluded:

- Business logic
- Business data
- Authoritative identity management
- Reporting

Identity data is consumed from JWT claims and, where needed, external enterprise identity providers. The Workflow Service does not own employee, group, or membership lifecycle.

# 4. Architecture Principles

1. Flowable orchestrates only.
2. Business logic remains in .NET.
3. Business data remains in business databases.
4. BPMN deployment is independent of application deployment.
5. Running instances are isolated from new workflow versions.

# 5. Technology Stack

| Component | Technology |
|-----------|------------|
| Java | JDK 21 |
| Framework | Spring Boot 4.x |
| Workflow Engine | Flowable 8.x |
| Database | SQL Server 2022 |
| Authentication | JWT Bearer |
| Authorization | Group claims |
| API | REST / OpenAPI |
| Observability | OpenTelemetry |
| Containerization | Docker / Kubernetes / OpenShift |
| Build | Maven |

# 6. High-Level Architecture

```text
.NET Applications
        |
        | REST + JWT
        v
Flowable Workflow Service
        |
 HTTP Service Tasks
        |
        v
.NET Business APIs

Flowable Runtime --> SQL Server
```

# 7. API Surface

The service exposes REST endpoints under `/api/v1/workflow`.

All API contracts MUST be published through OpenAPI. Endpoints that return lists MUST support `page`, `size`, and deterministic sorting. APIs that create or mutate workflow state MUST return stable error codes and SHOULD support an `Idempotency-Key` header for safe client retries.

## Deployments

| Method | Path | Description |
|--------|------|-------------|
| POST | `/deployments` | Deploy a BPMN resource. Creates a new workflow version. |
| GET | `/deployments` | List deployments. |
| GET | `/deployments/{id}` | Get deployment details. |

Deployment request uses `multipart/form-data`:

| Field | Required | Description |
|-------|----------|-------------|
| `file` | Yes | BPMN 2.0 XML resource. |
| `processDefinitionKey` | Yes | Immutable logical workflow key. |
| `metadata` | No | JSON deployment metadata such as owner group, description, and rollout notes. |

Deployment response:

```json
{
  "deploymentId": "dep-123",
  "processDefinitionKey": "OrderApproval",
  "processDefinitionVersion": 4,
  "status": "ACTIVE",
  "deployedAt": "2026-07-04T10:10:00Z"
}
```

## Process Instances

| Method | Path | Description |
|--------|------|-------------|
| POST | `/instances` | Start a new process instance by process definition key. |
| GET | `/instances` | List running instances with filters (status, key, initiator). |
| GET | `/instances/{id}` | Get instance state and variables. |
| DELETE | `/instances/{id}` | Delete (cancel) a running instance. |

Start instance request:

```json
{
  "processDefinitionKey": "OrderApproval",
  "processDefinitionVersion": null,
  "businessKey": "ORD-0042",
  "variables": {
    "approverLanId": "A5201835",
    "amount": 1500.00
  }
}
```

Start instance response:

```json
{
  "id": "proc-123",
  "processDefinitionKey": "OrderApproval",
  "processDefinitionVersion": 4,
  "businessKey": "ORD-0042",
  "status": "RUNNING",
  "startedAt": "2026-07-04T10:15:30Z"
}
```

## Tasks

| Method | Path | Description |
|--------|------|-------------|
| GET | `/tasks` | List tasks assigned to a user or group. |
| GET | `/tasks/{id}` | Get task details including form data. |
| POST | `/tasks/{id}/complete` | Complete a user task with variables. |
| POST | `/tasks/{id}/claim` | Claim a task. |
| POST | `/tasks/{id}/unclaim` | Release a claimed task. |

Complete task request:

```json
{
  "variables": {
    "approved": true,
    "comments": "Approved"
  }
}
```

Complete task response:

```json
{
  "taskId": "task-123",
  "processInstanceId": "proc-123",
  "status": "COMPLETED",
  "completedAt": "2026-07-04T10:20:00Z"
}
```

## History

| Method | Path | Description |
|--------|------|-------------|
| GET | `/history/instances` | Query completed and terminated instances. |
| GET | `/history/instances/{id}` | Get full audit trail for an instance. |
| GET | `/history/tasks` | Query completed tasks. |

## Administration

Administrative endpoints are restricted to workflow administrators.

| Method | Path | Description |
|--------|------|-------------|
| POST | `/instances/{id}/retry` | Retry a failed instance or failed async job after the underlying issue is fixed. |
| POST | `/instances/{id}/terminate` | Terminate an instance and record an audit reason. |
| GET | `/admin/dead-letter-jobs` | List failed jobs requiring intervention. |
| POST | `/admin/dead-letter-jobs/{jobId}/retry` | Move a dead letter job back to the executable job queue. |

Terminate request:

```json
{
  "reason": "Duplicate request submitted by upstream application."
}
```

Retry response:

```json
{
  "processInstanceId": "proc-123",
  "jobId": "job-456",
  "status": "RETRY_SCHEDULED"
}
```

All endpoints require a JWT Bearer token. Responses follow a uniform envelope:

```json
{
  "data": { ... },
  "error": null
}
```

Error responses:

```json
{
  "data": null,
  "error": {
    "code": "INSTANCE_NOT_FOUND",
    "message": "Process instance {id} does not exist."
  }
}
```

## Common Status Codes

| Status | Usage |
|--------|-------|
| 200 | Successful query or mutation. |
| 201 | Process instance or deployment created. |
| 202 | Retry or termination accepted for asynchronous processing. |
| 400 | Invalid request or invalid workflow variables. |
| 401 | Missing or invalid JWT. |
| 403 | Authenticated user is not allowed to perform the action. |
| 404 | Deployment, instance, task, or job not found. |
| 409 | State conflict such as completing an already completed task. |
| 500 | Unexpected service failure. |

## API Versioning

| Principle | Rule |
|-----------|------|
| Current version | `/api/v1/` is the stable version. |
| Breaking changes | Removing fields, changing request semantics, or altering response contract requires a new version (`/api/v2/`). |
| Additive changes | New endpoints and new optional fields are backward-compatible within v1. |
| Deprecation window | Old API versions are supported for at least 6 months after deprecation. |
| Deprecation signal | Deprecated versions return a `Sunset` response header with the planned removal date. |

# 8. Authentication

- JWT Bearer authentication
- Validate issuer, audience, signature and expiry
- User identity from `sub`
- Signing keys are loaded from the configured JWKS endpoint and cached with key rotation support.
- Service-to-service clients use JWT client credentials tokens with a dedicated audience for the Workflow Service.
- User-facing APIs MUST NOT accept unsigned tokens, opaque tokens, or tokens issued for another audience.

# 9. Authorization

Authorization is based on JWT group claims.

Example:

```json
{
  "sub":"A5201835",
  "groups":[
    "GRP00000123",
    "GRP00000124"
  ]
}
```

## Permission Rules

| Action | Required authorization |
|--------|------------------------|
| Deploy BPMN | Member of configured workflow administrator group. |
| Start process instance | Authenticated user with permission for the process definition key. |
| View process instance | Initiator, assigned participant, candidate group member, or administrator. |
| Cancel process instance | Initiator, configured process owner group, or administrator. |
| View task | Assignee, candidate user, candidate group member, or administrator. |
| Claim task | Candidate user or candidate group member. |
| Complete task | Current assignee or administrator. |
| View history | Same visibility rules as the original instance, unless overridden by administrator policy. |
| Retry or terminate failed instance | Administrator only. |

Process-definition permissions are configured outside BPMN and keyed by process definition key. The service evaluates authorization before calling Flowable APIs so unauthorized users cannot infer hidden task or instance details.

# 10. Workflow Assignment

Supported assignment types:

| Type | Example |
|------|---------|
| Fixed User | A5201835 |
| Fixed Group | GRP00000123 |
| Dynamic User | ${approverLanId} |
| Dynamic Group | ${approvalGroup} |

Example:

```xml
<userTask flowable:assignee="A5201835"/>
```

```xml
<userTask flowable:candidateGroups="GRP00000123"/>
```

# 11. Service Task Integration

Preferred:

```text
Flowable
   |
HTTP Service Task
   |
.NET API
```

Avoid embedding business logic in Java delegates. Use `flowable:http` service tasks with request/response variable mapping.

Outbound HTTP targets MUST be restricted to configured allowlisted hosts. Service task calls use service-to-service credentials; user JWTs are not forwarded to .NET APIs unless an explicit token-exchange policy is configured for that workflow.

## Request Structure

Service tasks send a POST request to the configured .NET endpoint with:

```json
{
  "processInstanceId": "abc-123",
  "businessKey": "ORD-0042",
  "variables": {
    "approverLanId": "A5201835",
    "amount": 1500.00
  }
}
```

Required outbound headers:

| Header | Purpose |
|--------|---------|
| `traceparent` | W3C trace context propagated from the workflow request or generated by the service. |
| `X-Correlation-Id` | Stable request correlation ID for logs and support. |
| `X-Process-Instance-Id` | Current Flowable process instance ID. |
| `Idempotency-Key` | Stable key for repeatable service task retries. |
| `Authorization` | Service-to-service bearer token or exchanged user token, depending on policy. |

The idempotency key MUST remain stable across retries of the same service task execution.

## Response Mapping

The HTTP response body is written to a process variable specified in the BPMN `flowable:resultVariable` attribute. Non-2xx responses trigger the error handling path (see section 13).

Response payloads SHOULD contain only workflow-relevant data. Large documents, binary content, and authoritative business records remain in business systems and are referenced by ID.

# 12. BPMN Modeling Conventions

## Process Definition Identifiers

Use PascalCase with a domain prefix:

| Recommended | Avoid |
|-------------|-------|
| `OrderApproval` | `order_approval_v3_final` |
| `ExpenseReport` | `expense-report-2024` |
| `LeaveRequest` | `lr_001` |

Process definition keys are immutable once deployed to production. A key change is equivalent to creating a new workflow.

## Activity Identifiers

Use PascalCase with an element-type prefix for clarity in history and monitoring:

| Element | Pattern | Example |
|---------|---------|---------|
| Service Task | `ServiceTask_{Name}` | `ServiceTask_ValidateOrder` |
| User Task | `UserTask_{Name}` | `UserTask_ManagerApproval` |
| Timer | `Timer_{Purpose}` | `Timer_Reminder` |
| Gateway | `Gateway_{Condition}` | `Gateway_AmountExceedsLimit` |
| Boundary Event | `Catch_{EventType}_{Reason}` | `Catch_Error_ValidationFailed` |

Keep activity IDs stable across model revisions so the history audit trail remains readable.

## Variable Naming

- Use `camelCase`: `approverLanId`, `approvalAmount`, `submittedDate`
- Process-level variables: workflow-relevant data only (business keys, references, decisions)
- Task-level variables: form output and task-specific state scoped to the task
- Avoid storing large objects (>1 MB), binary content, or authoritative business records as process variables — store a reference ID instead
- Namespace variable names by domain where conflict is possible: `order.totalAmount`, `expense.totalAmount`

## File & Directory Structure

```
workflows/
  order-approval/
    order-approval.bpmn20.xml
    order-approval.png
  expense-report/
    expense-report.bpmn20.xml
  leave-request/
    leave-request.bpmn20.xml
```

Each workflow lives in its own directory named after the process definition key. The BPMN file uses the same name as its directory. Supporting files (diagrams, form definitions) co-locate in the same directory.

## Async Guidance

| Scenario | Recommendation |
|----------|---------------|
| Service Task calling an external HTTP endpoint | `flowable:asyncBefore="true"` — failures become retryable jobs |
| Service Task performing in-process computation or validation | Synchronous — no async marker needed |
| User Task / Receive Task | Naturally async (wait state) — no explicit marker needed |
| Any activity before a boundary event | Leave synchronous unless calling an external system. Async changes transaction boundaries and may break error event attachment. |

## Boundary Event Patterns

| Event Type | When to Use |
|------------|-------------|
| Error boundary | Expected business failures: validation rejected, resource not found, business rule violation. Map to BPMN error codes. |
| Timer boundary | SLA enforcement on User Tasks: escalate if not completed within threshold. |
| Signal boundary | Cross-process coordination only. Avoid for intra-process routing. |

# 13. Error Handling & Retry

## Service Task Failures

When a Service Task HTTP call to a .NET API fails (network error, timeout, non-2xx status):

| Failure Type | Default Behavior | Configurability |
|---|---|---|
| Timeout (>30s) | Retry up to 3 times with exponential backoff (1s, 4s, 16s) | Timeout and retry count configurable per task |
| 4xx Client Error | No retry. Instance is marked failed by the Workflow Service error policy unless a BPMN boundary event handles the mapped error. | BPMN error boundary event can catch specific status codes |
| 5xx Server Error | Retry up to 3 times with exponential backoff. | Retry count configurable per deployment |
| Network / DNS failure | Retry up to 3 times. | Same backoff config |

## Error Events in BPMN

BPMN models SHOULD define error boundary events on Service Tasks to handle business-level failures:

```xml
<serviceTask id="validateOrder" flowable:http="...">
  <extensionElements>
    <flowable:httpRequestInterceptor implementationClass="com.example.TimeoutInterceptor"/>
  </extensionElements>
</serviceTask>
<boundaryEvent id="catchValidateError" attachedToRef="validateOrder">
  <errorEventDefinition errorRef="VALIDATION_FAILED"/>
</boundaryEvent>
```

## Dead Letter & Suspension

After exhausting retries:

1. The failed async job moves to Flowable's dead letter job table.
2. The Workflow Service applies a custom error policy that records the instance as `FAILED` and, when `flowable.dead-letter.auto-suspend=true`, suspends the process instance to prevent silent partial progress and signal that operator attention is required.
3. A monitoring alert fires (see section 18).
4. Recovery requires manual intervention through the admin API:
   - `POST /instances/{id}/retry` — resume the instance and retry the failed job
   - `POST /instances/{id}/terminate` — terminate the instance with an audit reason
   - `POST /admin/dead-letter-jobs/{jobId}/retry` — retry a specific dead letter job directly

`FAILED` is a Workflow Service status derived from Flowable runtime and dead letter job state. It is not a separate Flowable engine lifecycle state.

## Job (Timer) Failures

Flowable job executor retries failed timer jobs. After exhausting retries the job is moved to a dead letter table and an alert fires. Timer failures do not suspend the process instance unless the timer is attached to a boundary event that is the only active path.

# 14. Transaction & Saga Model

## Process Engine Transactions

Flowable commits a database transaction when execution reaches a persisted wait state such as a User Task, Receive Task, timer, or async continuation. A synchronous Service Task is not automatically a wait state; it participates in the surrounding engine transaction unless the BPMN model marks the activity with async behavior such as `flowable:async="true"` or `flowable:asyncBefore="true"`.

```text
Synchronous:
Start --> [Service Task] --> [User Task] --> End
          same tx           tx commit      tx commit

Async before service task:
Start --> [Async Job] --> [Service Task] --> [User Task] --> End
          tx commit        job tx          tx commit      tx commit
```

## Implications

- External side effects (.NET API calls) cannot be rolled back by Flowable.
- Each Service Task invocation must be idempotent or safe to repeat.
- If a .NET API partially succeeds before Flowable commits, a rollback at the Flowable level does NOT undo the .NET side effect.
- Service Tasks that call external systems SHOULD be modeled async so failures are captured as retryable jobs rather than rolling back an unrelated request transaction.

## Compensation

Long-running workflows requiring rollback across multiple .NET services MUST model compensation using BPMN compensation events:

```xml
<serviceTask id="deductInventory" flowable:http="..."/>
<boundaryEvent id="compensateDeduct" attachedToRef="deductInventory">
  <compensateEventDefinition/>
</boundaryEvent>
<serviceTask id="reverseDeduct" isForCompensation="true" flowable:http="..."/>
```

Compensation handlers in .NET MUST be idempotent. The compensating call follows the same retry rules as section 13.

## Saga Guidance

For workflows spanning multiple .NET services:

1. Each Service Task should be designed as a saga step with a corresponding compensation handler in .NET.
2. Use BPMN sub-processes with compensation boundaries to group related operations.
3. Avoid long-lived engine transactions — if workflow logic runs longer than a few seconds outside of wait states, it should be restructured into smaller steps.

# 15. Workflow Deployment

- Deploy BPMN independently
- New deployments create new workflow versions
- Existing instances remain on existing version
- New process instances start on the latest active version unless the start request explicitly pins a process definition version.
- Deployments MUST be validated before activation: BPMN parse, required service task configuration, authorization metadata, and outbound host allowlist.
- Process definition keys are immutable logical identifiers. Version changes are represented through Flowable deployment versions, not renamed process keys.
- Migration of running instances between versions is out of scope for the initial release and requires an explicit migration plan.

# 16. Database

SQL Server stores:

- Runtime (active executions, variables, tasks)
- History (completed instances, audit logs)
- Jobs (timers, async continuations)
- Deployments (BPMN resources, images)
- Workflow variables and engine metadata

Business data remains in application databases.

The Workflow Service does not use SQL Server as the authoritative source for users, groups, or memberships. Group membership is evaluated from JWT claims at request time. If future performance requirements require identity caching, that cache MUST be read-through, time-bound, and owned as derived data only.

## Table Naming

| Scope | Prefix | Example |
|-------|--------|---------|
| Flowable engine tables | `ACT_*` (stock names, unchanged) | `ACT_RU_EXECUTION`, `ACT_HI_PROCINST` |
| Custom service tables | `wf_` | `wf_audit_log`, `wf_outbox`, `wf_deployment_metadata` |

Custom tables use the `wf_` prefix to distinguish them from Flowable engine tables and business application tables.

## Connection Management

- HikariCP connection pool
- Pool size: 10-50 per instance, tuned via configuration
- Statement timeout: 30s
- Transaction timeout: 60s

## Archival

- History data older than 90 days is candidate for archival
- Archival job runs daily (configurable schedule)
- Archived records moved to `flowable_history_archive` table set
- Retention periods are configurable per environment and must satisfy audit and regulatory requirements.

# 17. Configuration & Environment

## Spring Boot Profiles

| Profile | Purpose |
|---------|---------|
| `dev` | Local development. H2 or local SQL Server. Verbose logging. |
| `staging` | Pre-production validation. Connected to staging .NET APIs. |
| `prod` | Production. Readiness probes, production alerts, managed secrets. |

## Configuration Sources

Ordered by precedence (higher wins):

1. Environment variables (Kubernetes secrets or ConfigMap)
2. Profile-specific `application-{profile}.yml`
3. Default `application.yml`

## Key Configuration Properties

| Property | Source | Example |
|----------|--------|---------|
| `spring.datasource.url` | Secret (env var) | `jdbc:sqlserver://host:1433;databaseName=flowable` |
| `spring.datasource.username` | Secret (env var) | `flowable_svc` |
| `spring.datasource.password` | Secret (env var) | resolved at runtime |
| `flowable.jwks-uri` | ConfigMap | `https://auth.example.com/.well-known/jwks.json` |
| `flowable.service-task.allowlist` | ConfigMap | `["api.example.com", "internal-gateway:8080"]` |
| `flowable.dead-letter.auto-suspend` | ConfigMap | `true` |

Secrets that require rotation (database credentials, service-to-service tokens) MUST NOT be hardcoded in configuration files. Runtime secret resolution uses environment variables or mounted secret volumes.

## Feature Flags

Workflow-level feature flags MAY be used for gradual rollout of new workflow versions:

```yaml
flowable:
  features:
    new-approval-flow: true     # enabled in staging, gradual rollout in prod
    dmn-integration: false      # disabled until DMN engine is available
```

Feature flag state is resolved at deployment time, not per-process-instance.

# 18. Monitoring

## Service Level Objectives

| Metric | Target |
|--------|--------|
| Uptime | 99.5% |
| p95 API response time (task operations) | < 5s |
| p95 Service Task workflow overhead | < 500ms excluding downstream .NET API latency |
| p95 downstream .NET API latency for Service Tasks | < 5s per contracted endpoint |

Alert thresholds are calibrated to warn before SLA boundaries are breached.

## OpenTelemetry Signals

| Signal | Detail |
|--------|--------|
| Traces | Span per process instance. Sub-spans per activity execution (Service Task, User Task, Timer). Trace context propagated to .NET via HTTP headers. |
| Metrics | Active instance count, instance start rate, task completion rate, Service Task duration (p50/p95/p99), error rate by error type, job executor queue depth, dead letter count. |
| Logs | Structured JSON logs. Each log line carries `processInstanceId`, `activityId`, `tenantId`. |

Trace propagation uses W3C `traceparent` and `tracestate` headers. Logs MUST include `correlationId` when available and MUST redact JWTs, secrets, personal data, and large workflow variables. Metric labels must avoid high-cardinality values such as raw process instance IDs or business keys.

## Health Probes

| Endpoint | Purpose |
|----------|---------|
| `/actuator/health/liveness` | Kubernetes liveness — JVM and engine responsive |
| `/actuator/health/readiness` | Kubernetes readiness — database connection ok |
| `/actuator/health/startup` | Kubernetes startup — engine initialized and accepting traffic |

## Alerts

| Condition | Severity | Action |
|-----------|----------|--------|
| Dead letter count > 0 | Critical | Pager |
| Service Task error rate > 5% over 5 min | Warning | Investigation |
| Active instance count > threshold | Info | Scaling review |

# 19. High Availability

## Architecture

- Stateless Flowable instances behind a load balancer
- Horizontal scaling — add or remove pods without coordination
- SQL Server high availability is provided by the platform database service, such as Always On Availability Groups or managed SQL HA.
- Regular transaction log backups and point-in-time recovery are required.
- Target RTO: 60 minutes. Target RPO: 15 minutes. Production deployments with stricter business requirements must define a stronger database HA profile before go-live.

## Instance Sizing

| Environment | Pods | CPU per pod | Memory per pod |
|-------------|------|-------------|----------------|
| Staging | 1-2 | 1 CPU | 2 GB |
| Production | 2-4 | 2 CPU | 4 GB |

Baseline values. Adjust under load based on job executor queue depth and API response times.

## Job Executor in a Multi-Pod Deployment

Flowable's job executor uses locking via the runtime job tables so a job is normally acquired by one pod at a time. This prevents concurrent execution under normal operation, but retries, crashes, lock expiry, and external HTTP side effects can still produce repeated attempts. Service Tasks that call external systems must remain idempotent. Pods do not need a separate scheduler coordination mechanism.

## Graceful Shutdown

When a pod is terminated (scale-down, rolling update, or node drain):

1. Kubernetes sends `SIGTERM`.
2. Spring Boot deregisters the pod from the load balancer.
3. The embedded Flowable engine stops accepting new jobs.
4. In-flight activity executions and active HTTP service task calls complete within a configurable grace period (default: 30s).
5. After the grace period, remaining jobs are unlocked and picked up by other pods via the pessimistic locking mechanism.

# 20. Future Enhancements

- DMN
- Dynamic forms
- Kafka integration
- Workflow migration
- Analytics dashboard
