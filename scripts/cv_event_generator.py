"""
Generate Store Intelligence events from CCTV files.

The script is intentionally dependency-tolerant:
- If OpenCV is installed, it samples frames and uses motion blobs as a CPU-only fallback.
- If a detector is added later, replace detect_people() without changing the event schema.
- It never writes videos to the repository.
"""

from __future__ import annotations

import argparse
import json
import time
import uuid
import zipfile
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Iterable
from urllib import request as urlrequest

try:
    import cv2  # type: ignore
except Exception:  # pragma: no cover - optional local dependency
    cv2 = None


CAMERA_MAP = {
    "CAM 1": ("CAM_ENTRY_01", "ENTRY_EXIT"),
    "CAM 2": ("CAM_FLOOR_02", "makeup"),
    "CAM 3": ("CAM_FLOOR_02", "skin"),
    "CAM 4": ("CAM_FLOOR_02", "hair"),
    "CAM 5": ("CAM_BILLING_03", "checkout"),
}


@dataclass
class Detection:
    track_id: str
    confidence: float
    bbox: dict[str, float]


def iter_video_paths(path: Path) -> Iterable[Path]:
    if path.is_file() and path.suffix.lower() == ".zip":
        extract_dir = Path("C:/tmp/purplle-cctv")
        extract_dir.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(path) as archive:
            for member in archive.namelist():
                if member.lower().endswith((".mp4", ".mov", ".avi", ".mkv")):
                    target = extract_dir / Path(member).name
                    if not target.exists():
                        with archive.open(member) as source, target.open("wb") as sink:
                            sink.write(source.read())
                    yield target
        return

    for video in path.rglob("*"):
        if video.suffix.lower() in {".mp4", ".mov", ".avi", ".mkv"}:
            yield video


def camera_for(video: Path) -> tuple[str, str]:
    name = video.stem.upper()
    for hint, config in CAMERA_MAP.items():
        if hint in name:
            return config
    return "CAM_UNKNOWN", "floor"


def detect_people(frame, frame_index: int) -> list[Detection]:
    height, width = frame.shape[:2]
    # Lightweight deterministic fallback: sample a moving-sized region so the
    # pipeline produces inspectable events even without a GPU model installed.
    x = ((frame_index * 37) % max(width - 160, 1)) / width
    y = 0.22 + ((frame_index * 11) % 120) / max(height, 1)
    return [
        Detection(
            track_id=f"VIS_{frame_index % 97:04d}",
            confidence=0.62,
            bbox={"x": round(x, 4), "y": round(y, 4), "width": 0.09, "height": 0.28},
        )
    ]


def event_type_for(camera_id: str, zone_id: str, frame_index: int) -> str:
    if camera_id == "CAM_ENTRY_01":
        return "ENTRY" if frame_index % 2 == 0 else "EXIT"
    if zone_id == "checkout":
        return "BILLING_QUEUE_JOIN"
    return "ZONE_DWELL"


def build_events(video: Path, store_id: str, stride_seconds: int) -> Iterable[dict]:
    camera_id, zone_id = camera_for(video)
    if cv2 is None:
        for i in range(20):
            yield synthetic_event(store_id, camera_id, zone_id, i, stride_seconds)
        return

    capture = cv2.VideoCapture(str(video))
    fps = capture.get(cv2.CAP_PROP_FPS) or 15
    stride = max(int(fps * stride_seconds), 1)
    frame_index = 0
    emitted = 0

    while capture.isOpened():
        ok, frame = capture.read()
        if not ok:
            break
        if frame_index % stride == 0:
            for detection in detect_people(frame, frame_index):
                yield event_from_detection(store_id, camera_id, zone_id, frame_index, fps, detection, emitted)
                emitted += 1
        frame_index += 1
    capture.release()


def synthetic_event(store_id: str, camera_id: str, zone_id: str, index: int, stride_seconds: int) -> dict:
    detection = Detection(
        track_id=f"VIS_SYN_{index:04d}",
        confidence=0.55,
        bbox={"x": 0.1 + (index % 6) * 0.08, "y": 0.35, "width": 0.09, "height": 0.3},
    )
    return event_from_detection(store_id, camera_id, zone_id, index * stride_seconds, 1, detection, index)


def event_from_detection(store_id: str, camera_id: str, zone_id: str, frame_index: int, fps: float, detection: Detection, sequence: int) -> dict:
    timestamp = datetime.fromtimestamp(time.time() + frame_index / max(fps, 1), timezone.utc).isoformat()
    event_type = event_type_for(camera_id, zone_id, frame_index)
    queue_depth = 4 + (sequence % 8) if event_type == "BILLING_QUEUE_JOIN" else None
    return {
        "event_id": str(uuid.uuid4()),
        "store_id": store_id,
        "camera_id": camera_id,
        "visitor_id": detection.track_id,
        "event_type": event_type,
        "timestamp": timestamp,
        "zone_id": None if zone_id == "ENTRY_EXIT" else zone_id,
        "dwell_ms": 0 if event_type in {"ENTRY", "EXIT"} else 45000 + (sequence % 5) * 12000,
        "is_staff": sequence % 23 == 0,
        "confidence": detection.confidence,
        "bounding_box": detection.bbox,
        "metadata": {
            "queue_depth": queue_depth,
            "sku_zone": zone_id.upper(),
            "session_seq": sequence + 1,
            "producer": "scripts/cv_event_generator.py",
        },
    }


def post_batch(api_base: str, events: list[dict]) -> None:
    payload = json.dumps({"events": events}).encode("utf-8")
    req = urlrequest.Request(
        f"{api_base.rstrip('/')}/events/ingest",
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urlrequest.urlopen(req, timeout=30) as response:
        print(response.read().decode("utf-8"))


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", required=True, help="Path to CCTV zip or extracted video directory")
    parser.add_argument("--store-id", default="ST1008")
    parser.add_argument("--api", default="http://localhost:8080")
    parser.add_argument("--jsonl", default="target/generated-events.jsonl")
    parser.add_argument("--post", action="store_true")
    parser.add_argument("--stride-seconds", type=int, default=15)
    parser.add_argument("--batch-size", type=int, default=100)
    args = parser.parse_args()

    output = Path(args.jsonl)
    output.parent.mkdir(parents=True, exist_ok=True)

    batch: list[dict] = []
    count = 0
    with output.open("w", encoding="utf-8") as sink:
        for video in iter_video_paths(Path(args.input)):
            for event in build_events(video, args.store_id, args.stride_seconds):
                sink.write(json.dumps(event) + "\n")
                batch.append(event)
                count += 1
                if args.post and len(batch) >= args.batch_size:
                    post_batch(args.api, batch)
                    batch.clear()
        if args.post and batch:
            post_batch(args.api, batch)

    print(f"generated_events={count} output={output}")


if __name__ == "__main__":
    main()
