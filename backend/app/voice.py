"""Neural voice (Supertonic 3) and speech recognition (Whisper base).

Both run on this machine through sherpa-onnx, with the same models as the
Android app. They are optional: without the model files the endpoints return 503.
"""

import array
import io
import os
import threading
import wave
from functools import lru_cache
from pathlib import Path

from fastapi import HTTPException

VOICE_DIR = Path(
    os.getenv("TUTORIA_VOICE_DIR") or Path.home() / ".local" / "share" / "tutoria" / "voz"
)
SPEAKER = int(os.getenv("TUTORIA_VOICE_SPEAKER", "0"))
STEPS = 5
SAMPLE_RATE = 16000

_speaking = threading.Lock()
_listening = threading.Lock()


def _file(name: str) -> str:
    path = VOICE_DIR / name
    if not path.is_file():
        raise HTTPException(status_code=503, detail=f"Falta el modelo de voz {path}.")
    return str(path)


def _sherpa():
    try:
        import sherpa_onnx
    except ImportError:
        raise HTTPException(status_code=503, detail="La voz no está instalada en este equipo.")
    return sherpa_onnx


@lru_cache(maxsize=1)
def _synthesizer():
    so = _sherpa()
    model = so.OfflineTtsSupertonicModelConfig(
        duration_predictor=_file("supertonic/duration_predictor.int8.onnx"),
        text_encoder=_file("supertonic/text_encoder.int8.onnx"),
        vector_estimator=_file("supertonic/vector_estimator.int8.onnx"),
        vocoder=_file("supertonic/vocoder.int8.onnx"),
        tts_json=_file("supertonic/tts.json"),
        unicode_indexer=_file("supertonic/unicode_indexer.bin"),
        voice_style=_file("supertonic/voice.bin"),
    )
    return so.OfflineTts(
        so.OfflineTtsConfig(model=so.OfflineTtsModelConfig(supertonic=model, num_threads=4))
    )


@lru_cache(maxsize=1)
def _recognizer():
    return _sherpa().OfflineRecognizer.from_whisper(
        encoder=_file("whisper/base-encoder.int8.onnx"),
        decoder=_file("whisper/base-decoder.int8.onnx"),
        tokens=_file("whisper/base-tokens.txt"),
        language="en",
        num_threads=4,
    )


def synthesize(text: str) -> bytes:
    """English speech as a 16-bit mono WAV."""
    with _speaking:
        synthesizer = _synthesizer()
        config = _sherpa().GenerationConfig()
        config.sid = SPEAKER
        config.num_steps = STEPS
        config.speed = 0.95
        config.extra = {"lang": "en"}
        audio = synthesizer.generate(text, config)

    pcm = array.array("h", (int(max(-1.0, min(1.0, s)) * 32767) for s in audio.samples))
    buffer = io.BytesIO()
    with wave.open(buffer, "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(audio.sample_rate)
        wav.writeframes(pcm.tobytes())
    return buffer.getvalue()


def transcribe(pcm: bytes) -> str:
    """Text of 16-bit mono PCM recorded at SAMPLE_RATE."""
    samples = array.array("h")
    samples.frombytes(pcm[: len(pcm) // 2 * 2])
    with _listening:
        recognizer = _recognizer()
        stream = recognizer.create_stream()
        stream.accept_waveform(SAMPLE_RATE, [s / 32768 for s in samples])
        recognizer.decode_stream(stream)
    return stream.result.text.strip()
