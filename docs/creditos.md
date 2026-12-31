# 📜 Créditos y Agradecimientos

Este proyecto es una adaptación del trabajo original del equipo de Conversationally de UC Berkeley. Agradecemos enormemente su contribución a la comunidad educativa y de IA.

## 👥 Equipo Original - UC Berkeley

El proyecto **Conversationally** fue desarrollado como parte del capstone de la Maestría en Ciencia de Datos de UC Berkeley:

### Desarrolladores Principales
- **Aastha Khanna** - Lead Developer & Architecture
- **Isabel Chan** - NLP & Machine Learning
- **Jess Matthews** - Frontend & UX Design
- **Mon Young** - Backend & API Development
- **Ram Senthamarai** - DevOps & Deployment

### Repositorio Original
- 📁 [team-langbot/conversationally](https://github.com/team-langbot/conversationally)
- 🌐 [Demo original](https://conversationally.herokuapp.com/)

## 🏆 Reconocimientos

### UC Berkeley
- **MIDS Program** - Master of Information and Data Science
- **Profesores y mentores** del programa capstone
- **Berkeley Institute for Data Science (BIDS)**

### Tecnologías y Modelos Utilizados

#### Modelos de Lenguaje
- **Mistral AI** - Modelo Mistral 7B Instruct
- **Sentence Transformers** - Modelo paraphrase-multilingual-MiniLM-L12-v2
- **BETO** - Modelo BERT para español entrenado por el DCC de la Universidad de Chile

#### Frameworks y Librerías
- **FastAPI** - Backend framework Python
- **React** - Frontend framework JavaScript
- **AWS** - Plataforma cloud original (Lambda, S3, API Gateway)
- **Hugging Face** - Modelos y datasets pre-entrenados

#### Diseño de la interfaz
- **[SmallTalk](https://github.com/siranshen/small-talk)** - Copyright 2023 Siran Shen, licencia Apache-2.0. La app de `app/` adapta a Flutter su diseño: barra lateral, cuadrícula de situaciones, burbujas, caja de mensaje con micrófono, colores y pantalla de repaso.

#### Voz de la app web
- **sherpa-onnx** - Apache-2.0. Ejecuta Supertonic 3 (OpenRAIL) y Whisper base (MIT); detalles en [android/CREDITOS.md](../android/CREDITOS.md).

#### Datasets
- **COWS-L2H** - Dataset para corrección gramatical en español
- **Various conversational datasets** para entrenamiento

## 🔄 Adaptación Local

Esta versión desktop ha sido adaptada por la comunidad para permitir ejecución local sin dependencias cloud:

### Cambios Principales
- **Migración de AWS a Docker** - Contenerización local
- **Modelos cuantizados** - Reducción de requisitos de hardware
- **Frontend simplificado** - HTML/CSS/JS vanilla
- **Configuración local** - Variables de entorno y archivos de configuración

### Mejoras Implementadas
- **Optimización de memoria** - Uso eficiente de recursos locales
- **Caché de respuestas** - Mejora de rendimiento
- **Health checks** - Monitoreo de estado del sistema
- **Logging estructurado** - Mejor debugging

## 📄 Licencias

### Código Original
- **Conversationally** - Licencia GPL-3.0 del equipo original
- **Repositorio**: [team-langbot/conversationally](https://github.com/team-langbot/conversationally)

### Adaptación Desktop
- **Código nuevo** - AGPL-3.0 o posterior, compatible con la GPL-3.0 del original (ver [LICENSE](../LICENSE))
- **Models y datasets** - Licencias individuales de cada proyecto

### Terceros
- **Mistral 7B** - Apache 2.0
- **Sentence Transformers** - Apache 2.0
- **BETO** - Apache 2.0
- **FastAPI** - MIT

## 🤝 Contribuciones

### A la Versión Original
Si quieres contribuir al proyecto original de UC Berkeley:
- 📧 Contactar al equipo a través de su GitHub
- 🐛 Reportar issues en el repositorio original
- 💡 Sugerir mejoras via Pull Requests

### A esta Adaptación
Para contribuir a esta versión desktop:
- 🔄 Fork de este repositorio
- 🐛 Abrir issues para bugs o sugerencias
- 💡 Enviar Pull Requests con mejoras
- 📖 Mejorar la documentación

## 📚 Recursos Adicionales

### Documentación Técnica
- [Documentación de Sentence Transformers](https://www.sbert.net/)
- [Guía de Mistral 7B](https://docs.mistral.ai/)
- [FastAPI Documentation](https://fastapi.tiangolo.com/)

### Tutoriales y Guías
- [Fine-tuning de BERT para español](https://github.com/dccuchile/beto)
- [Quantización de modelos con llama.cpp](https://github.com/ggerganov/llama.cpp)
- [Docker para aplicaciones de IA](https://docs.docker.com/)

### Comunidades
- **r/MachineLearning** - Reddit community
- **Stack Overflow** - Soporte técnico
- **Hugging Face Forums** - Comunidad de NLP

## 🙏 Agradecimiento Especial

Un agradecimiento especial al equipo de UC Berkeley por:

1. **Compartir su código** - Permitiendo que otros aprendan y construyan sobre su trabajo
2. **Documentación clara** - Facilitando la comprensión del sistema
3. **Enfoque educativo** - Creando herramientas que realmente ayudan a aprender
4. **Espíritu open source** - Fomentando la colaboración y conocimiento compartido

## 📞 Contacto

### Para esta Adaptación
- 📧 Issues de GitHub: [wilwil186/TutorIA-Conversacional](https://github.com/wilwil186/TutorIA-Conversacional)
- 🐛 Reportar bugs y sugerencias via Issues

### Para el Proyecto Original
- 📧 Repositorio: [team-langbot/conversationally](https://github.com/team-langbot/conversationally)
- 🌐 Contactar al equipo original a través de GitHub

---

**"El conocimiento compartido es conocimiento multiplicado"** - Este proyecto es un ejemplo perfecto de cómo la colaboración y el espíritu open source pueden crear herramientas educativas poderosas y accesibles para todos.

---

*Última actualización: Febrero 2026*
