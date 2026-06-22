from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from contextlib import asynccontextmanager
from app.routes import register, detection
from app.services.face_service import load_models


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Load models on startup"""
    print("Starting Smart Attendance AI Service...")
    load_models()
    print("All models loaded! Service ready ✅")
    yield
    print("Shutting down...")


# Initialize FastAPI app
app = FastAPI(
    title="Smart Attendance AI Service",
    description="Face detection and recognition using YOLO + InsightFace",
    version="1.0.0",
    lifespan=lifespan
)

# CORS Middleware — allow Spring Boot to call this service
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Register routes
app.include_router(register.router)
app.include_router(detection.router)


@app.get("/")
async def root():
    return {
        "service": "Smart Attendance AI Service",
        "version": "1.0.0",
        "status": "running",
        "endpoints": {
            "register_student": "POST /api/register/student",
            "get_students": "GET /api/register/students/{class_id}",
            "detect_group": "POST /api/detection/group/{class_id}",
            "detect_single": "POST /api/detection/single/{class_id}",
            "health": "GET /api/detection/health"
        }
    }


@app.get("/health")
async def health():
    return {"status": "ok"}