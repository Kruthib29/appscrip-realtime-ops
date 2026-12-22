# Real-Time Fleet Operations Platform

A small full-stack operations console for device telemetry, rule evaluation, incidents and notification retries. The Spring Boot API stores data in H2 by default, the React dashboard receives live updates over SSE, and the Java simulator generates sample traffic.

## Repository layout

- `backend/` — Spring Boot 3, Java 17, Maven and Spring Data JPA
- `frontend/` — React, Vite and Tailwind CSS dashboard
- `simulator/` — standalone Java 17 HTTP device simulator
- `docs/` — architecture and deployment guides

## Prerequisites

Install Java 17 or newer and Node.js 20+ with npm. Check `java -version` and `node --version`. The Maven Wrappers download Maven 3.9.9 on first use, so a global Maven installation is unnecessary.

On Mac/Linux, if a wrapper reports “Permission denied”, run `chmod +x mvnw` inside the corresponding project directory once.

## Start locally

Run these commands from the repository root in separate terminals.

### 1. Backend

Mac/Linux

```bash
cd backend
./mvnw spring-boot:run
```

Windows PowerShell

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The API listens at http://localhost:8080. Check http://localhost:8080/actuator/health. The default H2 database is in memory. To keep data across restarts, append `-Dspring-boot.run.profiles=persistent` to the wrapper command.

### 2. Dashboard

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The connection badge turns green when the SSE stream connects. The dashboard starts empty until devices send events.

### 3. Simulator

Mac/Linux

```bash
cd simulator
./mvnw package
java -jar target/device-simulator-1.0.0.jar
```

Windows PowerShell

```powershell
cd simulator
.\mvnw.cmd package
java -jar target/device-simulator-1.0.0.jar
```

Choose a menu option, or run the complete showcase:

```bash
java -jar target/device-simulator-1.0.0.jar --demo
```

From `simulator/`, you can also run the demo directly.

```bash
./mvnw compile exec:java -Dexec.args=--demo
```

```powershell
.\mvnw.cmd compile exec:java "-Dexec.args=--demo"
```

Omit `-Dexec.args=--demo` for the interactive menu. After compiling, `./mvnw exec:java` or `.\mvnw.cmd exec:java` also works. The demo takes roughly 20 seconds plus request processing time. It sends normal readings, buffers a device for 15 seconds, retries a batch, sends five high-temperature readings, and submits malformed JSON.

The spike verification checks for one active temperature incident and an increase of five occurrences. A fresh database produces one OPEN incident with count 5. Repeated runs increase the existing active incident's count. The simulator reports a verification failure if the rule is disabled or the expected count does not appear in time.

Set `OPS_BASE_URL` to use a different backend URL. For example, in PowerShell use `$env:OPS_BASE_URL = "http://localhost:8080"`.

## Tests and builds

Run these commands from the repository root. Mac/Linux users can run

```bash
cd backend
./mvnw test
```

Windows PowerShell users can run

```powershell
cd backend
.\mvnw.cmd test
```

This runs the JUnit integration tests with an isolated in-memory database.

```bash
cd frontend
npm run build
```

```bash
cd simulator
./mvnw compile
```

On Windows PowerShell, compile the simulator with

```powershell
cd simulator
.\mvnw.cmd compile
```

## Useful links

- Dashboard: http://localhost:5173
- Health: http://localhost:8080/actuator/health
- Snapshot: http://localhost:8080/api/v1/dashboard/snapshot
- H2 console: http://localhost:8080/h2-console
- [Architecture](docs/ARCHITECTURE.md)
- [Deployment guide](docs/DEPLOYMENT.md)

The H2 console uses JDBC URL `jdbc:h2:mem:opsdb`, user `sa`, and an empty password for the default profile.


## Cloud showcase

Deploy `backend/` as a free Render Docker web service and `frontend/` as a Vite project on Vercel. Set `VITE_API_BASE_URL` in Vercel to the Render HTTPS URL and rebuild. Select **Run Live Demo** in the dashboard to generate sample telemetry and an incident.

See the [deployment guide](docs/DEPLOYMENT.md#free-cloud-showcase-on-render-and-vercel) for exact steps and free-tier limitations.
