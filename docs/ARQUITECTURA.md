# Arquitectura de la app Android

App nativa en `android/` (Kotlin, Jetpack Compose). Todo el proceso corre en el teléfono. Internet solo se usa una vez, para descargar los modelos.

## Pipeline

```
 micrófono 16 kHz
      │
      ▼
 Silero VAD ── detecta inicio y fin del turno (cierra tras 1,2 s o 1,8 s de silencio)
      │
      ▼
 Whisper base ── texto del alumno
      │
      ├───────────────► Gemma 4 E2B, charla ── respuesta en streaming
      │                      │
      │                      ▼ frase por frase
      │                 Supertonic 3 o voz del sistema ──► altavoz
      │
      └── al terminar la respuesta ──► Gemma 4 E2B, corrección
                                             │
                                             ▼
                                   filtro determinista ──► tarjeta en pantalla
                                             │
                                             ▼
                              Room: turnos, errores, recuerdos
```

Hay un solo LLM cargado y atiende una petición a la vez. Primero responde, para que el alumno espere poco; la corrección se calcula mientras suena la voz.

## Módulos

Un solo módulo de Gradle con un paquete por responsabilidad, en `com.tutoria.app`:

| Paquete | Responsabilidad | Piezas |
|---|---|---|
| `audio` | Micrófono y altavoz | `FuenteAudio`, `Microfono`, `Reproductor` |
| `stt` | Turnos y transcripción | `Oido`, `OidoWhisper` |
| `llm` | Modelo, prompts y filtros | `MotorLlm`, `LiteRtMotor`, `Tutor`, `Instrucciones`, `Analizador` |
| `tts` | Voz del tutor | `Voz`, `VozSupertonic`, `VozSistema`, `VozAdaptable` |
| `memoria` | Datos del alumno | `BaseDatos`, `Memoria` |
| `modelos` | Descarga y verificación | `Catalogo`, `GestorModelos` |
| `ui` | Tres pantallas y su estado | `TutorViewModel`, `PantallaOnboarding`, `PantallaConversacion`, `PantallaResumen` |
| `dominio` | Tipos compartidos | `Idioma`, `Nivel`, `Escenario`, `Categoria`, `Correccion` |

`MotorLlm`, `Oido`, `Voz` y `FuenteAudio` son interfaces: cambiar de modelo o de motor no toca la interfaz. `TutorApp` crea y conecta todo, sin librería de inyección.

## Decisiones

- **Conversar y corregir son tareas separadas.** Cada una tiene su prompt. Un modelo pequeño falla más si debe hacer ambas en un JSON.
- **La corrección se clona.** El prompt y los ejemplos se procesan una vez y cada frase usa una copia de esa conversación.
- **El código decide, el modelo redacta.** `Analizador` descarta correcciones que solo cambian puntuación o que no se parecen a la frase. Los conteos salen de la base de datos.
- **Contexto acotado.** Cada 10 intercambios la charla se reabre con los 4 últimos completos y un recorte de los anteriores.
- **Interrumpir.** Al tocar el micrófono se corta la voz y la respuesta. Lo que ya se dijo queda en el historial y la frase del alumno se corrige igual.
- **Descargas verificadas.** Cada modelo apunta a una revisión fija y se comprueba con SHA-256 antes de usarse.
- **Voz adaptable.** Tras 3 frases seguidas más lentas que 1,2 veces el tiempo real, la app pasa a una voz del sistema instalada sin conexión, si existe.

## Riesgos

| Riesgo | Efecto | Qué se hace |
|---|---|---|
| Velocidad en gama media | Esperas largas | Respuestas cortas por nivel, streaming, voz frase por frase. **Falta medir en un teléfono real** |
| Memoria: el LLM, Whisper y la voz están cargados a la vez | Android puede cerrar la app | Objetivo de 8 GB de RAM. Con 6 GB no está probado |
| Whisper corrige al alumno sin querer | Errores que no se detectan | Límite conocido. Falta probar con voces reales |
| Explicaciones equivocadas del modelo | El alumno aprende algo falso | Ejemplos en el prompt y filtro. La regla mostrada no está garantizada |
| Descarga de 2,8 GB | Abandono en el primer uso | Sigue en segundo plano, se reanuda y solo usa wifi salvo permiso |
| Cambios en la API de LiteRT-LM | Rompe al actualizar | Versión fija y una sola clase que la usa |
| Licencia OpenRAIL de Supertonic | Restricciones de uso | Hay que mostrarlas a los usuarios antes de publicar en una tienda |

## Fuera del MVP

GPU, interrumpir hablando, modo ligero para menos de 6 GB, puntuación de pronunciación, avatar, plan de estudio y repaso espaciado.
