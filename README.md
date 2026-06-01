# Purplle Store Intelligence

AI-powered store intelligence backend for the Purplle Tech Challenge 2026 Round 2. The service accepts CCTV-derived tracking events, stores them with a production-style schema, exposes real-time store analytics, detects operational anomalies, and serves a lightweight live dashboard.

## What is included

- Spring Boot REST API for event ingestion and intelligence queries.
- H2-backed local persistence with indexes for store, zone, time, and track queries.
- Idempotent event ingestion using `eventId`.
- Windowed analytics for footfall, unique visitors, dwell time, queue pressure, and zone performance.
- Rule-based anomaly detection for queue spikes, zone crowding, and unusual dwell time.
- Browser dashboard at `http://localhost:8080/`.
- Demo seed events so reviewers can run the app without committing video files.
- Challenge-compatible endpoints: `/events/ingest`, `/stores/{id}/metrics`, `/funnel`, `/heatmap`, `/anomalies`, `/health`.
- Docker Compose entrypoint and required `DESIGN.md` / `CHOICES.md`.

## Architecture

```text
CCTV / offline video
    -> detector + tracker (YOLO/ByteTrack or equivalent)
    -> event producer
    -> POST /api/v1/events
    -> StoreEvent persistence
    -> analytics + anomaly services
    -> REST APIs + dashboard
```

The current implementation focuses on the backend contract and real-time intelligence layer. The computer-vision stage is represented by a clean event schema, so a Python/OpenCV producer, Kafka consumer, or edge device can post the same JSON payload.

## Run locally

```powershell
.\mvnw.cmd spring-boot:run
```

Then open:

- Dashboard: `http://localhost:8080/`
- Health: `http://localhost:8080/actuator/health`
- H2 console: `http://localhost:8080/h2-console`

H2 JDBC URL: `jdbc:h2:mem:storeintelligence`

## Run with Docker

```bash
docker compose up --build
```

## Event ingestion

```http
POST /api/v1/events
Content-Type: application/json
```

```json
{
  "eventId": "cam1-0000123",
  "storeId": "purplle-demo-store",
  "cameraId": "cam-1",
  "trackId": "person-42",
  "eventType": "QUEUE_UPDATE",
  "zoneName": "checkout",
  "timestamp": "2026-05-29T16:05:00Z",
  "confidence": 0.94,
  "dwellSeconds": 188,
  "queueLength": 9,
  "boundingBox": {
    "x": 0.21,
    "y": 0.18,
    "width": 0.12,
    "height": 0.41
  },
  "metadata": {
    "model": "yolov8n",
    "tracker": "bytetrack",
    "frame": 123
  }
}
```

## Intelligence APIs

```http
POST /events/ingest
GET /stores/{storeId}/metrics
GET /stores/{storeId}/funnel
GET /stores/{storeId}/heatmap
GET /stores/{storeId}/anomalies
GET /health

GET /api/v1/stores/{storeId}/summary?from=2026-05-29T14:00:00Z&to=2026-05-29T16:00:00Z
GET /api/v1/stores/{storeId}/anomalies?from=2026-05-29T14:00:00Z&to=2026-05-29T16:00:00Z
GET /api/v1/events/stores/{storeId}/recent
```

## CCTV event generation

```powershell
python scripts/cv_event_generator.py `
  --input "C:\Users\user\Downloads\CCTV Footage-20260529T160731Z-3-00144614ea.zip" `
  --api http://localhost:8080 `
  --post
```

The script writes generated JSONL events into `target/` and can post them into the API in batches.

## Production notes

- Replace H2 with MySQL/PostgreSQL for persistent deployments.
- Put Kafka/Pulsar between the CV producer and API when camera volume grows.
- Move anomaly thresholds into a config table or feature-flag service.
- Add model confidence monitoring and dead-letter queues for malformed events.
- Keep all CCTV/video/model binary files outside Git. This repo intentionally ignores `data/`, `datasets/`, `videos/`, and common video/model formats.
