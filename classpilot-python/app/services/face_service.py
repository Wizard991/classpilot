import cv2
import numpy as np
from insightface.app import FaceAnalysis
from ultralytics import YOLO
from config import (
    DETECTION_THRESHOLD,
    RECOGNITION_THRESHOLD,
    MAX_FACE_NUM,
    INPUT_SIZE,
    YOLO_CONFIDENCE,
    YOLO_MODEL,
    USE_SUPER_RESOLUTION
)
from app.utils.image_utils import (
    preprocess_image,
    enhance_image_with_gfpgan,
    draw_results_on_image,
    image_to_base64
)
from app.services.storage_service import load_class_encodings


# ── Global model instances ────────────────────────────────────────────────────
_insight_app = None
_yolo_model = None


def load_models():
    global _insight_app, _yolo_model

    print("Loading InsightFace model...")
    _insight_app = FaceAnalysis(
        name="buffalo_l",
        root="models",
        providers=["CPUExecutionProvider"]
    )
    _insight_app.prepare(ctx_id=0, det_size=INPUT_SIZE)
    print("InsightFace loaded ✅")

    print("Loading YOLOv8 model...")
    _yolo_model = YOLO(YOLO_MODEL)
    print("YOLOv8 loaded ✅")


def get_insight_app():
    global _insight_app
    if _insight_app is None:
        load_models()
    return _insight_app


def get_yolo_model():
    global _yolo_model
    if _yolo_model is None:
        load_models()
    return _yolo_model


def extract_face_encoding(image: np.ndarray) -> np.ndarray:
    app = get_insight_app()
    image = preprocess_image(image)
    faces = app.get(image)

    if len(faces) == 0:
        raise ValueError("No face detected in the image")

    # Auto pick largest face (main subject)
    best_face = max(faces, key=lambda f:
        (f.bbox[2]-f.bbox[0]) * (f.bbox[3]-f.bbox[1]))

    return best_face.embedding


# ── Matching — Compare against ALL stored encodings ───────────────────────────
def match_face_to_student(
    face_embedding: np.ndarray,
    class_encodings: dict
) -> tuple:
    best_match_id = None
    best_match_info = None
    best_distance = float("inf")

    for student_id, student_data in class_encodings.items():
        stored_encodings = student_data["encodings"]

        # Compare against ALL stored encodings and take best distance
        for idx, stored_encoding in enumerate(stored_encodings):
            distance = np.linalg.norm(face_embedding - stored_encoding)

            if distance < best_distance:
                best_distance = distance
                best_match_id = student_id
                best_match_info = student_data

        print(f"Student {student_id} | Best Distance: {best_distance:.4f} | Photos: {len(stored_encodings)}")

    print(f"Overall best match: {best_match_id} | Distance: {best_distance:.4f} | Threshold: {RECOGNITION_THRESHOLD}")

    if best_distance < RECOGNITION_THRESHOLD:
        confidence = round(max(0, (40.0 - best_distance) / 40.0 * 100), 2)
        return best_match_id, best_match_info, confidence

    return None, None, None


# ── Group Photo Detection ─────────────────────────────────────────────────────
def process_group_photo(
    image: np.ndarray,
    class_id: str
) -> dict:
    app = get_insight_app()

    # Step 1 — Preprocess
    image = preprocess_image(image)

    # Step 2 — Load class encodings
    class_encodings = load_class_encodings(class_id)
    if not class_encodings:
        raise ValueError(f"No registered students found for class {class_id}")

    # Step 3 — Detect ALL faces directly with InsightFace
    print("Detecting faces with InsightFace...")
    faces = app.get(image)
    print(f"InsightFace detected {len(faces)} faces")

    if not faces:
        raise ValueError("No faces detected in the group photo")

    # Step 4 — Match each face
    face_results = []
    matched_student_ids = set()
    unknown_locations = []

    for face in faces:
        embedding = face.embedding
        bbox = face.bbox.astype(int)
        x1, y1, x2, y2 = bbox[0], bbox[1], bbox[2], bbox[3]
        location = {
            "x1": int(x1), "y1": int(y1),
            "x2": int(x2), "y2": int(y2)
        }

        student_id, student_info, confidence = match_face_to_student(
            embedding, class_encodings
        )

        if student_id and student_id not in matched_student_ids:
            matched_student_ids.add(student_id)
            face_results.append({
                "student_id": student_id,
                "name": student_info["name"],
                "roll_number": student_info["roll_number"],
                "confidence": confidence,
                "location": location
            })
        else:
            unknown_locations.append(location)

    # Step 5 — Calculate absent students
    all_student_ids = set(class_encodings.keys())
    absent_student_ids = all_student_ids - matched_student_ids

    absent_students = [
        {
            "student_id": sid,
            "name": class_encodings[sid]["name"],
            "roll_number": class_encodings[sid]["roll_number"]
        }
        for sid in absent_student_ids
    ]

    # Step 6 — Annotate image
    annotated = draw_results_on_image(image, face_results, unknown_locations)
    annotated_base64 = image_to_base64(annotated)

    return {
        "total_registered": len(all_student_ids),
        "total_faces_detected": len(faces),
        "present_count": len(face_results),
        "absent_count": len(absent_students),
        "present_students": face_results,
        "absent_students": absent_students,
        "annotated_image": annotated_base64
    }


# ── Single Photo Detection ────────────────────────────────────────────────────
def process_single_photo(
    image: np.ndarray,
    class_id: str
) -> dict:
    embedding = extract_face_encoding(image)

    class_encodings = load_class_encodings(class_id)
    if not class_encodings:
        raise ValueError(f"No registered students found for class {class_id}")

    student_id, student_info, confidence = match_face_to_student(
        embedding, class_encodings
    )

    if student_id:
        return {
            "matched": True,
            "student_id": student_id,
            "name": student_info["name"],
            "roll_number": student_info["roll_number"],
            "confidence": confidence
        }

    return {
        "matched": False,
        "message": "No matching student found"
    }