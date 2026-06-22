import json
import numpy as np
from pathlib import Path
from config import ENCODINGS_DIR


def get_class_file_path(class_id: str) -> Path:
    return ENCODINGS_DIR / f"{class_id}.json"


def load_class_encodings(class_id: str) -> dict:
    """Load all student encodings for a class"""
    file_path = get_class_file_path(class_id)

    if not file_path.exists():
        return {}

    with open(file_path, "r") as f:
        data = json.load(f)

    result = {}
    for student_id, student_data in data.items():
        # Convert all encodings back to numpy arrays
        result[student_id] = {
            "encodings": [np.array(e) for e in student_data["encodings"]],
            "name": student_data.get("name", ""),
            "roll_number": student_data.get("roll_number", "")
        }
    return result


def save_student_encoding(
    class_id: str,
    student_id: str,
    encoding: np.ndarray,
    metadata: dict = {}
):
    """Add one encoding to student's list of encodings"""
    file_path = get_class_file_path(class_id)

    if file_path.exists():
        with open(file_path, "r") as f:
            data = json.load(f)
    else:
        data = {}

    if student_id not in data:
        # First time registering this student
        data[student_id] = {
            "encodings": [],
            "name": metadata.get("name", ""),
            "roll_number": metadata.get("roll_number", "")
        }

    # Append new encoding to list
    data[student_id]["encodings"].append(encoding.tolist())
    # Update metadata
    data[student_id]["name"] = metadata.get("name", data[student_id]["name"])
    data[student_id]["roll_number"] = metadata.get("roll_number", data[student_id]["roll_number"])

    with open(file_path, "w") as f:
        json.dump(data, f, indent=2)

    total = len(data[student_id]["encodings"])
    return total


def delete_student_encoding(class_id: str, student_id: str) -> bool:
    """Remove a student completely from a class"""
    file_path = get_class_file_path(class_id)

    if not file_path.exists():
        return False

    with open(file_path, "r") as f:
        data = json.load(f)

    if student_id not in data:
        return False

    del data[student_id]

    with open(file_path, "w") as f:
        json.dump(data, f, indent=2)

    return True


def get_all_classes() -> list:
    return [f.stem for f in ENCODINGS_DIR.glob("*.json")]


def get_class_students(class_id: str) -> list:
    data = load_class_encodings(class_id)
    return [
        {
            "student_id": sid,
            "name": info["name"],
            "roll_number": info["roll_number"],
            "total_photos": len(info["encodings"])
        }
        for sid, info in data.items()
    ]