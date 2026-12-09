// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat

import com.neomambi.freedom.offlineai.OfflineAiStrings

/** Spanish texts for the messages produced by the Freedom Offline AI SDK. */
object IaChatStrings : OfflineAiStrings() {
    override fun modelFileNotFound(path: String) = "Archivo del modelo no encontrado: $path"
    override val modelLoadFailed = "Error al cargar el modelo"
    override val conversationResetFailed = "Error al reiniciar conversación"
    override val inferenceFailed = "Error de inferencia"
    override val inferenceStartFailed = "Error al iniciar inferencia"
    override val outdatedModel =
        "Este modelo se descargó para una versión anterior de la app y ya no es compatible. " +
            "Ve a Modelos, bórralo y vuelve a descargarlo."

    override val downloadNotificationChannel = "Descargas de modelos"
    override val downloadInProgress = "Descargando modelo"
    override val downloadFailed = "Error de descarga"
    override val downloadPausedTitle = "Descarga en pausa"
    override fun downloadPausedText(modelName: String) = "$modelName seguirá descargándose cuando vuelva la conexión."
    override val downloadFailedTitle = "La descarga falló"
    override fun downloadFailedText(modelName: String) = "No se pudo descargar $modelName. Abre IA Chat para reintentar."
    override fun downloadIncomplete(copied: Long, expected: Long) =
        "Descarga incompleta: $copied/$expected bytes. Reintenta para reanudar."
    override val downloadRenameFailed = "No se pudo renombrar el archivo descargado"
    override fun downloadTooSmall(length: Long) =
        "El archivo descargado es demasiado pequeño ($length bytes). El servidor pudo haber devuelto un error en vez del modelo. Intenta de nuevo."
    override val downloadEmpty = "El archivo descargado está vacío. Intenta de nuevo."
    override val downloadHtmlPage =
        "La descarga devolvió una página HTML en vez del modelo. Verifica que el modelo siga publicado y vuelve a intentarlo."
    override val downloadLfsPointer =
        "El servidor devolvió un puntero de Git LFS en vez del modelo. El archivo puede haber sido movido o requiere autenticación."
    override val fileReadFailed = "No se pudo leer el archivo"

    override val importSourceOpenFailed = "No se pudo abrir el archivo de origen"
    override val importTargetCreateFailed = "No se pudo crear el destino"
    override val unknownError = "Error desconocido"
    override val fileMoveFailed = "No se pudo mover el archivo"
    override fun fileReadFailed(path: String) = "No se pudo leer $path"
    override fun fileWriteFailed(path: String) = "No se pudo escribir $path"

    override fun pdfTruncated(maxChars: Int) = "\n\n[…PDF truncado tras $maxChars caracteres…]"

    override val microphonePermissionMissing = "Sin permiso de micrófono"
    override val microphoneUnavailable = "No hay micrófono disponible en este dispositivo."
    override val recordingStartFailed = "No se pudo iniciar la grabación"
    override val activateMicrophone = "activar el micrófono"
    override fun audioActionFailed(action: String, detail: String?) =
        "No se pudo $action: ${detail ?: "error desconocido"}"

    override fun embedderModelMissing(filesDir: String) =
        "No se encontró el modelo de embeddings. Coloca un .tflite en " +
            "assets/embeddings/embedder.tflite o $filesDir/embeddings/embedder.tflite"
}
