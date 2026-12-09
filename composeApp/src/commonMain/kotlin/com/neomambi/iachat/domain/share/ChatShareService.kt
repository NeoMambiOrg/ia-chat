// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.share

/**
 * Platform glue that turns an [ExportPackage] (manifest envelope + named
 * attachment bytes) into a `.iacnm` ZIP file on disk and invokes the OS
 * share sheet so the user can send it via WhatsApp, email, file manager
 * "Save to" etc. The actual disk + Intent work lives in the Android
 * implementation; this interface keeps the ViewModel in commonMain.
 */
interface ChatShareService {
    suspend fun exportAndShare(exportPackage: ExportPackage): Result<Unit>

    /**
     * Writes the packaged export to the destination URI the user picked via
     * the SAF "Save As" picker. This is the explicit "Guardar como archivo"
     * path, separate from [exportAndShare] which opens a generic share
     * sheet. File managers don't usually subscribe to SEND for zip MIME,
     * so the share sheet alone doesn't surface save-to-folder targets —
     * SAF does that natively.
     */
    suspend fun exportToUri(exportPackage: ExportPackage, destinationUri: String): Result<Unit>
}

/**
 * Reads a `.nmiac` payload from disk (or content URI) and returns its parsed
 * envelope. Attachment bytes (if inlined) are still base64-encoded inside the
 * envelope — the importer in domain takes care of decoding and persisting them
 * to the app's attachment storage.
 */
interface ChatImportSource {
    /**
     * Reads the bytes for the import URI. Returns null when the URI cannot be
     * resolved. Implementations should not throw; instead surface as null +
     * caller decides.
     */
    suspend fun readBytes(uri: String): ByteArray?
}
