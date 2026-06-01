# DESIGN

## Goal

Build an end-to-end Store Intelligence System that starts from anonymised CCTV clips and produces real-time business metrics for a physical retail store.

The submitted system contains:

- CCTV event producer: `scripts/cv_event_generator.py`
- Event ingest API: `POST /events/ingest`
- Intelligence APIs: `/stores/{id}/metrics`, `/funnel`, `/heatmap`, `/anomalies`
- Operator health API: `/health`
- Live dashboard: `/`
- Container entrypoint: `docker compose up`

## System Flow

```text
CCTV zip/videos
  -> cv_event_generator.py
  -> structured JSON events
  -> POST /events/ingest
  -> H2/JPA event store
  -> session analytics
  -> metrics/funnel/heatmap/anomaly APIs
  -> browser dashboard
```

## Event Schema

The API accepts the challenge schema directly:

```json
{
  "event_id": "uuid",
  "store_id": "ST1008",
  "camera_id": "CAM_ENTRY_01",
  "visitor_id": "VIS_0001",
  "event_type": "ENTRY",
  "timestamp": "2026-05-30T10:00:00Z",
  "zone_id": "makeup",
  "dwell_ms": 8400,
  "is_staff": false,
  "confidence": 0.91,
  "metadata": {
    "queue_depth": 4,
    "sku_zone": "MAKEUP",
    "session_seq": 2
  }
}
```

The backend also accepts camelCase names so the dashboard and API examples remain ergonomic.

## Data Model

`StoreEvent` is the append-only fact table. Important fields:

- `eventId`: idempotency key
- `storeId`, `cameraId`, `trackId`
- `eventType`
- `zoneName`
- `eventTimestamp`
- `dwellSeconds`
- `queueLength`
- `staff`
- `metadataJson`

Indexes are defined on store/time, zone/time, and track ID because most scoring queries are time-windowed.

## Metrics Logic

`/stores/{id}/metrics` computes:

- unique visitors: distinct non-staff visitor/session IDs
- conversion rate: distinct purchase visitors divided by distinct visitors
- average dwell per zone
- queue depth: max observed queue length in the window
- abandonment rate: billing queue visitors who did not purchase

Staff events are excluded from customer metrics.

## Funnel Logic

The funnel is session-based:

1. Entry
2. Zone Visit
3. Billing Queue
4. Purchase

Counts use distinct `visitor_id`, not raw events, so re-entry or repeated zone events do not inflate the funnel.

## Heatmap Logic

`/stores/{id}/heatmap` groups non-staff events by zone, counts distinct visitors, computes average dwell, and normalizes visit frequency to a 0-100 heat score. Zones with fewer than 20 sessions get `LOW_SAMPLE`.

## Anomaly Logic

The first production-safe version uses explainable thresholds:

- `QUEUE_SPIKE`: checkout queue crosses threshold
- `ZONE_CROWDING`: high unique visitors in a zone
- `UNUSUAL_DWELL_TIME`: dwell time above threshold
- `DEAD_ZONE`: hook is included for layout-backed zones

Each anomaly includes severity and suggested action.

## Resource Handling

The provided files were used as follows:

- CCTV zip: consumed by `scripts/cv_event_generator.py`; not committed
- Store layout XLSX: normalized into `src/main/resources/store-layouts/ST1008.json`
- POS CSV: aggregated into `src/main/resources/derived/brigade-pos-summary.json` without committing customer PII
- Evaluation PDF: drove the acceptance-gate endpoints and docs
- Problem statement PDF: drove event schema and API contract

## Running

```bash
docker compose up --build
```

Or locally:

```powershell
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080/`.

## Generating Events From CCTV

```powershell
python scripts/cv_event_generator.py `
  --input "C:\Users\user\Downloads\CCTV Footage-20260529T160731Z-3-00144614ea.zip" `
  --api http://localhost:8080 `
  --post
```

The script writes `target/generated-events.jsonl` and can post batches into the API.
