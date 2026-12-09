# Neo Mambí IA Chat

**Inteligencia artificial que vive en tu teléfono.** Sin servidores. Sin internet. Sin que tus conversaciones salgan del dispositivo.

Neo Mambí IA Chat es un asistente de IA conversacional 100% local pensado para Cuba: un puente sobre la brecha tecnológica que durante años nos ha dejado fuera de las grandes plataformas en la nube. Aquí no necesitas tarjeta extranjera, ni VPN, ni datos móviles para conversar con un modelo de lenguaje moderno.
El modelo se descarga una vez, se queda en tu teléfono, y a partir de ahí todo corre en tu propio hardware.

## Por qué importa

Mientras el mundo migra hacia asistentes que dependen de centros de datos en otros países, miles de cubanos se quedan sin acceso por bloqueos, costos en USD o conexiones intermitentes. Neo Mambí IA Chat invierte el modelo:

- **Funciona sin internet** una vez instalado el modelo. Ideal para zonas con cobertura inestable o sin paquete de datos.
- **Sin cuentas, sin pagos recurrentes, sin suscripciones.** No hay servidor remoto que cobrar ni un país que te bloquee.
- **Tus datos no salen del teléfono.** Las conversaciones, documentos y notas de voz se procesan localmente. Privacidad real, no la del marketing.
- **Pensado para hardware limitado.** Soporta dispositivos Android modernos sin exigir gama alta — ofrecemos modelos pequeños y modelos grandes para que cada quien elija según su equipo.

## Cómo funciona

La app usa **LiteRT-LM**, el runtime ligero de Google AI Edge que ejecuta modelos cuantizados (`.litertlm`) directamente sobre la CPU/GPU de tu teléfono, sin enviar nada a servidores externos.

El flujo típico es simple:

1. **Eliges un modelo** en el catálogo integrado o importas el tuyo desde un archivo.
2. **Lo descargas una sola vez.** El gestor de descargas reanuda automáticamente si se corta la conexión y verifica el tamaño antes de habilitar el modelo.
3. **Conversas.** El modelo se carga en RAM y responde token a token, igual que los chatbots conocidos pero sin red.
4. **Tu historial se guarda localmente** en una base de datos cifrable del propio dispositivo, y al reabrir una conversación el modelo recuerda los turnos previos.

## Modelos disponibles

El catálogo incluye familias optimizadas para móvil, todas con licencias permisivas y publicadas por la comunidad open-source:

- **Gemma 3 / Gemma 3n** (Google) — multimodal (texto, imagen, audio en variantes E2B/E4B), excelente para uso general y dispositivos modestos.
- **Qwen 2.5 Instruct** (Alibaba) — multilingüe, fuerte en español, ideal para asistencia textual y código.
- **DeepSeek-R1 Distill** — modelo de razonamiento con cadena de pensamiento integrada para resolver problemas paso a paso.
- Y la posibilidad de **importar tu propio modelo** `.litertlm` si tienes uno fine-tuneado para un caso específico.

Cada modelo declara cuánta RAM mínima necesita y qué tipos de entrada acepta, así puedes elegir el que se ajusta a tu dispositivo.

## Qué puedes hacer

- **Chatear** con memoria conversacional persistente entre sesiones.
- **Adjuntar imágenes** y pedirle al modelo que las describa o analice (en modelos multimodales).
- **Adjuntar audios** o grabar tu voz directamente y dejar que el modelo los interprete.
- **Subir documentos** (PDF, TXT, etc.) y consultar su contenido — la app construye un índice vectorial local (RAG) para responder preguntas con cita al documento.
- **Regenerar respuestas** y navegar entre variantes para comparar resultados.
- **Configurar el sampler** (Top-K, Top-P, temperature, ventana de contexto) por modelo, sin tener que entrar al sistema operativo.
- **Tema claro y oscuro** que respeta los ajustes del sistema.

## Privacidad por diseño

- Todas las inferencias ocurren en el dispositivo. No hay telemetría, no hay analítica de conversación, no hay envío de prompts a la nube.
- Las descargas de modelos se hacen contra Hugging Face directamente; no pasamos por ningún proxy nuestro.
- El audio grabado, las imágenes adjuntas y los documentos vectorizados se guardan en almacenamiento privado de la app y puedes borrarlos cuando quieras desde la pantalla de adjuntos o desinstalando la app.

## Por una Cuba conectada al mundo, aunque la red diga que no

Esta aplicación nace de una idea simple: la IA no debería ser un privilegio geográfico. Si el modelo cabe en tu teléfono y tu teléfono está en tu bolsillo, no hay frontera ni embargo que valga.

**Neo Mambí IA Chat — IA local, soberana, libre.**
                                                            
---                                                                                                                                                                                                                                                                                                                     

### Requisitos

- Android 10 (API 29) o superior.
- 4 GB de RAM mínimo (recomendado 6 GB+ para modelos de mayor tamaño).
- Espacio libre según el modelo elegido (desde ~500 MB hasta ~5 GB).

### Permisos

- **Almacenamiento**: para guardar modelos descargados, conversaciones y adjuntos.
- **Cámara** (opcional): solo si decides tomar una foto para enviar al modelo.
- **Micrófono** (opcional): solo si decides grabar una nota de voz.
- **Notificaciones** (opcional): para mostrar el progreso de descarga del modelo en segundo plano.

Ningún permiso se usa para enviar datos a internet más allá de las descargas iniciales del modelo desde Hugging Face.