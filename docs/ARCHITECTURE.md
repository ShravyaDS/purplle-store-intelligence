# Architecture Notes

## Event schema decision

The API stores semantic events rather than raw frames. This keeps the backend independent from the model choice and allows the vision pipeline to evolve from a notebook prototype to edge inference, Kafka streaming, or a managed inference service.

Required fields:

- `storeId`, `cameraId`, `trackId`
- `eventType`
- `zoneName`
- `timestamp`

Optional enrichment:

- model `confidence`
- `dwellSeconds`
- `queueLength`
- normalized `boundingBox`
- free-form `metadata`

## Vision pipeline proposal

1. Decode CCTV footage with OpenCV or FFmpeg.
2. Run person detection with YOLO/RT-DETR/Detectron depending on speed and hardware.
3. Track identities with ByteTrack or DeepSORT.
4. Map bounding-box centroids into store zones using polygon configuration.
5. Emit events for zone entry, dwell updates, queue changes, crowding, and checkout completion.
6. Send events to the Spring Boot API directly for local mode or through Kafka for scale.

## API and analytics layer

The Spring Boot service accepts idempotent event writes using `eventId`, stores normalized event rows, and computes analytics over time windows. For the challenge, the anomaly layer uses explainable thresholds because they are easy to evaluate and debug. In production, these can be replaced or augmented by learned baselines per store, weekday, zone, and campaign period.

## Scaling plan

- API: stateless Spring Boot replicas behind a load balancer.
- Stream: Kafka topic partitioned by `storeId`.
- Storage: PostgreSQL/MySQL for recent operational data, object storage for raw video, and a warehouse for historical analytics.
- Caching: Redis for current occupancy and queue state.
- Observability: actuator health, structured logs, ingestion lag, malformed event rate, model confidence distribution, and per-camera heartbeat.

## Edge cases considered

- Duplicate event delivery is handled by `eventId`.
- Missing timestamps default to server receive time.
- Unknown legacy event types map to `ANOMALY`.
- Demo data is deterministic and can be disabled with `app.seed-demo-data=false`.
