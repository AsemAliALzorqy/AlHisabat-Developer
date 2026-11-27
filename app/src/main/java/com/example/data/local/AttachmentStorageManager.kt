package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.entity.AttachmentEntity
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.UUID

class InsufficientStorageException(message: String) : Exception(message)
class UnsupportedAttachmentException(message: String) : Exception(message)

class AttachmentStorageManager(private val context: Context) {

    companion object {
        const val MAX_ATTACHMENT_BYTES = 20L * 1024L * 1024L // 20 MB
        private const val SAFETY_FREE_SPACE_BYTES = 5L * 1024L * 1024L // 5 MB

        private val ALLOWED_MIME_TYPES = setOf(
            "application/pdf",
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp",
            "image/gif",
            "image/heic",
            "image/heif"
        )
    }

    fun attachmentsDir(): File {
        val dir = File(context.filesDir, "attachments")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun resolveFile(relativePath: String): File {
        val clean = File(relativePath).name
        return File(attachmentsDir(), clean)
    }

    fun isSupportedMimeType(mimeType: String?): Boolean {
        if (mimeType == null) return false
        val lower = mimeType.lowercase()
        return lower in ALLOWED_MIME_TYPES || (lower.startsWith("image/") && !lower.contains("svg"))
    }

    @Throws(InsufficientStorageException::class, UnsupportedAttachmentException::class)
    fun saveFromUri(
        uri: Uri,
        transactionId: String,
        personId: String
    ): AttachmentEntity {
        val resolver = context.contentResolver
        val detectedMime = resolver.getType(uri)?.lowercase()
        val displayName = queryDisplayName(uri) ?: "attachment"

        val effectiveMime = when {
            isSupportedMimeType(detectedMime) -> detectedMime!!
            displayName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            displayName.endsWith(".jpg", ignoreCase = true) || displayName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            displayName.endsWith(".png", ignoreCase = true) -> "image/png"
            displayName.endsWith(".webp", ignoreCase = true) -> "image/webp"
            else -> throw UnsupportedAttachmentException("نوع الملف غير مدعوم أو غير آمن. يُسمح فقط بالصور وملفات PDF.")
        }

        if (effectiveMime.contains("html") || effectiveMime.contains("script") || effectiveMime.contains("svg")) {
            throw UnsupportedAttachmentException("لا يُسمح بإرفاق ملفات HTML أو سكربتات لأسباب أمنية.")
        }

        val inputStream = resolver.openInputStream(uri)
            ?: throw IllegalStateException("تعذّر قراءة الملف المحدد من الجهاز.")

        return inputStream.use { stream ->
            saveFromStream(
                inputStream = stream,
                originalFileName = displayName,
                mimeType = effectiveMime,
                transactionId = transactionId,
                personId = personId
            )
        }
    }

    @Throws(InsufficientStorageException::class, UnsupportedAttachmentException::class)
    fun saveFromStream(
        inputStream: InputStream,
        originalFileName: String,
        mimeType: String,
        transactionId: String,
        personId: String
    ): AttachmentEntity {
        if (!isSupportedMimeType(mimeType)) {
            throw UnsupportedAttachmentException("نوع الملف غير مدعوم. يُسمح فقط بالصور وملفات PDF.")
        }

        val dir = attachmentsDir()
        if (dir.usableSpace < SAFETY_FREE_SPACE_BYTES) {
            throw InsufficientStorageException("لا توجد مساحة تخزين كافية على الجهاز لحفظ المرفق.")
        }

        val id = UUID.randomUUID().toString()
        val ext = guessExtension(originalFileName, mimeType)
        val safeBase = originalFileName
            .substringBeforeLast('.')
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]"), "_")
            .take(40)
            .ifBlank { "file" }
        val localFileName = "${id}_${safeBase}.$ext"
        val tempFile = File(dir, "$localFileName.tmp")
        val targetFile = File(dir, localFileName)

        var totalBytes = 0L
        val digest = MessageDigest.getInstance("SHA-256")

        try {
            FileOutputStream(tempFile).use { out ->
                val buffer = ByteArray(8192)
                var read = inputStream.read(buffer)
                while (read != -1) {
                    totalBytes += read
                    if (totalBytes > MAX_ATTACHMENT_BYTES) {
                        throw UnsupportedAttachmentException("حجم المرفق يتجاوز الحد المسموح (20 ميجابايت).")
                    }
                    if (dir.usableSpace < SAFETY_FREE_SPACE_BYTES) {
                        throw InsufficientStorageException("نفدت مساحة التخزين أثناء حفظ المرفق.")
                    }
                    digest.update(buffer, 0, read)
                    out.write(buffer, 0, read)
                    read = inputStream.read(buffer)
                }
                out.flush()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
        } catch (e: Exception) {
            tempFile.delete()
            targetFile.delete()
            throw e
        }

        val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
        val finalDisplayName = if (originalFileName.contains('.')) originalFileName else "$safeBase.$ext"

        return AttachmentEntity(
            id = id,
            transactionId = transactionId,
            personId = personId,
            fileName = finalDisplayName,
            mimeType = mimeType,
            fileSizeBytes = totalBytes,
            localRelativePath = localFileName,
            sha256 = sha256,
            createdAt = System.currentTimeMillis()
        )
    }

    fun deleteFile(attachment: AttachmentEntity) {
        val file = resolveFile(attachment.localRelativePath)
        if (file.exists()) {
            file.delete()
        }
    }

    fun exportToUri(attachment: AttachmentEntity, targetUri: Uri): Boolean {
        val source = resolveFile(attachment.localRelativePath)
        if (!source.exists()) return false
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            copyFileToStream(source, out)
            return true
        }
        return false
    }

    fun copyFileToStream(source: File, out: OutputStream) {
        source.inputStream().use { input ->
            input.copyTo(out)
            out.flush()
        }
    }

    fun totalAttachmentsSizeBytes(): Long {
        return attachmentsDir().listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun guessExtension(fileName: String, mimeType: String): String {
        val fromName = fileName.substringAfterLast('.', "").lowercase()
        if (fromName in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "pdf")) {
            return fromName
        }
        return when (mimeType.lowercase()) {
            "application/pdf" -> "pdf"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/heic", "image/heif" -> "heic"
            else -> "jpg"
        }
    }
}
