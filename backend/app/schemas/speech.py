from pydantic import BaseModel, Field


class SpeechRequest(BaseModel):
    text: str = Field(..., min_length=1, max_length=1000)


class Transcription(BaseModel):
    text: str
