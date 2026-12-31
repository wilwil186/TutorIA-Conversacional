import os

from dotenv import load_dotenv

load_dotenv()  # must run before importing modules that read env at import time

import uvicorn
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from fastapi.middleware.trustedhost import TrustedHostMiddleware
from fastapi.staticfiles import StaticFiles

from app.routers import chat, grammar, speech

app = FastAPI(
    title="TutorIA Conversacional API",
    description="Backend para el tutor de inglés con IA (Claude)",
    version="2.0.0",
)

WEB_DIR = os.getenv("TUTORIA_WEB_DIR")

if WEB_DIR:
    app.add_middleware(TrustedHostMiddleware, allowed_hosts=["127.0.0.1", "localhost"])
else:
    app.add_middleware(
        CORSMiddleware,
        allow_origins=["*"],
        allow_credentials=False,
        allow_methods=["*"],
        allow_headers=["*"],
    )

app.include_router(chat.router, prefix="/api", tags=["chat"])
app.include_router(grammar.router, prefix="/api", tags=["grammar"])
app.include_router(speech.router, prefix="/api", tags=["speech"])


@app.get("/health")
async def health_check():
    return {"status": "healthy"}


if WEB_DIR:
    app.mount("/", StaticFiles(directory=WEB_DIR, html=True), name="web")
else:

    @app.get("/")
    async def root():
        return {"message": "TutorIA Conversacional API is running"}


if __name__ == "__main__":
    uvicorn.run(
        app,
        host=os.getenv("HOST", "0.0.0.0"),
        port=int(os.getenv("PORT", "8000")),
    )
