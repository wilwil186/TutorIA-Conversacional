# 🗣️ TutorIA Conversacional

Tutor de **inglés** estilo Duolingo para hispanohablantes. Conversas en inglés según tu
nivel del **Marco Común Europeo (A1–C2)** y la app te corrige y te da consejos de gramática
en español.

Es una **app para Linux/Debian** que se usa en el escritorio o en el navegador. La IA puede ser:

- 🟢 **Qwen en línea (gratis)**, sin cuenta ni clave, con unas 2 respuestas por minuto. Es la opción inicial en el navegador.
- 🟢 **Open source (gratis)** con **Ollama**, corriendo en tu propia máquina, o
- 🔵 **Claude** u **OpenAI**, solo en el escritorio, usando **tu propia cuenta y tu propia API key** (tú pagas el consumo).

La app nunca trae claves incrustadas.

## 📱 App para Android

En [`android/`](android/) hay otra versión: un tutor **por voz** para practicar inglés o español. Necesita internet, pero no pide cuenta, clave ni descargas.

1. Copia [`apk/TutorIA-0.2.0.apk`](apk/TutorIA-0.2.0.apk) al teléfono e instálalo. Android pedirá permitir apps de origen desconocido.
2. Elige idioma, nivel y situación, y habla.

Necesita Android 10 o superior. Usa Qwen en línea, gratis, con un límite de unas 2 respuestas por minuto. Lo que dices se procesa en OVHcloud (Europa) y en el servicio de voz del teléfono. Detalles en [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).

La versión anterior, [`TutorIA-0.1.0`](apk/TutorIA-0.1.0-arm64.apk), funciona sin internet después de descargar 2,8 GB, en teléfonos arm64 con unos 8 GB de RAM.

El resto de esta guía es sobre la app de escritorio.

---

## 💻 Instalar en Debian o abrir en el navegador

1. Descarga `tutoria_1.1.0_amd64.deb` desde [Releases](https://github.com/wilwil186/TutorIA-Conversacional/releases/latest) e instálalo:
   ```bash
   sudo apt install ./tutoria_1.1.0_amd64.deb
   ```
2. Para usarlo sin internet, instala [Ollama](https://ollama.com) y descarga el modelo (4,7 GB):
   ```bash
   ollama pull qwen2.5:7b
   ```
   Si prefieres Qwen en línea, no instales nada: elígelo en **Ajustes**. Ahí también puedes poner tu clave de Claude u OpenAI.
3. Abre **TutorIA** desde el menú, o úsala en el navegador:
   ```bash
   tutoria --web
   ```

Funciona en Debian 12 o superior y Ubuntu 22.04 o superior, de 64 bits. No hay que instalar Python ni Flutter. La versión del navegador corre en tu equipo, en `http://127.0.0.1:8765`; no es un sitio público. Sin tarjeta gráfica, cada respuesta con Ollama puede tardar un minuto o más.

La voz neuronal y el micrófono de la versión web necesitan los modelos Supertonic 3 y Whisper base en `~/.local/share/tutoria/voz`. El paquete `.deb` todavía no los incluye.

Para desinstalar: `sudo apt remove tutoria`. Las opciones avanzadas de `backend/.env.example` se pueden poner en `~/.config/tutoria/env`.

Las secciones siguientes son para trabajar con el código.

## 🧩 Cómo funciona

```
App de escritorio (Flutter)  ──HTTP──►  Backend (FastAPI)  ──►  Ollama | Claude | OpenAI
   localhost:8000                          /api/chat
```

Todo corre en tu máquina: el backend, la app y (para el modo gratis) Ollama.

---

## ✅ Requisitos

- Linux Debian/Ubuntu (probado en Debian 13).
- **Python 3.10+**
- **Flutter SDK** (para compilar la app de escritorio) — https://docs.flutter.dev/get-started/install/linux
- Paquetes de escritorio para compilar en Linux:
  ```bash
  sudo apt install -y clang cmake ninja-build libgtk-3-dev pkg-config
  ```
- Para el modo **gratis**: **Ollama** instalado (https://ollama.com).
- Para el modo **Claude/OpenAI**: una API key tuya (opcional).

---

## 🚀 Instalación paso a paso

### 1. Clonar el proyecto
```bash
git clone https://github.com/wilwil186/TutorIA-Conversacional.git
cd TutorIA-Conversacional
```

### 2. Elegir el motor de IA

**Opción gratis (Ollama):** instala Ollama y descarga un modelo (recomendado un modelo de
instrucciones de buen tamaño):
```bash
ollama pull qwen2.5:7b      # ~4.7 GB
ollama serve                # deja Ollama corriendo
```

**Opción Claude/OpenAI:** no necesitas instalar nada aquí; pondrás tu API key dentro de la
app (pantalla de **Ajustes**). El consumo se cobra a tu cuenta.

### 3. Levantar el backend
```bash
make install        # crea el entorno e instala dependencias del backend
make setup          # crea backend/.env (puedes dejarlo como está para usar Ollama)
make dev-backend    # backend en http://localhost:8000
```
Déjalo corriendo en esa terminal.

> Por defecto el backend usa Ollama con el modelo `llama3.1`. Si descargaste otro modelo,
> edita `OLLAMA_MODEL` en `backend/.env` (p. ej. `OLLAMA_MODEL=qwen2.5:7b`) o elige el modelo
> en la pantalla de Ajustes de la app.

### 4. Compilar y abrir la app de escritorio (en otra terminal)
```bash
make app-init       # prepara el proyecto Flutter (linux, web) la primera vez
make app-linux      # compila el ejecutable
./app/build/linux/x64/release/bundle/tutoria
```
O, para desarrollo, simplemente:
```bash
make dev-app        # flutter run -d linux
```

---

## 📱 Uso

1. Abre la app y elige tu **nivel** (A1–C2).
2. Elige un **escenario** (restaurante, viajes, entrevista de trabajo…).
3. Escribe en inglés. El tutor te responde en inglés a tu nivel y, debajo de tu mensaje,
   te muestra las **correcciones** (lo que escribiste → lo correcto) y un **consejo** de gramática.
4. En **Ajustes** puedes cambiar el motor de IA:
   - **Open source (gratis)** → usa tu Ollama local.
   - **Claude / OpenAI** → pega tu API key (se guarda solo en este equipo).

---

## 🧠 Modelos

| Motor | Coste | Dónde corre | Calidad de correcciones |
|-------|-------|-------------|--------------------------|
| Qwen en línea | Gratis, 2 respuestas por minuto | OVHcloud (Europa) | Buena |
| Ollama (open source) | Gratis | Tu máquina | Buena con modelos 7B+; mejora con modelos más grandes |
| Claude (tu cuenta) | Por uso | Nube de Anthropic | La más alta |
| OpenAI (tu cuenta) | Por uso | Nube de OpenAI | Alta |

---

## 🗂️ Estructura

```
TutorIA-Conversacional/
├── backend/            # FastAPI + capa de proveedores (Ollama/Claude/OpenAI)
│   └── app/
│       ├── providers/  # ollama_provider, anthropic_provider, openai_provider, base
│       ├── routers/     # /api/chat, /api/scenarios, /health
│       └── schemas/     # modelos Pydantic (TutorTurn, Correction, LLMConfig)
├── app/                # app de escritorio Flutter (lib/ = código; linux/, web/)
├── Makefile            # comandos (ver `make help`)
└── docker-compose.yml  # backend en contenedor (opcional)
```

## 🛠️ Comandos útiles
```bash
make help          # lista todos los comandos
make dev-backend   # backend en :8000
make app-linux     # compila la app de escritorio
make app-web       # compila la versión web (opcional)
```

---

## ✨ Roadmap
- Voz / pronunciación.
- Test de nivel automático.
- Guardar progreso y errores frecuentes.

> El proyecto partió de una adaptación del tutor **Conversationally** (UC Berkeley) y fue
> reescrito como tutor de inglés multi-proveedor.

## 🤝 Contribuir

Toda ayuda sirve: código, pruebas en teléfonos reales, escenarios nuevos o reportes de correcciones equivocadas. Empieza por [CONTRIBUTING.md](CONTRIBUTING.md).

## ⚖️ Licencia

Copyright (C) 2026 Wilson Eduardo Jerez Hernández y quienes contribuyen.

El código está bajo **GNU AGPL, versión 3 o posterior** ([LICENSE](LICENSE)). Puedes usarlo, modificarlo y venderlo. Si distribuyes una versión modificada, o la ofreces a usuarios por la red, debes entregarles su código fuente bajo la misma licencia.

El proyecto partió de [Conversationally](https://github.com/team-langbot/conversationally), con licencia GPL-3.0, compatible con la AGPL-3.0. Créditos en [docs/creditos.md](docs/creditos.md).

Las librerías y los modelos conservan sus propias licencias, listadas en [android/CREDITOS.md](android/CREDITOS.md). La voz Supertonic 3 se descarga aparte y usa OpenRAIL, que restringe algunos usos: no es una licencia open source en sentido estricto.
