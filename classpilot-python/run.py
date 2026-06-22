import uvicorn
from config import API_HOST, API_PORT, DEBUG

if __name__ == "__main__":
    print("=" * 50)
    print("  Smart Attendance AI Service")
    print("=" * 50)
    uvicorn.run(
        "app.main:app",
        host=API_HOST,
        port=API_PORT,
        reload=DEBUG,
        log_level="info"
    )