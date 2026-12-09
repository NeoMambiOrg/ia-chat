// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.neomambi.freedom.offlineai.platform.IosFiles
import com.neomambi.iachat.platform.IosPresenter
import com.neomambi.freedom.offlineai.platform.toByteArray
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeFolder
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePDF
import platform.UniformTypeIdentifiers.UTTypeSpreadsheet
import platform.UniformTypeIdentifiers.UTTypeText
import platform.UniformTypeIdentifiers.UTTypeXML
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Longest edge for images sent to the model; larger photos only cost memory and tokens. */
private const val MAX_IMAGE_EDGE = 2048.0

/**
 * UIKit keeps only weak references to picker delegates, so each one is held
 * here until its picker finishes.
 */
private val liveDelegates = mutableSetOf<NSObject>()

private fun onMain(block: () -> Unit) = dispatch_async(dispatch_get_main_queue(), block)

private class DocumentPickerDelegate(
    private val onUrls: (List<NSURL>) -> Unit,
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        liveDelegates.remove(this)
        onUrls(didPickDocumentsAtURLs.filterIsInstance<NSURL>())
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        liveDelegates.remove(this)
    }
}

private fun presentDocumentPicker(types: List<UTType>, asCopy: Boolean, onUrls: (List<NSURL>) -> Unit) {
    val picker = UIDocumentPickerViewController(forOpeningContentTypes = types, asCopy = asCopy)
    val delegate = DocumentPickerDelegate(onUrls)
    liveDelegates += delegate
    picker.delegate = delegate
    picker.allowsMultipleSelection = false
    IosPresenter.present(picker)
}

/** Reads a picked file (copy or security-scoped original) into memory. */
private fun readPicked(url: NSURL): Triple<ByteArray, String, String>? = runCatching {
    val scoped = url.startAccessingSecurityScopedResource()
    try {
        val path = url.path ?: return null
        val name = url.lastPathComponent ?: path.substringAfterLast('/')
        val mime = url.pathExtension?.let { UTType.typeWithFilenameExtension(it)?.preferredMIMEType }
            ?: "application/octet-stream"
        Triple(IosFiles.readBytes(path), name, mime)
    } finally {
        if (scoped) url.stopAccessingSecurityScopedResource()
    }
}.getOrNull()

/** Re-encodes to JPEG (HEIC photos are not decodable by the model) and caps the size. */
private fun normalizedJpeg(image: UIImage): ByteArray? {
    val (w, h) = image.size.useContents { width to height }
    if (w <= 0.0 || h <= 0.0) return null
    val ratio = minOf(MAX_IMAGE_EDGE / w, MAX_IMAGE_EDGE / h, 1.0)
    val format = UIGraphicsImageRendererFormat.defaultFormat().apply { scale = 1.0 }
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(w * ratio, h * ratio), format = format)
    // Drawing also bakes in the EXIF orientation.
    val scaled = renderer.imageWithActions { image.drawInRect(CGRectMake(0.0, 0.0, w * ratio, h * ratio)) }
    return UIImageJPEGRepresentation(scaled, 0.9)?.toByteArray()
}

@Composable
actual fun rememberFolderPicker(onPicked: (uri: String) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    return remember {
        {
            presentDocumentPicker(listOf(UTTypeFolder), asCopy = false) { urls ->
                urls.firstOrNull()?.absoluteString?.let { onMain { callback(it) } }
            }
        }
    }
}

/**
 * Not copied by the picker: models are gigabytes, so the importer streams
 * from the security-scoped original instead of duplicating it in the inbox.
 */
@Composable
actual fun rememberModelFilePicker(onPicked: (uri: String, displayName: String) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    return remember {
        {
            presentDocumentPicker(listOf(UTTypeItem), asCopy = false) { urls ->
                val url = urls.firstOrNull() ?: return@presentDocumentPicker
                val uri = url.absoluteString ?: return@presentDocumentPicker
                onMain { callback(uri, url.lastPathComponent ?: "model.bin") }
            }
        }
    }
}

private class PhotoPickerDelegate(
    private val onImage: (ByteArray) -> Unit,
) : NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        liveDelegates.remove(this)
        val provider = didFinishPicking.filterIsInstance<PHPickerResult>().firstOrNull()?.itemProvider ?: return
        provider.loadDataRepresentationForTypeIdentifier(UTTypeImage.identifier) { data: NSData?, _ ->
            val image = data?.let { UIImage.imageWithData(it) } ?: return@loadDataRepresentationForTypeIdentifier
            normalizedJpeg(image)?.let { bytes -> onMain { onImage(bytes) } }
        }
    }
}

@Composable
actual fun rememberImagePicker(onPicked: (bytes: ByteArray) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    return remember {
        {
            val config = PHPickerConfiguration().apply {
                filter = PHPickerFilter.imagesFilter
                selectionLimit = 1
            }
            val picker = PHPickerViewController(configuration = config)
            val delegate = PhotoPickerDelegate { callback(it) }
            liveDelegates += delegate
            picker.delegate = delegate
            IosPresenter.present(picker)
        }
    }
}

private class CameraDelegate(
    private val onImage: (ByteArray) -> Unit,
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        liveDelegates.remove(this)
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage ?: return
        normalizedJpeg(image)?.let { bytes -> onMain { onImage(bytes) } }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
        liveDelegates.remove(this)
    }
}

@Composable
actual fun rememberCameraPicker(onPicked: (bytes: ByteArray) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    return remember {
        {
            val source = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
            if (UIImagePickerController.isSourceTypeAvailable(source)) {
                val picker = UIImagePickerController().apply { sourceType = source }
                val delegate = CameraDelegate { callback(it) }
                liveDelegates += delegate
                picker.delegate = delegate
                IosPresenter.present(picker)
            } else {
                println("[PlatformPickers] camera not available on this device")
            }
        }
    }
}

@Composable
actual fun rememberAudioFilePicker(
    onPicked: (bytes: ByteArray, displayName: String, mime: String) -> Unit,
): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    return remember {
        {
            presentDocumentPicker(listOf(UTTypeAudio), asCopy = true) { urls ->
                val (bytes, name, mime) = urls.firstOrNull()?.let(::readPicked) ?: return@presentDocumentPicker
                onMain { callback(bytes, name, mime) }
            }
        }
    }
}

@Composable
actual fun rememberDocumentFilePicker(
    onPicked: (bytes: ByteArray, displayName: String, mime: String) -> Unit,
): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    return remember {
        {
            val types = listOfNotNull(
                UTTypeText,
                UTTypePDF,
                UTTypeJSON,
                UTTypeXML,
                UTTypeSpreadsheet,
                UTType.typeWithIdentifier("org.openxmlformats.wordprocessingml.document"),
                UTType.typeWithIdentifier("com.microsoft.word.doc"),
                UTTypeData,
            )
            presentDocumentPicker(types, asCopy = true) { urls ->
                val (bytes, name, mime) = urls.firstOrNull()?.let(::readPicked) ?: return@presentDocumentPicker
                onMain { callback(bytes, name, mime) }
            }
        }
    }
}

/**
 * iOS has no "create document" picker that returns a writable location
 * before the data exists. This hands back a staging file path right away;
 * [com.neomambi.iachat.share.IosChatShareService.exportToUri] writes the
 * archive there and then opens the system export picker to place it.
 */
@Composable
actual fun rememberIacnmSavePicker(onPicked: (uri: String) -> Unit): (suggestedName: String) -> Unit {
    val callback by rememberUpdatedState(onPicked)
    return remember {
        { suggestedName: String ->
            val dir = IosFiles.ensureDir("${IosFiles.tmpDir}/export")
            val name = IosFiles.sanitizeFileName(suggestedName, "conversacion.iacnm")
            IosFiles.delete("$dir/$name")
            callback("$dir/$name")
        }
    }
}
