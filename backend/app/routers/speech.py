from fastapi import APIRouter, Body, HTTPException, Response

from app.schemas import SpeechRequest, Transcription
from app.voice import SAMPLE_RATE, synthesize, transcribe

router = APIRouter()

# Whisper handles up to 30 seconds at a time.
MAX_AUDIO_BYTES = 30 * SAMPLE_RATE * 2


@router.post("/speech")
def speech(request: SpeechRequest) -> Response:
    return Response(content=synthesize(request.text), media_type="audio/wav")


@router.post("/transcribe", response_model=Transcription)
def transcription(
    pcm: bytes = Body(..., media_type="application/octet-stream"),
) -> Transcription:
    if len(pcm) > MAX_AUDIO_BYTES:
        raise HTTPException(status_code=413, detail="La grabación pasa de 30 segundos.")
    return Transcription(text=transcribe(pcm))
