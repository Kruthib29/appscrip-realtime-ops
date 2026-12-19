# Fleet Operations Dashboard

The dashboard uses React, Vite, Tailwind CSS, native fetch, and Server-Sent Events.

## Run locally

Start the Spring Boot backend on port 8080. Then, from this directory, run

```bash
npm install
npm run dev
```

Open http://localhost:5173. Use **Send sample event** to populate the fleet and generate a temperature incident. The outage button controls simulated notification delivery in the backend.

For a different backend URL, copy `.env.example` to `.env.local` and edit `VITE_API_BASE_URL`.

## Build

```bash
npm run build
npm run preview
```

The dashboard fetches a snapshot on connection and reconnection. Live messages update the visible records immediately, and periodic snapshots refresh evaluation logs and processing statuses.
