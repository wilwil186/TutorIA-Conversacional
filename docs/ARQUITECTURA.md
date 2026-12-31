# Arquitectura de la app Android

App nativa en `android/` (Kotlin, Jetpack Compose). Necesita internet y no descarga modelos, ni pide cuenta o clave. La versión 0.1.0 corría entera en el teléfono; está en el historial de git (`07895a1`) y su estudio en [STACK_ON_DEVICE.md](STACK_ON_DEVICE.md).

## Un turno

```
 reconocimiento de voz del teléfono (o texto escrito)
      │
      ▼
 Qwen3.8-27B en OVHcloud, sin clave ── REPLY / FIX / TYPE / WHY en una sola petición
      │
      ├──► respuesta ──► voz del teléfono
      │
      └──► corrección ──► filtro determinista ──► tarjeta en pantalla
                                                      │
                                                      ▼
                                       Room: turnos, errores, recuerdos
```

## Paquetes de `com.tutoria.app`

| Paquete | Responsabilidad | Piezas |
|---|---|---|
| `stt` | Escuchar y transcribir | `Oido` (`SpeechRecognizer`) |
| `llm` | Modelo, prompts y filtros | `ClienteQwen`, `Tutor`, `Instrucciones`, `Analizador` |
| `tts` | Voz del tutor | `Voz` (`TextToSpeech`) |
| `memoria` | Datos del alumno | `BaseDatos`, `Memoria` |
| `ui` | Tres pantallas y su estado | `TutorViewModel`, `PantallaOnboarding`, `PantallaConversacion`, `PantallaResumen` |
| `dominio` | Tipos compartidos | `Idioma`, `Nivel`, `Escenario`, `Categoria`, `Correccion` |

`TutorApp` crea y conecta todo, sin librería de inyección.

## Decisiones

- **El teléfono llama directo al modelo.** El límite gratuito es por IP, así que cada persona tiene el suyo y no hace falta un servidor.
- **Responder y corregir van en una petición**, porque solo hay 2 por minuto. La primera frase de cada situación está escrita en `Escenario` y no gasta ninguna.
- **1000 caracteres por petición.** `Tutor` quita los mensajes más antiguos hasta que quepan. `InstruccionesTest` comprueba que siempre queden 250 para el alumno.
- **Si se llega al límite**, `ClienteQwen` espera lo que pide el servicio y la pantalla lo avisa.
- **El código decide, el modelo redacta.** `Analizador` descarta correcciones que solo cambian puntuación o que no se parecen a la frase.
- **Interrumpir.** Al tocar el micrófono se corta la voz. La respuesta y la corrección ya están guardadas.

## Riesgos

| Riesgo | Qué se hace |
|---|---|
| OVHcloud cambia o quita el acceso anónimo | Dirección y modelo están en una sola clase, `ClienteQwen` |
| Varias personas en la misma red comparten el límite | Espera automática |
| El teléfono no tiene reconocimiento de voz | Se puede escribir |
| El reconocimiento corrige al alumno sin querer | Límite conocido. Falta probar con voces reales |
| La calidad de la voz depende del teléfono | Se elige la de mayor calidad disponible |
