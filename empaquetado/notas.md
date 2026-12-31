**Novedades**

- Qwen en línea: gratis, sin cuenta ni clave, con unas 2 respuestas por minuto. Los mensajes se procesan en OVHcloud (Europa).
- Diseño nuevo, adaptado de [SmallTalk](https://github.com/siranshen/small-talk) (Apache-2.0), con más situaciones, tema libre y repaso de errores.
- La app Android ya no descarga modelos: usa internet y la voz del teléfono.

**Instalar**

- **Android 10 o superior:** instala `TutorIA-0.2.0.apk`. `TutorIA-0.1.0-arm64.apk` es la versión anterior, que funciona sin internet después de descargar 2,8 GB.
- **Debian y Ubuntu:** descarga el archivo `.deb` e instálalo con `sudo apt install ./tutoria_*.deb`. Ábrelo desde el menú o en el navegador con `tutoria --web`.

**Límites conocidos**

- La app Android se probó en un emulador; faltan pruebas de voz en teléfonos reales.
- El `.deb` no incluye los modelos de voz: en el navegador el micrófono no funciona y el tutor usa la voz del navegador, si hay una.

Más detalles en el [README](https://github.com/wilwil186/TutorIA-Conversacional#readme).
