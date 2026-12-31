# Stack on-device para Android

> **Histórico.** Describe la versión 0.1.0, que funcionaba sin internet. Desde la 0.2.0 la app usa un modelo en línea; ver [ARQUITECTURA.md](ARQUITECTURA.md).

Versiones consultadas el 31 de diciembre de 2026. Decisiones **aprobadas**: Gemma 4 E2B, LiteRT-LM y app nativa en `android/`. El diseño está en [ARQUITECTURA.md](ARQUITECTURA.md).

**Alcance de las mediciones.** Lo marcado *medido* se probó en un PC (Intel i5-13420H, 4 hilos, solo CPU) con los mismos modelos que irían en Android. Sirve para comparar calidad y memoria. No predice la velocidad en un celular: eso falta medirlo en un teléfono real.

## 1. LLM

La prueba usó 8 frases con errores típicos de hispanohablantes y 4 correctas. "Falsas alarmas" cuenta las correcciones innecesarias que quedan tras descartar los cambios de mayúsculas y puntuación.

| Modelo (LiteRT-LM) | Licencia | Descarga | RAM pico | Errores corregidos | Falsas alarmas | Explicación en español |
|---|---|---|---|---|---|---|
| **Gemma 4 E2B** | Apache-2.0 | 2,48 GB | 1,3 GB | 8 de 8 | 0 de 4 | Correcta en las 8 |
| Qwen2.5 1.5B | Apache-2.0 | 1,60 GB | 2,0 GB | 8 de 8 | 0 de 4 | Casi siempre falsa |
| Qwen3.5 2B | Apache-2.0 | 2,12 GB | 3,2 GB | 7 de 7 (sin terminar) | Sin medir | Mezcla de correctas y falsas |
| Qwen3.5 0.8B | Apache-2.0 | 0,96 GB | 2,1 GB | 7 de 8 | 3 de 4 | Falsa |
| Qwen3 0.6B | Apache-2.0 | 0,61 GB | 1,8 GB | 7 de 8 | 1 de 4 | Falsa |

*Medido*, con el proceso Java incluido en la RAM. Qwen3.5 2B agotó el tiempo de la prueba. Es una muestra de 12 frases: sirve para descartar, no para certificar calidad.

Ejemplo con "I goed to the park yesterday":
- Gemma 4 E2B: «El pasado simple de «go» es «went»».
- Qwen2.5 1.5B: «"G" es una letra mayúscula incorrecta».

No se probaron Llama 3.2 1B (0,81 GB, licencia propia de Meta) ni Phi-4 mini (2,49 GB, MIT).

Velocidad publicada de Gemma 4 E2B en un Galaxy S26 Ultra, gama alta: 47 tokens/s en CPU con 1,7 GB, y 52 tokens/s en GPU con 0,7 GB. No encontré cifras fiables para gama media.

## 2. Motor del LLM

| Motor | Versión | A favor | En contra |
|---|---|---|---|
| **LiteRT-LM** | 0.21.0 (dic 2026) | API Kotlin en Maven. CPU, GPU y NPU. Usa menos RAM con Gemma. Acepta audio | Menos modelos. API que aún cambia. Depende de Google |
| llama.cpp | 1.3.0 (dic 2026) | Casi cualquier modelo GGUF. Comunidad enorme. MIT | Hay que compilar C++ con NDK y mantener el puente a Kotlin |
| MLC LLM | Sin versión estable publicada | Buen uso de GPU | Hay que compilar cada modelo |
| MediaPipe LLM Inference | — | Fácil de integrar | **En mantenimiento:** Google pide migrar a LiteRT-LM |

## 3. STT

| Opción | Tamaño | Idiomas | Comentario |
|---|---|---|---|
| **Whisper base en sherpa-onnx** | 160 MB | Español e inglés | *Medido:* transcribe bien ambos y pone puntuación. No es en vivo: espera el fin del turno |
| Zipformer streaming 2023-06-26 | 73 MB | Inglés | *Medido:* texto en vivo, sin puntuación. Apache-2.0 |
| Parakeet TDT 0.6B v3 | 672 MB | Idiomas europeos | Más pesado. CC BY 4.0 |
| Vosk small | 40 MB por idioma | Uno por modelo | Error publicado de 9,9 % en inglés y 16 % en español. Última versión de 2024 |
| whisper.cpp 1.9.6 | Similar a Whisper base | Español e inglés | Obliga a integrar otra librería nativa |

Riesgo revisado: que el reconocedor arregle los errores del alumno y no quede nada que corregir. Con 8 frases erróneas dichas por una voz sintética, ambos conservaron el error en 7. Los dos oyeron "goed" como "go". Falta probar con voces reales de hispanohablantes.

## 4. TTS

| Opción | Tamaño | Español e inglés | Comentario |
|---|---|---|---|
| **Supertonic 3 en sherpa-onnx** | 145 MB | Un solo modelo | *Medido:* tarda 0,7 a 0,8 s por segundo de audio en el PC. Dijo todas las frases completas. Pesos OpenRAIL |
| Supertonic 2 | 96 MB | Un solo modelo | *Medido:* más rápido (0,3 a 0,5) pero **se salta palabras**. Descartado |
| Voz del sistema Android | 0 MB | Según el teléfono | Inmediata y liviana. Calidad variable; hay que comprobar que la voz esté instalada |
| Piper | 63 MB por voz | Una voz por idioma | Muy rápido. El proyecto activo es **GPL-3.0** y sherpa-onnx 2.x exige aportar un fonetizador aparte |
| Kokoro int8 | 189 MB | Sí | Buena voz. En pruebas publicadas va más lento que el tiempo real en Android |

**Licencias:** sherpa-onnx (Apache-2.0) eliminó espeak-ng, que es GPL, en la serie 2.x. Hay que usar 2.0 o superior. Como el proyecto es AGPL-3.0, Piper (GPL-3.0) ya es compatible y queda como candidato. OpenRAIL permite uso comercial con restricciones de uso que deben trasladarse a los usuarios.

La velocidad de Supertonic 3 es el punto débil: en gama media podría no llegar a tiempo real. Por eso la voz del sistema queda como alternativa.

## 5. VAD y turnos

**Silero VAD** (MIT) dentro de sherpa-onnx, sin otra librería. Valores iniciales, tomados de speech-to-speech y ajustados para alumnos, que hacen más pausas:

| Parámetro | Valor |
|---|---|
| Umbral de voz | 0,6 |
| Habla mínima para abrir turno | 300 ms |
| Audio previo conservado | 500 ms |
| Silencio que cierra el turno | 1,2 s; 1,8 s en A1 y A2 |

En el MVP el micrófono se cierra mientras habla el tutor y se toca la pantalla para interrumpir. Interrumpir con la voz exige cancelación de eco y queda para después.

## 6. Memoria del alumno

**Room sobre SQLite**, con cinco tablas: `alumno`, `sesion`, `turno`, `error` y `recuerdo`.

- **Errores:** se cuentan por categoría con código. De ahí salen el resumen de la sesión y el plan de estudio.
- **Recuerdos:** hechos cortos, como "trabaja en un hotel". Máximo 150 guardados y 10 en el prompt.
- **Historial:** se envían los 4 últimos intercambios completos. Lo anterior va como resumen.
- **Resumen:** al cerrar la sesión, el LLM escribe 2 frases y hasta 3 recuerdos a partir de los turnos. Si falla, la sesión se guarda sin resumen.

El modelo nunca decide las estadísticas: solo redacta.

## 7. Recomendación

**LiteRT-LM con Gemma 4 E2B, Whisper base, Supertonic 3 y Silero VAD en sherpa-onnx 2.0.4, y Room.** Descarga inicial de unos 2,8 GB.

| Equipo | Qué se hace |
|---|---|
| **Objetivo:** 8 GB de RAM, arm64, Android 10 o superior, 5 GB libres | Stack completo |
| 6 GB de RAM | Mismo LLM con contexto más corto y voz del sistema. Hay que confirmarlo en un equipo real |
| Menos de 6 GB o arranque fallido | Modo ligero con Qwen3 0.6B: correcciones filtradas y explicaciones escritas de antemano, porque las del modelo son falsas |
| Voz más lenta que el tiempo real | Voz del sistema |

El MVP implementa la primera y la última fila. Los modos para 6 GB o menos quedan pendientes.

## Fuentes

- [LiteRT-LM en Android](https://developers.google.com/edge/litert-lm/android)
- [Gemma 4 E2B en LiteRT-LM](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm)
- [MediaPipe LLM Inference, aviso de mantenimiento](https://developers.google.com/edge/mediapipe/solutions/genai/llm_inference/android)
- [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx)
- [Supertonic 3](https://huggingface.co/Supertone/supertonic-3)
- [Modelos de Vosk](https://alphacephei.com/vosk/models)
- [Comparativa de TTS offline de VoicePing](https://voiceping-landingpage-prod.pages.dev/en/blog/research-offline-tts-eval/)
