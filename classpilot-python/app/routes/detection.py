from fastapi import APIRouter, File, UploadFile, HTTPException
from app.services.face_service import (
    process_group_photo,
    process_single_photo
)
from app.utils.image_utils import (
    read_image_from_bytes,
    validate_image
)

router = APIRouter(prefix="/api/detection", tags=["Detection"])


@router.post("/group/{class_id}")
async def detect_group_attendance(
    class_id: str,
    file: UploadFile = File(...)
):
    """
    Process a group photo and return present/absent students.
    Main attendance marking endpoint.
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

    # Process group photo
    try:
        result = process_group_photo(image, class_id)
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail=f"Detection failed: {str(e)}"
        )

    return result


@router.post("/single/{class_id}")
async def detect_single_person(
    class_id: str,
    file: UploadFile = File(...)
):
    """
    Identify a single person from their photo.
    Used for late comers or manual verification.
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

    # Process single photo
    try:
        result = process_single_photo(image, class_id)
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail=f"Detection failed: {str(e)}"
        )

    return result


@router.get("/health")
async def health_check():
    """Check if detection service is running"""
    return {
        "status": "ok",
        "message": "Detection service is running"
    }