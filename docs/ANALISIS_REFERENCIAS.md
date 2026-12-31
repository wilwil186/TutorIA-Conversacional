# Análisis de referencias

Verificación y lectura hechas el 31 de diciembre de 2026. Los repos están clonados en `referencias/`, carpeta ignorada por git.

## 1. Verificación de links

14 de 15 repos están vivos, públicos y sin archivar. Se descarta `dmowski/fluencypal`: responde 404 (borrado, renombrado o privado).

| Repo | Licencia | Estrellas | Último commit | Stack | ¿Sirve on-device? |
|---|---|---|---|---|---|
| dmowski/fluencypal | — | — | — | — | Descartado: 404 |
| pretzelai/openlingo | MIT | 433 | 2026-05-15 | TypeScript, Next.js | No, solo ideas |
| huggingface/speech-to-speech | Apache-2.0 | 14 297 | 2026-12-26 | Python | Local en PC, no en Android |
| siranshen/small-talk | Apache-2.0 | 50 | 2023-10-23 | TypeScript, Next.js | No; proyecto en pausa |
| ArtCC/freelingo | **AGPL-3.0** | 417 | 2026-12-31 | Python, FastAPI, Next.js | No |
| Sagar0-0/Fluenty | MIT según README, sin archivo LICENSE | 24 | 2025-03-03 | Kotlin, Compose | La interfaz sí; la IA es Gemini |
| asmuelle/parlo | **Sin licencia** | 0 | 2026-10-08 | Swift, SwiftUI | Sí, pero solo en iOS |
| algsoch/speakai | **Sin licencia** | 1 | 2026-03-18 | TypeScript, WASM | Sí, en navegador |
| darth-dodo/habla-hermano | MIT | 2 | 2026-12-13 | Python, FastAPI, LangGraph | No |
| shakedzy/companion | **CC BY-NC 4.0** | 197 | 2024-12-03 | Python | No |
| coffeedrunkpanda/tandem-buddy | **CC BY-NC 4.0** | 0 | 2025-12-01 | Python, Gradio | No |
| anushragav-vs/LingoBuddy | MIT | 0 | 2026-10-04 | JavaScript, PWA | Parcial: usa Ollama en PC |
| egotv/open-cascade | Apache-2.0 | 174 | 2026-12-28 | Python, LiveKit | No: modelo de 31B |
| QuantiusBenignus/BlahST | BSD-3-Clause | 180 | 2025-07-25 | Shell | Local en Linux, no en Android |
| Open-TutorAi/open-tutor-ai-CE | BSD-3-Clause | 128 | 2026-06-26 | Python, Svelte | No |

## 2. Licencias: qué se puede copiar

**Se puede reutilizar código**, conservando el aviso de copyright y la licencia: openlingo, habla-hermano y LingoBuddy (MIT), speech-to-speech, small-talk y open-cascade (Apache-2.0), BlahST y open-tutor-ai-CE (BSD-3).

**Fluenty:** el README declara MIT, pero falta el archivo LICENSE con el titular. Es razonable reutilizarlo con atribución. Conviene pedirle al autor que agregue el archivo antes de publicar la app.

**Solo inspirarse, no copiar código ni prompts:**

- **freelingo (AGPL-3.0).** Este proyecto ahora también es AGPL-3.0, así que reutilizar su código es compatible si se conservan sus avisos de copyright. Hasta hoy no se copió nada.
- **companion y tandem-buddy (CC BY-NC 4.0).** Prohíben el uso comercial.
- **parlo y speakai (sin licencia).** Sin licencia, todos los derechos son del autor. Las ideas se pueden implementar desde cero; el texto y el código no se copian.

El texto de los prompts también está protegido por la licencia del repo.

## 3. Qué aporta cada proyecto

### Los más útiles

**parlo: la arquitectura más cercana a la meta.** Es un tutor nativo que corre entero en el teléfono, en iOS. Todavía es temprano: el módulo de pronunciación tiene 13 líneas.
- *Filtro de correcciones:* código determinista entre el modelo y la pantalla. Oculta la corrección si no cambia nada, si el fragmento original no está en lo que dijo el alumno o si el largo no es creíble. Ante la duda, no la muestra.
- *Presupuesto de tokens:* se calcula antes de cada llamada. Si no cabe, resume lo más viejo, luego lo descarta y por último suelta el resumen. Conserva los 3 últimos intercambios.
- *Resumen sin modelo:* recorta y concatena los turnos viejos, así que no inventa nada y no cuesta batería.
- *Tono:* un amigo que sugiere, no un profesor con bolígrafo rojo.

**speech-to-speech: la referencia del pipeline de voz.** Encadena Silero VAD, STT, LLM y TTS.
- *Turnos:* umbral de voz 0,6, mínimo 384 ms de habla para abrir turno y 500 ms de audio previo para no cortar el inicio. Espera 800 ms de gracia antes de hablar, por si el alumno sigue.
- *Interrupción:* el alumno puede cortar al tutor mientras habla.
- *Prompt de voz:* una o dos frases, sin markdown, y tratar la transcripción como ruidosa.
- *Compactación:* resume por separado lo que dijo el usuario y lo que dijo el asistente.

**Fluenty: la base de la interfaz Android.** Kotlin y Compose, con conversación y práctica de pronunciación.
- *Estados de la conversación:* inicial, escuchando, procesando, hablando y reintentar.
- *Interfaces separadas* para reconocedor, voz y modelo. Permiten cambiar Gemini por un modelo local sin tocar las pantallas.
- *Resaltado palabra por palabra* mientras habla el tutor.
- *Pronunciación:* palabra, grabación, puntaje de 0 a 100, y avanza si pasa de 80. El puntaje lo inventa Gemini, sin medición acústica.

**habla-hermano: la mejor pedagogía por niveles.**
- *Mezcla de idiomas:* 80 % idioma nativo en A0, 50 % en A1, 20 % en A2 y casi nada en B1. También cambia la velocidad de la voz: 0,75x en A0 y 0,85x en A1.
- *Análisis aparte de la respuesta:* corregir es un paso distinto de conversar. Máximo 3 errores, con gravedad.
- *Repaso dentro de la charla:* las palabras vencidas según SM-2 vuelven en la conversación, sin tarjetas.

### Ideas puntuales

| Proyecto | Idea que sirve |
|---|---|
| freelingo *(solo inspiración)* | Memorias cortas: hasta 200 caracteres, 150 guardadas y 20 en el prompt. Una sola corrección por turno. Juegos de rol con objetivo y cierre |
| openlingo | Memoria en notas de texto que se reescriben al crecer. SM-2 compacto y fácil de portar a Kotlin |
| LingoBuddy | Botón de ayuda en cada mensaje: traducción, pista y 3 respuestas sugeridas. Voz a 0,75x |
| small-talk | Pantalla de revisión al final. Ignora la puntuación porque el texto viene de voz |
| tandem-buddy *(solo inspiración)* | Dos momentos de feedback: ligero durante la charla y detallado al final |
| companion *(solo inspiración)* | El alumno puede hablar en su idioma y el tutor lo ayuda a decirlo en inglés |
| speakai *(solo inspiración)* | Personalidades: amigo, profesora, debate, entrevistador. Permite empezar sin descargar el modelo grande |
| BlahST | Resume el contexto cuando pasa de 2 500 bytes. Corta la grabación tras 2 s de silencio |
| open-cascade | Limpia el texto antes de pasarlo a la voz |
| open-tutor-ai-CE | Poco aplicable: es una plataforma escolar web. La carpeta `ai/memory` está vacía |

## 4. Dependencias de la nube

| Repo | Depende de |
|---|---|
| Fluenty | Gemini. El reconocimiento usa el servicio de voz del teléfono |
| openlingo | OpenAI (Whisper y voz), Gemini, Cloudflare R2, Exa |
| freelingo | OpenAI, Gemini, Stripe, RevenueCat |
| habla-hermano | OpenRouter, Deepgram, Supabase |
| small-talk | OpenAI, Azure Speech |
| companion | OpenAI |
| tandem-buddy | OpenAI, ElevenLabs |
| open-cascade | LiveKit y, según configuración, Deepgram, Cartesia o ElevenLabs |
| open-tutor-ai-CE | Servidor propio con Ollama o API compatible con OpenAI |
| LingoBuddy | Ollama en un PC y la voz del navegador, que puede usar la nube |
| speech-to-speech | Nada obligatorio. Usa el protocolo de OpenAI, no su servicio |
| parlo, BlahST | Nada |
| speakai | Modelo local; el micrófono usa la voz del navegador |

No aplican a este proyecto por cuatro razones: exigen conexión y clave, cobran por uso, envían la voz del alumno a terceros y dejan de funcionar si el proveedor cambia. Stripe, RevenueCat, Supabase y Firebase resuelven cuentas y cobros, que una app sin servidor no necesita.

## 5. Qué se toma

1. Interfaz y estados de Fluenty, con atribución.
2. Conversar y corregir como dos tareas separadas (habla-hermano).
3. Un filtro determinista de correcciones, escrito desde cero (idea de parlo).
4. Parámetros de turnos de speech-to-speech como punto de partida.
5. Memoria: hechos cortos, errores contados y resumen por sesión en Room.
6. Repaso SM-2 dentro de la charla (habla-hermano, openlingo).
7. Ayuda con respuestas sugeridas (LingoBuddy) y resumen al final (small-talk).
