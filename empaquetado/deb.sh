#!/bin/bash
set -euo pipefail

raiz=$(cd "$(dirname "$0")/.." && pwd)
flutter=${FLUTTER:-flutter}
python=${PYTHON:-python3}
version=$(sed -n 's/^version: *\([0-9.]*\).*/\1/p' "$raiz/app/pubspec.yaml")
servidor=http://127.0.0.1:8765
trabajo=$(mktemp -d)
trap 'rm -rf "$trabajo"' EXIT
paquete=$trabajo/paquete
destino=$paquete/opt/tutoria

cd "$raiz/app"
"$flutter" pub get
"$flutter" build linux --release --dart-define=TUTORIA_BACKEND=$servidor
"$flutter" build web --release --no-web-resources-cdn --dart-define=TUTORIA_BACKEND=$servidor

"$python" -m venv "$trabajo/venv"
"$trabajo/venv/bin/pip" install -q -r "$raiz/backend/requirements.txt" pyinstaller==6.22.3
cd "$raiz/backend"
"$trabajo/venv/bin/pyinstaller" --noconfirm --log-level WARN --onedir --name servidor \
  --paths . --collect-submodules app --collect-submodules uvicorn \
  --hidden-import ollama --hidden-import anthropic --hidden-import openai \
  --distpath "$trabajo/dist" --workpath "$trabajo/build" --specpath "$trabajo" escritorio.py

install -d "$destino" "$paquete/DEBIAN" "$paquete/usr/bin" "$paquete/usr/share/doc/tutoria"
cp -r "$raiz/app/build/linux/x64/release/bundle" "$destino/app"
cp -r "$raiz/app/build/web" "$destino/web"
cp -r "$trabajo/dist/servidor" "$destino/servidor"
ln -s /opt/tutoria/servidor/servidor "$paquete/usr/bin/tutoria"
install -Dm644 "$raiz/empaquetado/tutoria.desktop" "$paquete/usr/share/applications/tutoria.desktop"
install -Dm644 "$raiz/empaquetado/tutoria.svg" "$paquete/usr/share/icons/hicolor/scalable/apps/tutoria.svg"
install -Dm644 "$raiz/LICENSE" "$paquete/usr/share/doc/tutoria/copyright"
chmod -R u=rwX,go=rX "$paquete"

glibc=$(find "$destino" -type f \( -name '*.so*' -o -perm -u+x \) -exec objdump -T {} + 2>/dev/null |
  grep -oE 'GLIBC_2\.[0-9]+' | sort -uV | tail -1 | cut -d_ -f2)

cat > "$paquete/DEBIAN/control" <<FIN
Package: tutoria
Version: $version
Architecture: amd64
Maintainer: TutorIA <wilwil186@users.noreply.github.com>
Installed-Size: $(du -sk "$paquete" | cut -f1)
Depends: libc6 (>= $glibc), libgtk-3-0t64 | libgtk-3-0, libstdc++6, libegl1, libgl1, libgles2, xdg-utils
Recommends: speech-dispatcher
Section: education
Priority: optional
Homepage: https://github.com/wilwil186/TutorIA-Conversacional
Description: Tutor de inglés con IA para hispanohablantes
 Conversa en inglés según tu nivel y recibe correcciones en español.
 Se abre como app de escritorio o en el navegador con "tutoria --web".
 Usa modelos locales con Ollama, que se instala aparte, o una cuenta
 propia de Claude u OpenAI.
FIN

mkdir -p "$raiz/dist"
salida=$raiz/dist/tutoria_${version}_amd64.deb
dpkg-deb --root-owner-group --build "$paquete" "$salida"
