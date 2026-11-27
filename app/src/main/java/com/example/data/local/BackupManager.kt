package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.local.dao.LedgerDao
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BackupMetadataEntity
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.BackupPreview
import com.example.domain.model.BackupType
import com.example.domain.model.BackupVerificationStatus
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@JsonClass(generateAdapter = true)
data class BackupManifest(
    val backupFormatVersion: Int = 1,
    val schemaVersion: Int,
    val createdAt: Long,
    val backupType: String,
    val peopleCount: Int,
    val currenciesCount: Int,
    val transactionsCount: Int,
    val attachmentsCount: Int,
    val auditLogsCount: Int,
    val dataSha256: String,
    val attachmentHashes: Map<String, String>
)

@JsonClass(generateAdapter = true)
data class BackupDataPayload(
    val currencies: List<CurrencyEntity>,
    val people: List<PersonEntity>,
    val transactions: List<TransactionEntity>,
    val attachments: List<AttachmentEntity>,
    val auditLogs: List<AuditLogEntity>
)

class InvalidBackupException(message: String) : Exception(message)

class BackupManager(
    private val context: Context,
    private val dao: LedgerDao,
    private val attachmentStorage: AttachmentStorageManager
) {
    companion object {
        const val BACKUP_FORMAT_VERSION = 1
        private const val SAFETY_FREE_SPACE_BYTES = 8L * 1024L * 1024L
    }

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val manifestAdapter = moshi.adapter(BackupManifest::class.java)
    private val payloadAdapter = moshi.adapter(BackupDataPayload::class.java)

    fun backupsDir(): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
    }

    suspend fun createAndVerifyBackup(
        backupType: BackupType,
        nowMillis: Long = System.currentTimeMillis()
    ): BackupMetadataEntity {
        val dir = backupsDir()
        if (dir.usableSpace < SAFETY_FREE_SPACE_BYTES) {
            throw InsufficientStorageException("لا توجد مساحة تخزين كافية على الجهاز لإنشاء النسخة الاحتياطية.")
        }

        val currencies = dao.getAllCurrenciesSnapshot()
        val people = dao.getAllPeopleSnapshot()
        val transactions = dao.getAllTransactionsSnapshot()
        val attachments = dao.getAllAttachmentsSnapshot()
        val auditLogs = dao.getAllAuditLogsSnapshot()

        val payload = BackupDataPayload(
            currencies = currencies,
            people = people,
            transactions = transactions,
            attachments = attachments,
            auditLogs = auditLogs
        )
        val dataJsonBytes = payloadAdapter.toJson(payload).toByteArray(Charsets.UTF_8)
        val dataSha256 = sha256Bytes(dataJsonBytes)

        val attachmentHashes = mutableMapOf<String, String>()
        val existingAttachmentFiles = mutableListOf<Pair<AttachmentEntity, File>>()
        for (att in attachments) {
            val file = attachmentStorage.resolveFile(att.localRelativePath)
            if (file.exists()) {
                val hash = sha256File(file)
                attachmentHashes[att.id] = hash
                existingAttachmentFiles.add(att to file)
            }
        }

        val manifest = BackupManifest(
            backupFormatVersion = BACKUP_FORMAT_VERSION,
            schemaVersion = AppDatabase.SCHEMA_VERSION,
            createdAt = nowMillis,
            backupType = backupType.name,
            peopleCount = people.size,
            currenciesCount = currencies.size,
            transactionsCount = transactions.size,
            attachmentsCount = existingAttachmentFiles.size,
            auditLogsCount = auditLogs.size,
            dataSha256 = dataSha256,
            attachmentHashes = attachmentHashes
        )
        val manifestBytes = manifestAdapter.toJson(manifest).toByteArray(Charsets.UTF_8)

        val timestampTag = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(nowMillis))
        val prefix = when (backupType) {
            BackupType.MANUAL -> "alhisabat_manual"
            BackupType.AUTO -> "alhisabat_auto"
            BackupType.SAFETY_PRE_RESTORE -> "alhisabat_safety"
        }
        val finalFileName = "${prefix}_${timestampTag}.zip"
        val tempFile = File(dir, "$finalFileName.tmp")
        val finalFile = File(dir, finalFileName)

        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(tempFile))).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(manifestBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("data.json"))
                zos.write(dataJsonBytes)
                zos.closeEntry()

                for ((att, file) in existingAttachmentFiles) {
                    zos.putNextEntry(ZipEntry("attachments/${att.localRelativePath}"))
                    file.inputStream().use { input -> input.copyTo(zos) }
                    zos.closeEntry()
                }
                zos.flush()
            }

            // Verify integrity by re-reading the generated ZIP before marking success
            val verifiedPreview = inspectAndVerifyBackupFile(tempFile, finalFileName)
            if (!verifiedPreview.isSchemaCompatible) {
                throw InvalidBackupException("فشل التحقق من توافق إصدار النسخة.")
            }

            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            val zipSha256 = sha256File(finalFile)
            val metadata = BackupMetadataEntity(
                id = UUID.randomUUID().toString(),
                fileName = finalFileName,
                localFilePath = finalFile.absolutePath,
                backupType = backupType,
                createdAt = nowMillis,
                localDateKey = todayDateKey(nowMillis),
                sizeBytes = finalFile.length(),
                schemaVersion = AppDatabase.SCHEMA_VERSION,
                peopleCount = people.size,
                transactionsCount = transactions.size,
                attachmentsCount = existingAttachmentFiles.size,
                sha256 = zipSha256,
                verificationStatus = BackupVerificationStatus.VERIFIED
            )
            dao.insertBackupMetadata(metadata)
            return metadata
        } catch (e: Exception) {
            tempFile.delete()
            finalFile.delete()
            throw e
        }
    }

    suspend fun enforceAutoBackupRetention(maxAutoBackupsToKeep: Int) {
        if (maxAutoBackupsToKeep <= 0) return
        val autoBackups = dao.getAllBackupsSnapshot()
            .filter { it.backupType == BackupType.AUTO }
            .sortedByDescending { it.createdAt }
        if (autoBackups.size <= maxAutoBackupsToKeep) return

        val toDelete = autoBackups.drop(maxAutoBackupsToKeep)
        for (old in toDelete) {
            old.localFilePath?.let { path ->
                val f = File(path)
                if (f.exists()) f.delete()
            }
            dao.deleteBackupMetadataById(old.id)
        }
    }

    fun exportBackupToUri(backup: BackupMetadataEntity, targetUri: Uri): Boolean {
        val path = backup.localFilePath ?: return false
        val file = File(path)
        if (!file.exists()) return false
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            file.inputStream().use { input -> input.copyTo(out) }
            out.flush()
            return true
        }
        return false
    }

    fun copyUriToTempBackupFile(uri: Uri): File {
        val tempDir = File(context.cacheDir, "restore_staging")
        if (!tempDir.exists()) tempDir.mkdirs()
        val tempZip = File(tempDir, "import_${System.currentTimeMillis()}.zip")
        val input = context.contentResolver.openInputStream(uri)
            ?: throw InvalidBackupException("تعذّر فتح ملف النسخة الاحتياطية المحدد.")
        input.use { stream ->
            FileOutputStream(tempZip).use { out ->
                stream.copyTo(out)
                out.flush()
            }
        }
        return tempZip
    }

    fun inspectAndVerifyBackupFile(zipFile: File, sourceLabel: String = zipFile.name): BackupPreview {
        if (!zipFile.exists() || zipFile.length() == 0L) {
            throw InvalidBackupException("ملف النسخة الاحتياطية غير موجود أو فارغ.")
        }

        val stagingDir = File(context.cacheDir, "verify_${UUID.randomUUID()}")
        stagingDir.mkdirs()
        try {
            val extracted = extractAndValidateZip(zipFile, stagingDir)
            val manifest = extracted.manifest
            val compatible = manifest.backupFormatVersion <= BACKUP_FORMAT_VERSION &&
                manifest.schemaVersion <= AppDatabase.SCHEMA_VERSION

            val backupType = try {
                BackupType.valueOf(manifest.backupType)
            } catch (_: Exception) {
                BackupType.MANUAL
            }

            return BackupPreview(
                sourceLabel = sourceLabel,
                backupFormatVersion = manifest.backupFormatVersion,
                schemaVersion = manifest.schemaVersion,
                createdAt = manifest.createdAt,
                backupType = backupType,
                peopleCount = manifest.peopleCount,
                currenciesCount = manifest.currenciesCount,
                transactionsCount = manifest.transactionsCount,
                attachmentsCount = manifest.attachmentsCount,
                auditLogsCount = manifest.auditLogsCount,
                sizeBytes = zipFile.length(),
                sha256 = sha256File(zipFile),
                isSchemaCompatible = compatible
            )
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    /**
     * Full 10-step verified atomic restore:
     * validates archive & SHA-256 hashes, creates pre-restore safety backup,
     * replaces DB and attachment files atomically, and verifies restored state.
     */
    suspend fun restoreFromBackupFile(zipFile: File): BackupMetadataEntity {
        val stagingDir = File(context.cacheDir, "restore_${UUID.randomUUID()}")
        stagingDir.mkdirs()
        try {
            val extracted = extractAndValidateZip(zipFile, stagingDir)
            val manifest = extracted.manifest
            if (manifest.backupFormatVersion > BACKUP_FORMAT_VERSION ||
                manifest.schemaVersion > AppDatabase.SCHEMA_VERSION
            ) {
                throw InvalidBackupException("إصدار النسخة الاحتياطية أحدث من إصدار التطبيق الحالي.")
            }

            val payload = extracted.payload

            // Step 6: Create safety backup of current state before overwriting
            val safetyBackup = createAndVerifyBackup(BackupType.SAFETY_PRE_RESTORE)

            // Prepare new attachments in staging before replacing live folder
            val liveAttachmentsDir = attachmentStorage.attachmentsDir()
            val backupOldAttachmentsDir = File(context.filesDir, "attachments_prev_${System.currentTimeMillis()}")
            if (liveAttachmentsDir.exists()) {
                liveAttachmentsDir.renameTo(backupOldAttachmentsDir)
            }
            liveAttachmentsDir.mkdirs()

            try {
                for (att in payload.attachments) {
                    val stagedFile = File(stagingDir, "attachments/${att.localRelativePath}")
                    if (stagedFile.exists()) {
                        val destFile = attachmentStorage.resolveFile(att.localRelativePath)
                        stagedFile.copyTo(destFile, overwrite = true)
                    }
                }

                // Atomic Room replace
                val restoredCurrencies = payload.currencies.ifEmpty { AppDatabase.defaultCurrencies() }
                dao.replaceAllLedgerData(
                    currencies = restoredCurrencies,
                    people = payload.people,
                    transactions = payload.transactions,
                    attachments = payload.attachments,
                    auditLogs = payload.auditLogs
                )

                // Step 9: Post-restore verification
                val actualPeople = dao.getAllPeopleSnapshot().size
                val actualTxs = dao.getAllTransactionsSnapshot().size
                if (actualPeople != payload.people.size || actualTxs != payload.transactions.size) {
                    throw InvalidBackupException("فشل التحقق من سلامة البيانات بعد الاستعادة.")
                }
                for (att in payload.attachments) {
                    val expectedHash = manifest.attachmentHashes[att.id]
                    val restoredFile = attachmentStorage.resolveFile(att.localRelativePath)
                    if (expectedHash != null && (!restoredFile.exists() || sha256File(restoredFile) != expectedHash)) {
                        throw InvalidBackupException("فشل التحقق من سلامة المرفق: ${att.fileName}")
                    }
                }

                backupOldAttachmentsDir.deleteRecursively()
                return safetyBackup
            } catch (e: Exception) {
                // Rollback attachments folder if DB/verification failed
                liveAttachmentsDir.deleteRecursively()
                if (backupOldAttachmentsDir.exists()) {
                    backupOldAttachmentsDir.renameTo(liveAttachmentsDir)
                }
                throw e
            }
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    suspend fun deleteBackup(backup: BackupMetadataEntity) {
        backup.localFilePath?.let { path ->
            val file = File(path)
            if (file.exists()) file.delete()
        }
        dao.deleteBackupMetadataById(backup.id)
    }

    private data class ExtractedBackup(
        val manifest: BackupManifest,
        val payload: BackupDataPayload
    )

    private fun extractAndValidateZip(zipFile: File, targetDir: File): ExtractedBackup {
        val canonicalTarget = targetDir.canonicalPath
        var manifestBytes: ByteArray? = null
        var dataBytes: ByteArray? = null

        try {
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        when (name) {
                            "manifest.json" -> manifestBytes = zis.readBytes()
                            "data.json" -> dataBytes = zis.readBytes()
                            else -> {
                                if (name.startsWith("attachments/")) {
                                    val outFile = File(targetDir, name)
                                    val canonicalOut = outFile.canonicalPath
                                    if (!canonicalOut.startsWith(canonicalTarget + File.separator)) {
                                        throw InvalidBackupException("مسار غير آمن داخل النسخة الاحتياطية.")
                                    }
                                    outFile.parentFile?.mkdirs()
                                    FileOutputStream(outFile).use { out ->
                                        zis.copyTo(out)
                                        out.flush()
                                    }
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: InvalidBackupException) {
            throw e
        } catch (_: Exception) {
            throw InvalidBackupException("الملف المختار ليس ملف نسخة احتياطية صالحاً.")
        }

        val mBytes = manifestBytes ?: throw InvalidBackupException("النسخة تفتقد ملف التعريف (manifest.json).")
        val dBytes = dataBytes ?: throw InvalidBackupException("النسخة تفتقد ملف البيانات (data.json).")

        val manifest = try {
            manifestAdapter.fromJson(String(mBytes, Charsets.UTF_8))
                ?: throw InvalidBackupException("تعذّر قراءة بيانات التعريف.")
        } catch (_: Exception) {
            throw InvalidBackupException("صيغة ملف التعريف غير صالحة.")
        }

        val actualDataSha = sha256Bytes(dBytes)
        if (!actualDataSha.equals(manifest.dataSha256, ignoreCase = true)) {
            throw InvalidBackupException("فشل التحقق من سلامة البيانات (SHA-256 غير مطابق).")
        }

        val payload = try {
            payloadAdapter.fromJson(String(dBytes, Charsets.UTF_8))
                ?: throw InvalidBackupException("تعذّر قراءة بيانات الحسابات.")
        } catch (_: Exception) {
            throw InvalidBackupException("صيغة بيانات الحسابات غير صالحة.")
        }

        // Verify every attachment hash listed in manifest
        for (att in payload.attachments) {
            val expectedHash = manifest.attachmentHashes[att.id]
            if (expectedHash != null) {
                val stagedFile = File(targetDir, "attachments/${att.localRelativePath}")
                if (!stagedFile.exists()) {
                    throw InvalidBackupException("مرفق مفقود داخل النسخة: ${att.fileName}")
                }
                val actualHash = sha256File(stagedFile)
                if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                    throw InvalidBackupException("ملف مرفق تالف داخل النسخة: ${att.fileName}")
                }
            }
        }

        return ExtractedBackup(manifest = manifest, payload = payload)
    }

    private fun sha256Bytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun sha256File(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            var read = input.read(buf)
            while (read != -1) {
                digest.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
