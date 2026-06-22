import cv2
import numpy as np
from PIL import Image
import io
import base64
from config import USE_SUPER_RESOLUTION, SR_UPSCALE


def read_image_from_bytes(image_bytes: bytes) -> np.ndarray:
    """Convert uploaded image bytes to numpy array (BGR)"""
    nparr = np.frombuffer(image_bytes, np.uint8)
    image = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
    return image


def enhance_image_with_gfpgan(image: np.ndarray) -> np.ndarray:
    """Enhance image quality using GFPGAN for better face detection"""
    try:
        if not USE_SUPER_RESOLUTION:
            return image
        from gfpgan import GFPGANer

        restorer = GFPGANer(
            model_path='models/GFPGANv1.4.pth',
            upscale=SR_UPSCALE,
            arch='clean',
            channel_multiplier=2
        )

        _, _, enhanced = restorer.enhance(
            image,
            has_aligned=False,
            only_center_face=False,
            paste_back=True
        )
        return enhanced
    except Exception as e:
        print(f"Enhancement failed, using original: {e}")
        return image


def preprocess_image(image: np.ndarray) -> np.ndarray:
    """Preprocess image for better detection"""
    # Resize if image is too large (keep aspect ratio)
    max_size = 1920
    h, w = image.shape[:2]

    if max(h, w) > max_size:
        scale = max_size / max(h, w)
        new_w = int(w * scale)
        new_h = int(h * scale)
        image = cv2.resize(image, (new_w, new_h))

    # Improve contrast
    lab = cv2.cvtColor(image, cv2.COLOR_BGR2LAB)
    l, a, b = cv2.split(lab)
    clahe = cv2.createCLAHE(clipLimit=2.0, tileGridSize=(8, 8))
    l = clahe.apply(l)
    lab = cv2.merge((l, a, b))
    image = cv2.cvtColor(lab, cv2.COLOR_LAB2BGR)

    return image


def draw_results_on_image(
    image: np.ndarray,
    face_results: list,
    unknown_locations: list
) -> np.ndarray:
    """Draw bounding boxes and labels on image"""
    output = image.copy()

    # Draw identified faces in green
    for result in face_results:
        loc = result["location"]
        x1, y1, x2, y2 = loc["x1"], loc["y1"], loc["x2"], loc["y2"]

        # Green box
        cv2.rectangle(output, (x1, y1), (x2, y2), (0, 255, 0), 2)

        # Label background
        label = f"{result['name']} ({result['confidence']}%)"
        (tw, th), _ = cv2.getTextSize(
            label, cv2.FONT_HERSHEY_SIMPLEX, 0.5, 1)
        cv2.rectangle(output, (x1, y1 - th - 8),
                      (x1 + tw, y1), (0, 255, 0), -1)

        # Label text
        cv2.putText(output, label, (x1, y1 - 5),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 0, 0), 1)

    # Draw unknown faces in red
    for loc in unknown_locations:
        x1, y1, x2, y2 = loc["x1"], loc["y1"], loc["x2"], loc["y2"]
        cv2.rectangle(output, (x1, y1), (x2, y2), (0, 0, 255), 2)
        cv2.putText(output, "Unknown", (x1, y1 - 5),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 0, 255), 1)

    return output


def image_to_base64(image: np.ndarray) -> str:
    """Convert numpy image to base64 string for API response"""
    _, buffer = cv2.imencode('.jpg', image)
    return base64.b64encode(buffer).decode('utf-8')


def validate_image(image: np.ndarray) -> tuple[bool, str]:
    """Validate image quality and size"""
    if image is None:
        return False, "Could not read image"

    h, w = image.shape[:2]

    if w < 200 or h < 200:
        return False, "Image too small, minimum 200x200 pixels"

    if w * h > 4000 * 4000:
        return False, "Image too large, maximum 4000x4000 pixels"

    return True, "OK"