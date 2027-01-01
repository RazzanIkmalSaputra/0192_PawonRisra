package com.pawonrisra.app.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class InvalidImageFormatException : Exception()
class InvalidFilePathException : Exception()
class FileTooLargeException : Exception()

enum class LocalFileCategory {
    PRODUCT_IMAGE,
    PAYMENT_PROOF
}

data class SavedLocalFile(
    val file: File,
    val name: String,
    val category: LocalFileCategory,
    val sizeBytes: Long,
    val lastModified: Long
)

class FileStorageHelper(private val context: Context) {

    companion object {
        const val PAYMENT_PROOF_DIR = "payment_proofs"
        const val PRODUCT_IMAGE_DIR = "product_images"
        private const val FILE_PREFIX = "payment_order_"
        private const val PRODUCT_FILE_PREFIX = "product_"
        private const val BYTES_PER_KB = 1024L
        private const val MAX_UPLOAD_SIZE_MB = 2L
        private const val MAX_FILE_SIZE_BYTES = MAX_UPLOAD_SIZE_MB * BYTES_PER_KB * BYTES_PER_KB
        private const val MIME_JPEG = "image/jpeg"
        private const val MIME_JPG = "image/jpg"
        private const val MIME_PNG = "image/png"
        private const val EXT_JPG = "jpg"
        private const val EXT_JPEG = "jpeg"
        private const val EXT_PNG = "png"
        private const val EXTENSION_SEPARATOR = '.'
        private const val EMPTY_STRING = ""
        private const val ZERO_INDEX = 0

        private val MIME_TO_EXT = mapOf(
            MIME_JPEG to EXT_JPG,
            MIME_JPG to EXT_JPG,
            MIME_PNG to EXT_PNG
        )

        private val ALLOWED_EXT = setOf(EXT_JPG, EXT_JPEG, EXT_PNG)
    }

    suspend fun savePaymentProofCopy(orderId: Int, uri: Uri): Result<File> =
        saveImageCopy(
            dirName = PAYMENT_PROOF_DIR,
            fileNamePrefix = "${FILE_PREFIX}${orderId}_",
            uri = uri
        )

    suspend fun saveProductImageCopy(uri: Uri): Result<File> =
        saveImageCopy(
            dirName = PRODUCT_IMAGE_DIR,
            fileNamePrefix = PRODUCT_FILE_PREFIX,
            uri = uri
        )

    suspend fun listSavedFiles(): List<SavedLocalFile> = withContext(Dispatchers.IO) {
        val result = mutableListOf<SavedLocalFile>()
        listOf(
            PRODUCT_IMAGE_DIR to LocalFileCategory.PRODUCT_IMAGE,
            PAYMENT_PROOF_DIR to LocalFileCategory.PAYMENT_PROOF
        ).forEach { (dirName, category) ->
            val dir = File(context.filesDir, dirName)
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()
                    ?.filter { it.isFile }
                    ?.forEach { file ->
                        result.add(
                            SavedLocalFile(
                                file = file,
                                name = file.name,
                                category = category,
                                sizeBytes = file.length(),
                                lastModified = file.lastModified()
                            )
                        )
                    }
            }
        }
        result.sortedByDescending { it.lastModified }
    }

    suspend fun deleteSavedFile(file: File): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val basePath = context.filesDir.canonicalPath.trimEnd(File.separatorChar) + File.separator
            if (!file.canonicalPath.startsWith(basePath)) {
                return@withContext Result.failure(InvalidFilePathException())
            }
            if (!file.exists()) {
                return@withContext Result.success(false)
            }
            Result.success(file.delete())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSavedFileByPath(path: String?): Result<Boolean> {
        if (path.isNullOrBlank()) return Result.success(false)
        return deleteSavedFile(File(path))
    }

    fun getFileName(uri: Uri): String? = queryDisplayName(uri)

    fun getImageMimeType(file: File): String {
        return when (file.extension.lowercase(Locale.ROOT)) {
            EXT_PNG -> MIME_PNG
            else -> MIME_JPEG
        }
    }

    private suspend fun saveImageCopy(
        dirName: String,
        fileNamePrefix: String,
        uri: Uri
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val extension = resolveImageExtension(uri)
                ?: return@withContext Result.failure(InvalidImageFormatException())

            val targetDir = File(context.filesDir, dirName).apply {
                if (!exists()) mkdirs()
            }
            val targetFile = File(
                targetDir,
                "${fileNamePrefix}${System.currentTimeMillis()}$EXTENSION_SEPARATOR$extension"
            )

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException())

            inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }

            if (targetFile.length() > MAX_FILE_SIZE_BYTES) {
                targetFile.delete()
                return@withContext Result.failure(FileTooLargeException())
            }

            Result.success(targetFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveImageExtension(uri: Uri): String? {
        val mimeType = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT)
        MIME_TO_EXT[mimeType]?.let { return it }

        val displayName = queryDisplayName(uri) ?: return null
        val ext = displayName.substringAfterLast(EXTENSION_SEPARATOR, EMPTY_STRING).lowercase(Locale.ROOT)
        return when {
            ext == EXT_JPEG -> EXT_JPG
            ext in ALLOWED_EXT -> ext
            else -> null
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= ZERO_INDEX) cursor.getString(idx) else null
            } else null
        }
    }
}