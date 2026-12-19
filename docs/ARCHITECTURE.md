# Architecture

## Components

```text
+------------------+     HTTP JSON batch     +----------------------+
| Java simulator   | ----------------------> | Spring Boot API      |
| devices + buffer |                         | ingestion            |
+------------------+                         +----------+-----------+
                                                       |
                                              save PENDING events
                                                       |
                                                       v
                                             +----------------------+
                                             | H2 / JPA             |
                                             | events, devices,     |
                                             | rules, incidents,    |
                                             | logs, outbox         |
                                             +----------+-----------+
                                                        ^
                                                        |
                                             +----------+-----------+
                                             | Async rule evaluator |
                                             | offline scheduler    |
                                             | outbox retry worker  |
                                             +----------+-----------+
                                                        |
                                                 committed updates
                                                        v
+------------------+     SSE named events    +----------------------+
| React dashboard  | <---------------------- | Stream subscriptions |
| snapshot + live  | ---- HTTP API calls --->| Spring Boot API      |
+------------------+                         +----------------------+
```

The API and workers run in the same Java process. The simulator and browser are separate programs. The dashboard requests a snapshot on connection and reconnection, then applies live updates. It also refreshes snapshots periodically for audit logs and processing statuses.

## Event format

The batch endpoint accepts a JSON array. Each event needs an ID, device ID, type and ISO-8601 timestamp. Payload fields depend on the device.

```json
[
  {
    "eventId": "d351d22b-b73f-47c5-bd96-a72ab930043a",
    "deviceId": "sensor-blr-01",
    "eventType": "READING",
    "deviceTimestamp": "2026-12-18T12:00:00Z",
    "payload": { "temperature": 32.5, "battery": 91 }
  }
]
```

The backend records its own ingestion time. The response reports `acceptedCount` and `duplicateCount`. Malformed JSON and invalid fields produce HTTP 400 and an ingestion error log. Raw request logging is limited to the cached first 1 MiB, and malformed parsing may stop reading earlier.

## HTTP batches and SSE

Devices send batches to `POST /api/v1/events/batch`. Batching reduces the number of HTTP requests during replay. The browser connects to `GET /api/v1/stream` with EventSource. SSE carries server-to-browser updates named `NEW_EVENT`, `INCIDENT_UPDATED`, `DEVICE_STATUS` and `OUTBOX_UPDATED`. Each message contains a `type` and `data`. Browser actions use normal HTTP endpoints.

The stream is held in memory and has no replay cursor. A reconnecting browser fetches `GET /api/v1/dashboard/snapshot` to recover the current state. SSE does not report every evaluation status change, so the dashboard also refreshes periodically.

## Duplicate and out-of-order events

Each generated event gets a UUID. Retrying a batch keeps its original IDs. The API skips IDs already stored, and a database unique constraint protects event IDs. The current ingestion service serializes batches within one JVM. Concurrent submissions to separate instances can still cause a uniqueness conflict and need a coordinated insert strategy for production.

The device's last-seen time is the maximum device timestamp received so far. An older event is still stored and evaluated, but it cannot move last-seen backward. Rules process arrivals asynchronously, so evaluation order can differ from device timestamp order. Device clock errors can affect offline detection.

## Offline buffering

The simulator sends an initial reading, then keeps `sensor-blr-02` readings in a local in-memory list for 15 seconds. It adds an older delayed reading and sends the list in one batch after reconnecting. The buffer is lost if the simulator exits. The default offline rule uses a 30-second timeout, so a 15-second simulated disconnection alone does not normally mark the device OFFLINE.

A scheduled backend check compares last-seen with enabled offline rule timeouts. Newer readings can return a device to ONLINE. Offline checks currently evaluate every matching device on each run, which can increase an incident's occurrence count repeatedly.

## Rules and incidents

Accepted events are stored as PENDING. After the batch commits, asynchronous evaluation checks enabled threshold, event-type and offline rules. Each evaluation records its result and reason. A matching rule finds an OPEN or ACKNOWLEDGED incident for the same device and rule. It increments the occurrence count when one exists. Otherwise it creates an OPEN incident and a PENDING outbox entry. Resolving an incident allows a later match to create a new one.

The temperature demo sends five readings at 92.5 against the seeded threshold of 80. With no existing active incident, this creates one incident with count 5. Repeating the demo increments that incident. Other senders or offline checks may affect counts in a shared environment.

## Restarts and notification outages

At application readiness, an asynchronous recovery task re-evaluates stored PENDING events. The default in-memory H2 database disappears when the process stops. Use the `persistent` profile to retain data across local restarts. FAILED events are not automatically retried by the recovery task.

The outbox worker checks for due PENDING and FAILED entries every 10 seconds. Simulated delivery marks an entry SENT. A failure increments `retryCount`, marks it FAILED, and schedules the next attempt after `10 seconds × retryCount`. Entries with five failures remain FAILED and are no longer selected. The outage toggle controls the simulated service in the current process.

There is no real webhook integration or durable broker in this project. A real external send can succeed before a database commit fails, so delivery may be repeated. Consumers should use an idempotency key such as the outbox ID. The current worker and SSE subscriptions are local to a process.
