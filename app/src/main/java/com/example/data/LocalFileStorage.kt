package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class StoredFileResult(
    val localFilePath: String,
    val fileName: String,
    val mimeType: String
)

class LocalFileStorage(private val context: Context) {

    private val attachmentsDir: File
        get() = File(context.filesDir, "attachments").apply { if (!exists()) mkdirs() }

    private val cameraCacheDir: File
        get() = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }

    private val authority: String
        get() = "${context.packageName}.fileprovider"

    fun createTempCameraCapture(): Pair<File, Uri> {
        val tempFile = File(cameraCacheDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, authority, tempFile)
        return tempFile to uri
    }

    fun getContentUriForFile(localFilePath: String): Uri? {
        val file = File(localFilePath)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(context, authority, file)
        }.getOrNull()
    }

    suspend fun saveCompressedImageFromUri(
        sourceUri: Uri,
        preferredName: String? = null
    ): StoredFileResult? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            // 1. Read EXIF orientation if present
            val orientation = resolver.openInputStream(sourceUri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            // 2. Measure bounds without loading pixels into memory
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return@runCatching null
            }

            val sampleSize = calculateInSampleSize(
                boundsOptions.outWidth,
                boundsOptions.outHeight,
                MAX_IMAGE_DIMENSION_PX
            )
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            val decoded = resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@runCatching null

            // 3. Apply EXIF rotation + final scale to <= 1600px
            val processed = transformBitmap(decoded, orientation, MAX_IMAGE_DIMENSION_PX)
            if (processed !== decoded) {
                decoded.recycle()
            }

            val fileId = UUID.randomUUID().toString().take(8)
            val outFile = File(attachmentsDir, "img_${System.currentTimeMillis()}_$fileId.jpg")
            FileOutputStream(outFile).use { out ->
                processed.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                out.flush()
            }
            processed.recycle()

            val displayName = preferredName?.takeIf { it.isNotBlank() }
                ?: queryDisplayName(sourceUri)?.takeIf { it.isNotBlank() }
                ?: "Foto_${fileId}.jpg"

            StoredFileResult(
                localFilePath = outFile.absolutePath,
                fileName = displayName,
                mimeType = "image/jpeg"
            )
        }.getOrNull()
    }

    suspend fun copyDocumentFromUri(sourceUri: Uri): StoredFileResult? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val originalName = queryDisplayName(sourceUri)
                ?.takeIf { it.isNotBlank() }
                ?: "Archivo_${System.currentTimeMillis()}"
            val mimeType = resolver.getType(sourceUri)
                ?.takeIf { it.isNotBlank() }
                ?: inferMimeTypeFromName(originalName)

            val safeName = sanitizeFileName(originalName)
            val fileId = UUID.randomUUID().toString().take(8)
            val destFile = File(attachmentsDir, "doc_${fileId}_$safeName")

            val copied = resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                    true
                }
            } ?: false

            if (!copied || !destFile.exists()) {
                destFile.delete()
                return@runCatching null
            }

            StoredFileResult(
                localFilePath = destFile.absolutePath,
                fileName = originalName,
                mimeType = mimeType
            )
        }.getOrNull()
    }

    suspend fun deleteFileAtPath(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val target = File(path).canonicalFile
            val attachmentsPrefix = attachmentsDir.canonicalFile.path + File.separator
            val cachePrefix = cameraCacheDir.canonicalFile.path + File.separator
            if (target.exists() &&
                (target.path.startsWith(attachmentsPrefix) ||
                    target.path.startsWith(cachePrefix))
            ) {
                target.delete()
            }
        }
    }

    suspend fun cleanOldCameraCache(maxAgeMillis: Long = 24L * 60L * 60L * 1000L) =
        withContext(Dispatchers.IO) {
            runCatching {
                val cutoff = System.currentTimeMillis() - maxAgeMillis
                cameraCacheDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.lastModified() < cutoff) {
                        file.delete()
                    }
                }
            }
        }

    suspend fun cleanOrphanAttachments(referencedPaths: Set<String>) =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalizedReferenced = referencedPaths
                    .mapNotNull { path -> runCatching { File(path).canonicalPath }.getOrNull() }
                    .toSet()
                attachmentsDir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        val canonical = runCatching { file.canonicalPath }.getOrNull()
                        if (canonical != null && canonical !in normalizedReferenced) {
                            file.delete()
                        }
                    }
                }
            }
        }

    suspend fun deleteAllAttachments() = withContext(Dispatchers.IO) {
        runCatching {
            attachmentsDir.listFiles()?.forEach { if (it.isFile) it.delete() }
            cameraCacheDir.listFiles()?.forEach { if (it.isFile) it.delete() }
        }
    }

    suspend fun getAttachmentsStorageBytes(): Long = withContext(Dispatchers.IO) {
        runCatching {
            attachmentsDir.listFiles()
                ?.filter { it.isFile }
                ?.sumOf { it.length() }
                ?: 0L
        }.getOrDefault(0L)
    }

    fun formatBytesFriendly(bytes: Long): String {
        return when {
            bytes <= 0L -> "0 KB"
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return cleaned.takeLast(64).ifBlank { "archivo" }
    }

    private fun inferMimeTypeFromName(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext.isEmpty()) return "application/octet-stream"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) {
                "pdf" -> "application/pdf"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                else -> "application/octet-stream"
            }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while ((largest / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun transformBitmap(bitmap: Bitmap, orientation: Int, maxDim: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }

        val largest = max(bitmap.width, bitmap.height)
        if (largest > maxDim) {
            val scale = maxDim.toFloat() / largest.toFloat()
            matrix.postScale(scale, scale)
        }

        return if (matrix.isIdentity) {
            bitmap
        } else {
            val outW = bitmap.width.coerceAtLeast(1)
            val outH = bitmap.height.coerceAtLeast(1)
            val result = Bitmap.createBitmap(bitmap, 0, 0, outW, outH, matrix, true)
            if (max(result.width, result.height) > maxDim) {
                val scale = maxDim.toFloat() / max(result.width, result.height).toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    result,
                    (result.width * scale).roundToInt().coerceAtLeast(1),
                    (result.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== result) result.recycle()
                scaled
            } else {
                result
            }
        }
    }

    companion object {
        private const val MAX_IMAGE_DIMENSION_PX = 1600
        private const val JPEG_QUALITY = 82
    }
}
