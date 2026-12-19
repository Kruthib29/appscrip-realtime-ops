# Real-Time Operations Backend

Requires Java 17 or newer and Maven 3.9+. From this directory run `mvn spring-boot:run`.
Run tests with `mvn test`. The service listens on port 8080.

## Batch ingestion

Send a JSON array to `POST /api/v1/events/batch` with content type `application/json`.

```json
[
  {
    "eventId": "evt-001",
    "deviceId": "sensor-01",
    "eventType": "READING",
    "deviceTimestamp": "2026-12-18T12:00:00Z",
    "payload": { "temperature": 92.5 }
  }
]
```

The response contains `acceptedCount` and `duplicateCount`. Event IDs are unique across batches. Unknown devices are registered automatically. The latest device timestamp determines last-seen time.

Events are evaluated asynchronously after the batch commits. Enabled threshold and event-type rules evaluate incoming events. Offline rules also run periodically against device last-seen times. The default check interval is 5 seconds and can be set with `ops.offline-check-delay-ms`. Matching active incidents are updated and new incidents receive one pending outbox entry. Offline checks count each matching evaluation as an occurrence.

## Read endpoints

- `GET /api/v1/devices`
- `GET /api/v1/incidents`
- `GET /api/v1/rules`
- `GET /api/v1/evaluations`
- `GET /actuator/health`

List endpoints accept Spring Data pagination parameters such as `page=0&size=20`.

The H2 console is at `/h2-console`. Use JDBC URL `jdbc:h2:mem:opsdb`, user `sa`, and an empty password. Data is in memory and is lost when the application stops. The two default rules are seeded on startup.

## Live updates

Subscribe to `GET /api/v1/stream` using the browser's `EventSource`. Events are named `NEW_EVENT`, `INCIDENT_UPDATED`, `DEVICE_STATUS`, and `OUTBOX_UPDATED`. Each JSON message contains `type` and `data`. Fetch the dashboard snapshot after reconnecting to refresh the current state. The stream does not replay missed messages.

## Dashboard and management

- `GET /api/v1/dashboard/snapshot` returns devices, the latest 50 events, incidents, rules, the latest 30 evaluations, outbox entries, ingestion errors, and summary counts. `openIncidents` counts incidents in the OPEN state.
- `POST /api/v1/rules` accepts a rule object, for example `{"name":"High pressure","ruleType":"THRESHOLD","metricKey":"pressure","operator":">","thresholdValue":100}`. Rules default to enabled. EVENT_TYPE rules require `targetEventType` and OFFLINE rules require a positive `offlineTimeoutSeconds`.
- `PATCH /api/v1/rules/{id}/toggle` flips the rule's enabled state.
- `PATCH /api/v1/incidents/{id}/acknowledge` and `PATCH /api/v1/incidents/{id}/resolve` update incident status. Resolving sets `resolvedAt`.

## Notification retries and recovery

The worker checks for due notifications every 10 seconds. Delivery is simulated. Set `POST /api/v1/admin/notifications/simulate-failure?fail=true` to simulate an outage and use `fail=false` to restore delivery. Failed attempts are retried up to five times, with the next attempt scheduled after 10 seconds multiplied by the retry count.

Startup asynchronously re-evaluates PENDING events. The default in-memory database loses its contents when the process stops. To retain pending events across restarts, run with the optional persistent profile from `backend/`.

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=persistent
```

This profile stores H2 data under `data/`. CORS is open for local frontend development.
