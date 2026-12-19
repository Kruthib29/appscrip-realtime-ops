# Deployment guide

## Local database options

The default H2 URL is `jdbc:h2:mem:opsdb`. It is convenient for short demos. For data that survives a local restart, start the backend with

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=persistent
```

The persistent profile uses a file under `backend/data/` when started from that directory.

## Move to PostgreSQL or MySQL

1. Create a database on the chosen server and add its JDBC driver to `backend/pom.xml` with runtime scope. PostgreSQL uses `org.postgresql:postgresql`. MySQL uses `com.mysql:mysql-connector-j`. Spring Boot manages compatible driver versions.
2. Set the Spring datasource properties for that environment. For PostgreSQL, the following environment variables illustrate the format in PowerShell.

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5432/opsdb"
$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME = "org.postgresql.Driver"
$env:SPRING_DATASOURCE_USERNAME = "ops_user"
$env:SPRING_DATASOURCE_PASSWORD = "<database-password>"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "update"
```

For MySQL use `jdbc:mysql://localhost:3306/opsdb` and `com.mysql.cj.jdbc.Driver`. Supply credentials through the deployment environment. The default H2 properties otherwise remain active.

3. Start the backend and verify health, rule seeding, ingestion and the dashboard. The `update` setting is useful for a trial database. For production, introduce versioned schema migrations and use schema validation at startup. Review column types and indexes for the selected database.
4. Move existing data with a separate export/import process if needed. Changing the connection URL does not copy H2 records.

## Run with Docker

These examples use Docker Desktop and PowerShell from the repository root. Run each command in a separate terminal. They mount the source directory into development containers.

```powershell
docker run --rm -it -p 8080:8080 --mount "type=bind,source=$($PWD.Path),target=/workspace" -v ops-maven-cache:/root/.m2 -w /workspace/backend maven:3.9-eclipse-temurin-17 mvn spring-boot:run
```

```powershell
docker run --rm -it -p 5173:5173 --mount "type=bind,source=$($PWD.Path),target=/workspace" -v ops-frontend-modules:/workspace/frontend/node_modules -w /workspace/frontend node:22 sh -c "npm install && npm run dev -- --host 0.0.0.0"
```

Open http://localhost:5173 in the host browser. The browser reaches the published backend at `http://localhost:8080`.

```powershell
docker run --rm -it -e OPS_BASE_URL=http://host.docker.internal:8080 --mount "type=bind,source=$($PWD.Path),target=/workspace" -v ops-maven-cache:/root/.m2 -w /workspace/simulator maven:3.9-eclipse-temurin-17 mvn compile exec:java "-Dexec.args=--demo"
```

Docker Desktop provides `host.docker.internal` for the simulator container. On Linux, add `--add-host=host.docker.internal:host-gateway` to the simulator command. The commands use the default in-memory database. Use a persistent database for data that must survive container removal.

## Monitoring

- Check `GET /actuator/health` for application and database health.
- Read the backend console logs for evaluation failures and notification retry attempts. A simulated outage produces warning logs.
- Use the dashboard's audit tabs for evaluation reasons, outbox status and rejected payloads.
- Watch event volume, pending outbox age, failed deliveries and processing delays as the system grows. Add metrics and log collection for a production deployment.

## Scale beyond one process

The current application runs ingestion, evaluation, scheduled checks and SSE in one process. To scale, introduce a shared database and a broker such as Kafka or RabbitMQ.

1. Publish accepted events through a durable mechanism after committing them. A transactional outbox can bridge the database and broker. Define event IDs and consumer retry behavior.
2. Run multiple consumers that process broker messages. Make processing idempotent, and coordinate incident updates for the same device and rule with database locking or equivalent constraints.
3. Use coordinated claims or leases for scheduled work. Ensure two workers cannot independently send the same outbox entry. Real delivery still needs an idempotency key because a process can stop after sending and before recording success.
4. Distribute committed updates to every SSE instance through a shared channel. Reconnecting clients should refresh their snapshot. Add a replay mechanism if clients must receive every update.
5. Monitor consumer lag, retry counts, failed messages, outbox age and database contention. Test restarts and duplicate delivery before increasing worker counts.

The existing in-memory simulator buffer and process-local outage toggle are intended for demonstrations. The current ingestion synchronization and SSE subscriber list do not coordinate across instances.
