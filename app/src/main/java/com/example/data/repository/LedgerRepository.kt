package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.AttachmentStorageManager
import com.example.data.local.BackupManager
import com.example.data.local.UserSettings
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BackupMetadataEntity
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.AuditActionType
import com.example.domain.model.BackupPreview
import com.example.domain.model.BackupType
import com.example.domain.model.MoneyFormatter
import com.example.domain.model.TransactionType
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.util.UUID

@JsonClass(generateAdapter = true)
data class TransactionAuditSnapshot(
    val type: String,
    val amount: String,
    val currencyCode: String,
    val date: Long,
    val note: String
)

class LedgerRepository(
    context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context),
    val attachmentStorage: AttachmentStorageManager = AttachmentStorageManager(context),
    val preferences: AppPreferences = AppPreferences(context)
) {
    private val dao = db.ledgerDao()
    val backupManager = BackupManager(context, dao, attachmentStorage)

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val snapshotAdapter = moshi.adapter(TransactionAuditSnapshot::class.java)

    val peopleFlow: Flow<List<PersonEntity>> = dao.observeAllPeople()
    val currenciesFlow: Flow<List<CurrencyEntity>> = dao.observeAllCurrencies()
    val transactionsFlow: Flow<List<TransactionEntity>> = dao.observeAllTransactions()
    val attachmentsFlow: Flow<List<AttachmentEntity>> = dao.observeAllAttachments()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = dao.observeAllAuditLogs()
    val backupsFlow: Flow<List<BackupMetadataEntity>> = dao.observeAllBackups()
    val userSettingsFlow: Flow<UserSettings> = preferences.settingsFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        AppDatabase.seedDefaultCurrenciesIfEmpty(dao)
    }

    // --- People ---
    suspend fun addPerson(
        name: String,
        defaultCurrencyId: String,
        notes: String = ""
    ): PersonEntity = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "يرجى إدخال اسم الشخص" }
        val now = System.currentTimeMillis()
        val person = PersonEntity(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            defaultCurrencyId = defaultCurrencyId,
            notes = notes.trim(),
            isArchived = false,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertPerson(person)
        person
    }

    suspend fun updatePerson(
        personId: String,
        name: String,
        defaultCurrencyId: String,
        notes: String = ""
    ): PersonEntity = withContext(Dispatchers.IO) {
        val existing = dao.getPersonById(personId)
            ?: throw IllegalStateException("الشخص غير موجود")
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "يرجى إدخال اسم الشخص" }
        val updated = existing.copy(
            name = cleanName,
            defaultCurrencyId = defaultCurrencyId,
            notes = notes.trim(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertPerson(updated)
        updated
    }

    suspend fun setPersonArchived(personId: String, archived: Boolean) = withContext(Dispatchers.IO) {
        dao.setPersonArchived(personId, archived, System.currentTimeMillis())
    }

    suspend fun permanentlyDeletePerson(personId: String) = withContext(Dispatchers.IO) {
        val attachments = dao.getAttachmentsForPerson(personId)
        dao.permanentlyDeletePersonCascade(personId)
        for (att in attachments) {
            attachmentStorage.deleteFile(att)
        }
    }

    // --- Currencies ---
    suspend fun addCustomCurrency(
        code: String,
        name: String,
        symbol: String,
        decimalPlaces: Int
    ): CurrencyEntity = withContext(Dispatchers.IO) {
        val cleanCode = code.trim().uppercase()
        val cleanName = name.trim()
        val cleanSymbol = symbol.trim().ifEmpty { cleanCode }
        require(cleanCode.isNotEmpty()) { "يرجى إدخال رمز العملة" }
        require(cleanName.isNotEmpty()) { "يرجى إدخال اسم العملة" }
        val existing = dao.getAllCurrenciesSnapshot()
        if (existing.any { it.code.equals(cleanCode, ignoreCase = true) }) {
            throw IllegalArgumentException("توجد عملة مسجلة بهذا الرمز بالفعل")
        }
        val currency = CurrencyEntity(
            id = cleanCode,
            code = cleanCode,
            name = cleanName,
            symbol = cleanSymbol,
            decimalPlaces = decimalPlaces.coerceIn(0, 4),
            isActive = true,
            isDefaultSeed = false,
            sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
        )
        dao.upsertCurrency(currency)
        currency
    }

    suspend fun updateCurrency(
        currencyId: String,
        name: String,
        symbol: String,
        decimalPlaces: Int,
        isActive: Boolean
    ): CurrencyEntity = withContext(Dispatchers.IO) {
        val existing = dao.getCurrencyById(currencyId)
            ?: throw IllegalStateException("العملة غير موجودة")
        val updated = existing.copy(
            name = name.trim().ifEmpty { existing.name },
            symbol = symbol.trim().ifEmpty { existing.symbol },
            decimalPlaces = decimalPlaces.coerceIn(0, 4),
            isActive = isActive
        )
        dao.upsertCurrency(updated)
        updated
    }

    suspend fun setCurrencyActive(currencyId: String, active: Boolean) = withContext(Dispatchers.IO) {
        val existing = dao.getCurrencyById(currencyId)
            ?: throw IllegalStateException("العملة غير موجودة")
        dao.upsertCurrency(existing.copy(isActive = active))
    }

    suspend fun isCurrencyUsed(currencyId: String): Boolean = withContext(Dispatchers.IO) {
        dao.countTransactionsByCurrency(currencyId) > 0 ||
            dao.countPeopleByDefaultCurrency(currencyId) > 0
    }

    // --- Transactions & Attachments ---
    suspend fun addTransaction(
        personId: String,
        type: TransactionType,
        amount: BigDecimal,
        currencyId: String,
        transactionDate: Long,
        note: String,
        pendingAttachmentUris: List<Uri>
    ): TransactionEntity = withContext(Dispatchers.IO) {
        require(amount.compareTo(BigDecimal.ZERO) > 0) { "المبلغ يجب أن يكون أكبر من صفر" }
        val currency = dao.getCurrencyById(currencyId)
            ?: throw IllegalStateException("العملة المختارة غير متوفرة")
        val person = dao.getPersonById(personId)
            ?: throw IllegalStateException("الشخص المختار غير موجود")

        val now = System.currentTimeMillis()
        val txId = UUID.randomUUID().toString()
        val normalizedAmount = amount.toPlainString()

        val savedAttachments = mutableListOf<AttachmentEntity>()
        try {
            for (uri in pendingAttachmentUris) {
                savedAttachments.add(attachmentStorage.saveFromUri(uri, txId, person.id))
            }

            val tx = TransactionEntity(
                id = txId,
                personId = person.id,
                type = type,
                amountExact = normalizedAmount,
                currencyId = currency.id,
                currencyCodeSnapshot = currency.code,
                currencyNameSnapshot = currency.name,
                currencySymbolSnapshot = currency.symbol,
                currencyDecimalPlacesSnapshot = currency.decimalPlaces,
                transactionDate = transactionDate,
                note = note.trim(),
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                deletedAt = null
            )

            val formattedAmt = MoneyFormatter.formatIsolatedAmountWithCode(
                amount,
                currency.decimalPlaces,
                currency.code
            )
            val newSnapshot = TransactionAuditSnapshot(
                type = type.labelAr,
                amount = normalizedAmount,
                currencyCode = currency.code,
                date = transactionDate,
                note = tx.note
            )
            val auditLog = AuditLogEntity(
                id = UUID.randomUUID().toString(),
                transactionId = tx.id,
                personId = tx.personId,
                actionType = AuditActionType.CREATE,
                changeSummary = "إضافة عملية ${type.labelAr} بمبلغ $formattedAmt" +
                    if (savedAttachments.isNotEmpty()) " (${savedAttachments.size} مرفق)" else "",
                previousValueJson = null,
                newValueJson = snapshotAdapter.toJson(newSnapshot),
                timestamp = now
            )

            dao.createTransactionWithAuditAndAttachments(tx, savedAttachments, auditLog)
            tx
        } catch (e: Exception) {
            for (att in savedAttachments) {
                attachmentStorage.deleteFile(att)
            }
            throw e
        }
    }

    suspend fun updateTransaction(
        transactionId: String,
        type: TransactionType,
        amount: BigDecimal,
        currencyId: String,
        transactionDate: Long,
        note: String,
        newAttachmentUris: List<Uri>,
        attachmentIdsToRemove: List<String>
    ): TransactionEntity = withContext(Dispatchers.IO) {
        require(amount.compareTo(BigDecimal.ZERO) > 0) { "المبلغ يجب أن يكون أكبر من صفر" }
        val existing = dao.getTransactionById(transactionId)
            ?: throw IllegalStateException("العملية غير موجودة")
        if (existing.isDeleted) {
            throw IllegalStateException("لا يمكن تعديل عملية محذوفة")
        }
        val currency = dao.getCurrencyById(currencyId)
            ?: throw IllegalStateException("العملة المختارة غير متوفرة")

        val now = System.currentTimeMillis()
        val normalizedAmount = amount.toPlainString()
        val cleanNote = note.trim()

        val existingAttachments = dao.getAttachmentsForTransaction(transactionId)
        val removedEntities = existingAttachments.filter { it.id in attachmentIdsToRemove }
        val addedAttachments = mutableListOf<AttachmentEntity>()

        try {
            for (uri in newAttachmentUris) {
                addedAttachments.add(attachmentStorage.saveFromUri(uri, existing.id, existing.personId))
            }

            val updated = existing.copy(
                type = type,
                amountExact = normalizedAmount,
                currencyId = currency.id,
                currencyCodeSnapshot = currency.code,
                currencyNameSnapshot = currency.name,
                currencySymbolSnapshot = currency.symbol,
                currencyDecimalPlacesSnapshot = currency.decimalPlaces,
                transactionDate = transactionDate,
                note = cleanNote,
                updatedAt = now
            )

            val prevSnap = TransactionAuditSnapshot(
                type = existing.type.labelAr,
                amount = existing.amountExact,
                currencyCode = existing.currencyCodeSnapshot,
                date = existing.transactionDate,
                note = existing.note
            )
            val newSnap = TransactionAuditSnapshot(
                type = type.labelAr,
                amount = normalizedAmount,
                currencyCode = currency.code,
                date = transactionDate,
                note = cleanNote
            )

            val changes = buildList {
                if (existing.type != type) {
                    add("النوع من «${existing.type.labelAr}» إلى «${type.labelAr}»")
                }
                val oldBd = existing.amountExact.toBigDecimalOrNull() ?: BigDecimal.ZERO
                if (oldBd.compareTo(amount) != 0) {
                    val oldFmt = MoneyFormatter.formatAmount(oldBd, existing.currencyDecimalPlacesSnapshot)
                    val newFmt = MoneyFormatter.formatAmount(amount, currency.decimalPlaces)
                    add("المبلغ من $oldFmt إلى $newFmt")
                }
                if (existing.currencyId != currency.id) {
                    add("العملة من ${existing.currencyCodeSnapshot} إلى ${currency.code}")
                }
                if (existing.transactionDate != transactionDate) {
                    add("التاريخ من ${MoneyFormatter.formatDate(existing.transactionDate)} إلى ${MoneyFormatter.formatDate(transactionDate)}")
                }
                if (existing.note != cleanNote) {
                    add("البيان")
                }
                if (addedAttachments.isNotEmpty()) {
                    add("إضافة ${addedAttachments.size} مرفق")
                }
                if (removedEntities.isNotEmpty()) {
                    add("حذف ${removedEntities.size} مرفق")
                }
            }

            val summary = if (changes.isEmpty()) {
                "تحديث بيانات العملية"
            } else {
                "تم تعديل " + changes.joinToString("، ")
            }

            val auditLog = AuditLogEntity(
                id = UUID.randomUUID().toString(),
                transactionId = existing.id,
                personId = existing.personId,
                actionType = AuditActionType.UPDATE,
                changeSummary = summary,
                previousValueJson = snapshotAdapter.toJson(prevSnap),
                newValueJson = snapshotAdapter.toJson(newSnap),
                timestamp = now
            )

            dao.updateTransactionWithAudit(
                transaction = updated,
                newAttachments = addedAttachments,
                removedAttachmentIds = attachmentIdsToRemove,
                auditLog = auditLog
            )

            // Delete removed files from disk only after DB commit succeeded
            for (rem in removedEntities) {
                attachmentStorage.deleteFile(rem)
            }
            updated
        } catch (e: Exception) {
            for (att in addedAttachments) {
                attachmentStorage.deleteFile(att)
            }
            throw e
        }
    }

    suspend fun deleteTransaction(transactionId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getTransactionById(transactionId)
            ?: throw IllegalStateException("العملية غير موجودة")
        if (existing.isDeleted) return@withContext

        val now = System.currentTimeMillis()
        val deletedTx = existing.copy(
            isDeleted = true,
            deletedAt = now,
            updatedAt = now
        )
        val prevSnap = TransactionAuditSnapshot(
            type = existing.type.labelAr,
            amount = existing.amountExact,
            currencyCode = existing.currencyCodeSnapshot,
            date = existing.transactionDate,
            note = existing.note
        )
        val formattedAmt = MoneyFormatter.formatIsolatedAmountWithCode(
            existing.amountExact,
            existing.currencyDecimalPlacesSnapshot,
            existing.currencyCodeSnapshot
        )
        val auditLog = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            transactionId = existing.id,
            personId = existing.personId,
            actionType = AuditActionType.DELETE,
            changeSummary = "تم حذف عملية ${existing.type.labelAr} بمبلغ $formattedAmt",
            previousValueJson = snapshotAdapter.toJson(prevSnap),
            newValueJson = null,
            timestamp = now
        )
        dao.softDeleteTransactionWithAudit(deletedTx, auditLog)
    }

    suspend fun removeAttachmentFromTransaction(attachment: AttachmentEntity) = withContext(Dispatchers.IO) {
        dao.deleteAttachmentById(attachment.id)
        attachmentStorage.deleteFile(attachment)
        val auditLog = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            transactionId = attachment.transactionId,
            personId = attachment.personId,
            actionType = AuditActionType.UPDATE,
            changeSummary = "تم حذف المرفق: ${attachment.fileName}",
            previousValueJson = null,
            newValueJson = null,
            timestamp = System.currentTimeMillis()
        )
        dao.insertAuditLog(auditLog)
    }

    suspend fun addAttachmentToExistingTransaction(
        transactionId: String,
        personId: String,
        uri: Uri
    ): AttachmentEntity = withContext(Dispatchers.IO) {
        val saved = attachmentStorage.saveFromUri(uri, transactionId, personId)
        try {
            dao.insertAttachment(saved)
            dao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    transactionId = transactionId,
                    personId = personId,
                    actionType = AuditActionType.UPDATE,
                    changeSummary = "تم إرفاق ملف: ${saved.fileName}",
                    timestamp = System.currentTimeMillis()
                )
            )
            saved
        } catch (e: Exception) {
            attachmentStorage.deleteFile(saved)
            throw e
        }
    }

    // --- Backups & Restore ---
    suspend fun createManualBackup(): BackupMetadataEntity = withContext(Dispatchers.IO) {
        backupManager.createAndVerifyBackup(BackupType.MANUAL)
    }

    suspend fun runDailyAutoBackupIfNeeded(): BackupMetadataEntity? = withContext(Dispatchers.IO) {
        val settings = preferences.settingsFlow.first()
        if (!settings.autoBackupEnabled) return@withContext null

        val todayKey = backupManager.todayDateKey()
        val existingToday = dao.getVerifiedAutoBackupForDate(todayKey)
        if (existingToday != null && existingToday.localFilePath?.let { File(it).exists() } == true) {
            if (settings.lastAutoBackupDateKey != todayKey) {
                preferences.setLastAutoBackupDateKey(todayKey)
            }
            return@withContext null
        }

        // Only auto-backup if user has at least 1 person or 1 transaction, or create clean snapshot
        val peopleCount = dao.getAllPeopleSnapshot().size
        val txCount = dao.getAllTransactionsSnapshot().size
        if (peopleCount == 0 && txCount == 0) {
            return@withContext null
        }

        val created = backupManager.createAndVerifyBackup(BackupType.AUTO)
        preferences.setLastAutoBackupDateKey(todayKey)
        backupManager.enforceAutoBackupRetention(settings.autoBackupRetentionCount)
        created
    }

    suspend fun inspectBackupUri(uri: Uri): Pair<File, BackupPreview> = withContext(Dispatchers.IO) {
        val tempFile = backupManager.copyUriToTempBackupFile(uri)
        try {
            val preview = backupManager.inspectAndVerifyBackupFile(tempFile, "ملف خارجي محدد")
            tempFile to preview
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
    }

    suspend fun inspectLocalBackup(backup: BackupMetadataEntity): Pair<File, BackupPreview> =
        withContext(Dispatchers.IO) {
            val path = backup.localFilePath
                ?: throw IllegalStateException("مسار النسخة المحلية غير متاح")
            val file = File(path)
            val preview = backupManager.inspectAndVerifyBackupFile(file, backup.fileName)
            file to preview
        }

    suspend fun restoreFromBackupFile(zipFile: File): BackupMetadataEntity =
        withContext(Dispatchers.IO) {
            backupManager.restoreFromBackupFile(zipFile)
        }

    suspend fun deleteBackup(backup: BackupMetadataEntity) = withContext(Dispatchers.IO) {
        backupManager.deleteBackup(backup)
    }

    suspend fun updateAutoBackupEnabled(enabled: Boolean) {
        preferences.setAutoBackupEnabled(enabled)
    }

    suspend fun updateRetentionCount(count: Int) {
        preferences.setAutoBackupRetentionCount(count)
    }

    suspend fun updateIncludeArchivedInGlobalSummary(include: Boolean) {
        preferences.setIncludeArchivedInGlobalSummary(include)
    }
}
