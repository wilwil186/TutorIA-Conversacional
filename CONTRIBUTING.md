# Cómo contribuir

Gracias por ayudar. Puedes escribir en español o en inglés.

## Por dónde empezar

- **Sin programar:** prueba el APK en tu teléfono y abre un issue con el modelo, la RAM y cuánto tardó en responder. También sirven las correcciones equivocadas del tutor.
- **Programando:** busca issues con la etiqueta `good first issue`. Para un cambio grande, abre antes un issue y lo conversamos.

## Preparar el entorno

**App Android** (`android/`): JDK 21 y el SDK de Android con la plataforma 37.0.

```bash
cd android
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew assembleDebug testDebugUnitTest
```

El APK es solo para arm64. En un emulador x86_64 agrega `-Pabis=x86_64`. El diseño está en [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).

**App de escritorio** (`app/` y `backend/`): sigue el [README](README.md) y revisa con `cd app && flutter analyze`.

## Reglas

- La app Android funciona **100 % en el teléfono**. No se aceptan servicios en la nube, claves ni telemetría. Solo se permite descargar modelos.
- El código Kotlin va **sin comentarios**; los nombres y los textos de la interfaz, en español.
- Un commit por cambio, con un mensaje claro.
- Si cambias un prompt, muestra en el pull request frases de prueba con el resultado de antes y de después.
- No subas modelos, claves ni material con derechos de autor, como contenido de libros de texto.

## Pull requests

1. Haz un fork y crea una rama desde `main`.
2. Comprueba que compila y que pasan las pruebas.
3. Explica qué cambia y cómo lo probaste.

## Licencia de tus aportes

Al contribuir aceptas publicar tu aporte bajo **AGPL-3.0 o posterior**, la licencia del proyecto. Conservas tus derechos de autor.

Firma tus commits con `git commit -s`. Con eso declaras que puedes aportar ese código, según el [Developer Certificate of Origin](https://developercertificate.org/). Si incluyes código ajeno, indica su origen y una licencia compatible: MIT, BSD, Apache-2.0, GPL-3.0 o AGPL-3.0.
