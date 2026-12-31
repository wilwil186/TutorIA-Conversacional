import argparse
import os
import subprocess
import sys
import threading
import time
import urllib.request
from pathlib import Path

from dotenv import load_dotenv

HOST = "127.0.0.1"
PUERTO = 8765
URL = f"http://{HOST}:{PUERTO}"
MINUTOS_SIN_USO = 60
RAIZ = Path(os.getenv("TUTORIA_RAIZ", "/opt/tutoria"))


def activo() -> bool:
    try:
        with urllib.request.urlopen(f"{URL}/health", timeout=2) as respuesta:
            return b"healthy" in respuesta.read()
    except OSError:
        return False


def iniciar_servidor():
    import uvicorn

    from app.main import app

    ultimo_uso = [time.monotonic()]

    async def con_registro(scope, receive, send):
        ultimo_uso[0] = time.monotonic()
        await app(scope, receive, send)

    servidor = uvicorn.Server(uvicorn.Config(con_registro, host=HOST, port=PUERTO, log_level="warning"))
    hilo = threading.Thread(target=servidor.run, daemon=True)
    hilo.start()
    while not servidor.started:
        if not hilo.is_alive():
            sys.exit(f"TutorIA no pudo usar el puerto {PUERTO}. ¿Lo ocupa otro programa?")
        time.sleep(0.05)
    return servidor, hilo, ultimo_uso


def mantener_activo():
    while True:
        time.sleep(300)
        activo()


def main():
    opciones = argparse.ArgumentParser(prog="tutoria", description="Tutor de inglés con IA")
    modo = opciones.add_mutually_exclusive_group()
    modo.add_argument("--web", action="store_true", help="abre TutorIA en el navegador")
    modo.add_argument("--servidor", action="store_true", help="solo inicia el servidor, sin abrir nada")
    elegido = opciones.parse_args()

    configuracion = Path(os.getenv("XDG_CONFIG_HOME") or Path.home() / ".config") / "tutoria" / "env"
    load_dotenv(configuracion)
    os.environ.setdefault("OLLAMA_MODEL", "qwen2.5:7b")
    os.environ["TUTORIA_WEB_DIR"] = str(RAIZ / "web")

    propio = None if activo() else iniciar_servidor()

    if not elegido.web and not elegido.servidor:
        threading.Thread(target=mantener_activo, daemon=True).start()
        codigo = subprocess.call([str(RAIZ / "app" / "tutoria")])
        if propio:
            propio[0].should_exit = True
            propio[1].join(5)
        sys.exit(codigo)

    print(f"TutorIA está en {URL}", flush=True)
    if elegido.web:
        subprocess.Popen(["xdg-open", URL], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if propio:
        servidor, hilo, ultimo_uso = propio
        try:
            while hilo.is_alive():
                hilo.join(5)
                if elegido.web and time.monotonic() - ultimo_uso[0] > MINUTOS_SIN_USO * 60:
                    servidor.should_exit = True
        except KeyboardInterrupt:
            servidor.should_exit = True
            hilo.join(5)


if __name__ == "__main__":
    main()
