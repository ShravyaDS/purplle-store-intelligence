# CHOICES

## Why Spring Boot

The challenge rewards a production-aware API. Spring Boot gives reliable validation, JPA persistence, actuator health, testing, and Docker-friendly packaging quickly. The computer vision producer is kept as Python because OpenCV/model tooling is stronger there.

## Why an Event-First Design

Raw frames are too heavy for business APIs. The detection layer emits compact semantic events, and every API is computed from those events. This makes the backend independent of whether detection uses YOLO, RT-DETR, MediaPipe, or a CPU fallback.

## Why H2 for Submission

H2 keeps `docker compose up` and local reviewer setup simple. The schema is JPA-based and can move to PostgreSQL/MySQL with configuration changes. For a real deployment, I would use PostgreSQL for operational data and object storage for CCTV clips.

## Why Rule-Based Anomalies

For a take-home challenge, explainable anomalies are more valuable than opaque model scores. A store manager can understand "queue depth reached 12" immediately. The thresholds can later become per-store baselines using seven-day history.

## Handling Edge Cases

- Re-entry: funnel counts distinct visitor/session IDs rather than event rows.
- Staff movement: `is_staff=true` events are stored but excluded from customer metrics.
- Groups: event schema counts each tracked visitor separately.
- Empty store: APIs return zeros, not nulls.
- Duplicate delivery: `event_id` is unique and `POST /events/ingest` reports duplicates.
- Missing model stack: CV script falls back to deterministic motion-style events so the event stream remains inspectable.

## Privacy and Submission Hygiene

The raw CCTV zip and POS CSV are not committed. The POS file contains customer names and phone numbers, so I committed only aggregate department/hour summaries. The `.gitignore` excludes videos, datasets, and model binaries.

## Trade-Offs

The CV script is intentionally lightweight because the evaluation framework values a working system and clear reasoning over perfect model accuracy. The extension point is `detect_people()`: a YOLO/ByteTrack implementation can replace it without changing API, storage, dashboard, or tests.

The dashboard is a practical operations view rather than a marketing page: live metrics, zone bars, anomalies, recent event feed, and a demo event button that proves the API is live.
