from fastapi import APIRouter, File, UploadFile, HTTPException
from app.services.face_service import extract_face_encoding
from app.services.storage_service import (
    save_student_encoding,
    delete_student_encoding,
    get_class_students,
    load_class_encodings
)
from app.utils.image_utils import read_image_from_bytes, validate_image

router = APIRouter(prefix="/api/register", tags=["Registration"])


@router.post("/student")
async def register_student(
    class_id: str,
    student_id: str,
    name: str,
    roll_number: str,
    file: UploadFile = File(...)
):
    """
    Register one photo for a student.
    Call this multiple times with different photos
    to improve accuracy.
    """
    # Validate file type
    if not file.content_type.startswith("image/"):
        raise HTTPException(
            status_code=400,
            detail="File must be an image"
        )

    # Read image
    image_bytes = await file.read()
    image = read_image_from_bytes(image_bytes)

    # Validate image
    is_valid, message = validate_image(image)
    if not is_valid:
        raise HTTPException(status_code=400, detail=message)

    # Extract face encoding
    try:
        encoding = extract_face_encoding(image)
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))

    # Save encoding — appends to existing list
    total_photos = save_student_encoding(
        class_id=class_id,
        student_id=student_id,
        encoding=encoding,
        metadata={
            "name": name,
            "roll_number": roll_number
        }
    )

    return {
        "success": True,
        "message": f"Photo {total_photos} registered for {name}",
        "student_id": student_id,
        "class_id": class_id,
        "total_photos": total_photos
    }


@router.delete("/student")
async def remove_student(class_id: str, student_id: str):
    """Remove a student completely from a class"""
    success = delete_student_encoding(class_id, student_id)

    if not success:
        raise HTTPException(
            status_code=404,
            detail="Student not found in this class"
        )

    return {
        "success": True,
        "message": f"Student {student_id} removed from class {class_id}"
    }


@router.get("/students/{class_id}")
async def get_students(class_id: str):
    """Get all registered students with total photos count"""
    students = get_class_students(class_id)

    if not students:
        raise HTTPException(
            status_code=404,
            detail=f"No students found for class {class_id}"
        )

    return {
        "class_id": class_id,
        "total_students": len(students),
        "students": students
    }


@router.get("/classes")
async def get_all_classes():
    """Get all classes"""
    from app.services.storage_service import get_all_classes
    classes = get_all_classes()
    return {
        "total_classes": len(classes),
        "classes": classes
    }


@router.get("/verify/{class_id}/{student_id}")
async def verify_student_registered(class_id: str, student_id: str):
    """Check if a student is registered and how many photos"""
    encodings = load_class_encodings(class_id)

    if student_id in encodings:
        return {
            "registered": True,
            "student_id": student_id,
            "name": encodings[student_id]["name"],
            "roll_number": encodings[student_id]["roll_number"],
            "total_photos": len(encodings[student_id]["encodings"])
        }

    return {
        "registered": False,
        "student_id": student_id
    }