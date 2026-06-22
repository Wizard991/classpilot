from pathlib import Path
from dotenv import load_dotenv
import os

load_dotenv()

# Base directory
BASE_DIR = Path(__file__).parent

# Data storage
ENCODINGS_DIR = BASE_DIR / "data" / "encodings"
UPLOADS_DIR = BASE_DIR / "data" / "uploads"
MODELS_DIR = BASE_DIR / "models"

# Create directories if not exist
ENCODINGS_DIR.mkdir(parents=True, exist_ok=True)
UPLOADS_DIR.mkdir(parents=True, exist_ok=True)
MODELS_DIR.mkdir(parents=True, exist_ok=True)

# InsightFace settings
DETECTION_THRESHOLD = 0.5
RECOGNITION_THRESHOLD = 33.0
MAX_FACE_NUM = 100
INPUT_SIZE = (1280, 1280)

# YOLO settings
YOLO_CONFIDENCE = 0.5
YOLO_MODEL = "yolov8n-face.pt"

# Super Resolution
USE_SUPER_RESOLUTION = False
SR_UPSCALE = 2

# API Settings
API_HOST = os.getenv("API_HOST", "0.0.0.0")
API_PORT = int(os.getenv("API_PORT", 8000))
DEBUG = os.getenv("DEBUG", "True") == "True"