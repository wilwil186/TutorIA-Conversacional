"""Qwen online — free, with no API key or account.

Uses the anonymous tier of OVHcloud AI Endpoints, which allows 2 requests per
minute per IP and prompts of at most 1000 characters. So the output schema is
sent as a one-line signature instead of `response_format` (its JSON counts
toward the limit), and the oldest messages are dropped until the rest fits.
"""

import os
import time
from typing import Literal, Union, get_args, get_origin

from fastapi import HTTPException
from loguru import logger
from pydantic import BaseModel, ValidationError

from app.schemas import LLMConfig

URL = os.getenv(
    "QWEN_URL", "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions"
)
MODEL = os.getenv("QWEN_MODEL", "Qwen3.8-27B")
MAX_CHARS = 1000
MAX_WAIT = 60


def _signature(tp) -> str:
    if isinstance(tp, type) and issubclass(tp, BaseModel):
        fields = (f'"{n}":{_signature(f.annotation)}' for n, f in tp.model_fields.items())
        return "{" + ",".join(fields) + "}"
    origin, args = get_origin(tp), get_args(tp)
    if origin is Literal:
        return '"' + "|".join(args) + '"'
    if origin is list:
        return f"[{_signature(args[0])}]"
    if origin is Union:
        return "|".join("null" if a is type(None) else _signature(a) for a in args)
    return tp.__name__


def _fit(system: str, messages: list[dict]) -> list[dict]:
    room = MAX_CHARS - len(system)
    kept: list[dict] = []
    for m in reversed(messages):
        room -= len(m["content"])
        if room < 0:
            break
        kept.insert(0, m)
    if not kept:
        raise HTTPException(
            status_code=413,
            detail="Tu mensaje es muy largo para la IA gratuita. Escribe uno más corto.",
        )
    return kept


def structured(
    cfg: LLMConfig, system: str, messages: list[dict], output_model: type[BaseModel]
) -> BaseModel:
    import httpx

    system = f"{system}\nAnswer only with JSON:\n{_signature(output_model)}"
    body = {
        "model": cfg.model or MODEL,
        "messages": [{"role": "system", "content": system}, *_fit(system, messages)],
        "reasoning_effort": "none",
        "temperature": 0.6,
        "max_tokens": 2000,
    }

    waited = 0
    while True:
        try:
            response = httpx.post(URL, json=body, timeout=60)
        except httpx.HTTPError as e:
            logger.error(f"Qwen connection error: {type(e).__name__}")
            raise HTTPException(
                status_code=502, detail="No se pudo conectar con Qwen. Revisa tu internet."
            )
        if response.status_code != 429:
            break
        retry_after = response.headers.get("retry-after", "")
        pause = int(retry_after) + 1 if retry_after.isdigit() else 30
        if waited + pause > MAX_WAIT:
            raise HTTPException(
                status_code=429,
                detail="La IA gratuita llegó a su límite. Espera un minuto e inténtalo otra vez.",
            )
        time.sleep(pause)
        waited += pause

    if response.status_code != 200:
        logger.error(f"Qwen error {response.status_code}: {response.text[:200]}")
        raise HTTPException(status_code=502, detail="Error al contactar con Qwen.")

    try:
        content = response.json()["choices"][0]["message"]["content"]
        return output_model.model_validate_json(content[content.index("{") : content.rindex("}") + 1])
    except (ValidationError, ValueError, KeyError, IndexError, TypeError):
        logger.error("Qwen returned non-conforming JSON")
        raise HTTPException(
            status_code=502, detail="Qwen devolvió una respuesta inválida. Inténtalo otra vez."
        )
