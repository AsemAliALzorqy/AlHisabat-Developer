package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserSettings
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BackupMetadataEntity
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.repository.LedgerRepository
import com.example.domain.model.BackupPreview
import com.example.domain.model.GlobalCurrencySummary
import com.example.domain.model.LedgerCalculator
import com.example.domain.model.PersonAccountSummary
import com.example.domain.model.TransactionType
import com.example.domain.model.TransactionWithDetails
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal

data class UiFeedback(
    val message: String,
    val isError: Boolean = false
)

data class RestoreSessionState(
    val isInspecting: Boolean = false,
    val isRestoring: Boolean = false,
    val stagedFile: File? = null,
    val isTempFile: Boolean = false,
    val preview: BackupPreview? = null,
    val errorMessage: String? = null
)

data class LedgerUiState(
    val isLoading: Boolean = true,
    val people: List<PersonEntity> = emptyList(),
    val currencies: List<CurrencyEntity> = emptyList(),
    val currenciesById: Map<String, CurrencyEntity> = emptyMap(),
    val activeCurrencies: List<CurrencyEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val backups: List<BackupMetadataEntity> = emptyList(),
    val userSettings: UserSettings = UserSettings(),
    val activePersonAccounts: List<PersonAccountSummary> = emptyList(),
    val archivedPersonAccounts: List<PersonAccountSummary> = emptyList(),
    val globalSummary: List<GlobalCurrencySummary> = emptyList(),
    val recentTransactions: List<TransactionWithDetails> = emptyList(),
    val attachmentsTotalBytes: Long = 0L,
    val isBackupBusy: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val repository = LedgerRepository(application)

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<UiFeedback> = _feedback.asSharedFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    private val _restoreState = MutableStateFlow(RestoreSessionState())
    val restoreState: StateFlow<RestoreSessionState> = _restoreState.asStateFlow()

    private val baseDataFlow = combine(
        repository.peopleFlow,
        repository.currenciesFlow,
        repository.transactionsFlow,
        repository.attachmentsFlow,
        repository.auditLogsFlow
    ) { people, currencies, transactions, attachments, auditLogs ->
        BaseDataBundle(people, currencies, transactions, attachments, auditLogs)
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        baseDataFlow,
        repository.backupsFlow,
        repository.userSettingsFlow,
        _isBackupBusy
    ) { base, backups, settings, backupBusy ->
        val currenciesById = base.currencies.associateBy { it.id }
        val activeCurrencies = base.currencies.filter { it.isActive }
        val txsByPerson = base.transactions.groupBy { it.personId }
        val peopleById = base.people.associateBy { it.id }
        val attachmentsByTx = base.attachments.groupBy { it.transactionId }

        val allPersonAccounts = base.people.map { person ->
            val personTxs = txsByPerson[person.id].orEmpty()
            val activeTxs = personTxs.filter { !it.isDeleted }
            val balances = LedgerCalculator.calculateCurrencyBalances(activeTxs, currenciesById)
            val lastActivity = activeTxs.maxOfOrNull { maxOf(it.transactionDate, it.updatedAt) }
                ?: person.updatedAt
            PersonAccountSummary(
                person = person,
                defaultCurrency = currenciesById[person.defaultCurrencyId],
                balances = balances,
                totalTransactionsCount = activeTxs.size,
                lastActivityAt = lastActivity
            )
        }

        val activeAccounts = allPersonAccounts.filter { !it.person.isArchived }
        val archivedAccounts = allPersonAccounts.filter { it.person.isArchived }

        val globalSummary = LedgerCalculator.calculateGlobalSummary(
            people = base.people,
            transactions = base.transactions,
            currenciesById = currenciesById,
            includeArchived = settings.includeArchivedInGlobalSummary
        )

        val recentTxs = base.transactions
            .filter { !it.isDeleted }
            .sortedWith(compareByDescending<TransactionEntity> { it.transactionDate }.thenByDescending { it.createdAt })
            .take(12)
            .map { tx ->
                TransactionWithDetails(
                    transaction = tx,
                    personName = peopleById[tx.personId]?.name ?: "حساب غير معروف",
                    attachments = attachmentsByTx[tx.id].orEmpty()
                )
            }

        LedgerUiState(
            isLoading = false,
            people = base.people,
            currencies = base.currencies,
            currenciesById = currenciesById,
            activeCurrencies = activeCurrencies,
            transactions = base.transactions,
            attachments = base.attachments,
            auditLogs = base.auditLogs,
            backups = backups,
            userSettings = settings,
            activePersonAccounts = activeAccounts,
            archivedPersonAccounts = archivedAccounts,
            globalSummary = globalSummary,
            recentTransactions = recentTxs,
            attachmentsTotalBytes = base.attachments.sumOf { it.fileSizeBytes },
            isBackupBusy = backupBusy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LedgerUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun checkDailyAutoBackup() {
        viewModelScope.launch {
            try {
                repository.runDailyAutoBackupIfNeeded()
            } catch (_: Exception) {
                // Silent failure for background auto-backup; never report false success
            }
        }
    }

    // --- Person Actions ---
    fun savePerson(
        existingPersonId: String?,
        name: String,
        defaultCurrencyId: String,
        notes: String,
        onSaved: (PersonEntity) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val saved = if (existingPersonId == null) {
                    repository.addPerson(name, defaultCurrencyId, notes)
                } else {
                    repository.updatePerson(existingPersonId, name, defaultCurrencyId, notes)
                }
                _feedback.emit(
                    UiFeedback(
                        if (existingPersonId == null) "تمت إضافة الحساب بنجاح" else "تم تحديث بيانات الحساب"
                    )
                )
                onSaved(saved)
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر حفظ بيانات الشخص", isError = true))
            }
        }
    }

    fun setPersonArchived(personId: String, archived: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.setPersonArchived(personId, archived)
                _feedback.emit(
                    UiFeedback(
                        if (archived) "تم نقل الحساب إلى الأرشيف مع بقاء رصيده في الملخص" else "تمت استعادة الحساب من الأرشيف"
                    )
                )
                onDone()
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر تحديث حالة الأرشفة", isError = true))
            }
        }
    }

    fun permanentlyDeletePerson(personId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.permanentlyDeletePerson(personId)
                _feedback.emit(UiFeedback("تم حذف الحساب وجميع عملياته ومرفقاته نهائياً"))
                onDone()
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر الحذف النهائي", isError = true))
            }
        }
    }

    // --- Transaction Actions ---
    fun saveTransaction(
        existingTransactionId: String?,
        personId: String,
        type: TransactionType,
        amount: BigDecimal,
        currencyId: String,
        transactionDate: Long,
        note: String,
        newAttachmentUris: List<Uri>,
        removedAttachmentIds: List<String>,
        onSaved: (TransactionEntity) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val saved = if (existingTransactionId == null) {
                    repository.addTransaction(
                        personId = personId,
                        type = type,
                        amount = amount,
                        currencyId = currencyId,
                        transactionDate = transactionDate,
                        note = note,
                        pendingAttachmentUris = newAttachmentUris
                    )
                } else {
                    repository.updateTransaction(
                        transactionId = existingTransactionId,
                        type = type,
                        amount = amount,
                        currencyId = currencyId,
                        transactionDate = transactionDate,
                        note = note,
                        newAttachmentUris = newAttachmentUris,
                        attachmentIdsToRemove = removedAttachmentIds
                    )
                }
                _feedback.emit(
                    UiFeedback(
                        if (existingTransactionId == null) "تم حفظ العملية وتحديث الرصيد" else "تم تعديل العملية وتحديث السجل"
                    )
                )
                onSaved(saved)
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "فشل حفظ العملية", isError = true))
            }
        }
    }

    fun deleteTransaction(transactionId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteTransaction(transactionId)
                _feedback.emit(UiFeedback("تم حذف العملية واستبعادها من الرصيد مع توثيق الحذف"))
                onDeleted()
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر حذف العملية", isError = true))
            }
        }
    }

    fun addAttachmentToTransaction(transactionId: String, personId: String, uri: Uri) {
        viewModelScope.launch {
            try {
                repository.addAttachmentToExistingTransaction(transactionId, personId, uri)
                _feedback.emit(UiFeedback("تم إرفاق الملف وحفظه محلياً"))
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر حفظ المرفق", isError = true))
            }
        }
    }

    fun removeAttachment(attachment: AttachmentEntity) {
        viewModelScope.launch {
            try {
                repository.removeAttachmentFromTransaction(attachment)
                _feedback.emit(UiFeedback("تم حذف المرفق"))
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر حذف المرفق", isError = true))
            }
        }
    }

    fun exportAttachmentToUri(attachment: AttachmentEntity, targetUri: Uri) {
        viewModelScope.launch {
            try {
                val ok = repository.attachmentStorage.exportToUri(attachment, targetUri)
                if (ok) {
                    _feedback.emit(UiFeedback("تم حفظ المرفق في الجهاز"))
                } else {
                    _feedback.emit(UiFeedback("فشل فتح ملف المرفق للحفظ", isError = true))
                }
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر حفظ المرفق", isError = true))
            }
        }
    }

    // --- Currencies ---
    fun addCustomCurrency(code: String, name: String, symbol: String, decimalPlaces: Int) {
        viewModelScope.launch {
            try {
                repository.addCustomCurrency(code, name, symbol, decimalPlaces)
                _feedback.emit(UiFeedback("تمت إضافة العملة بنجاح"))
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر إضافة العملة", isError = true))
            }
        }
    }

    fun updateCurrency(
        currencyId: String,
        name: String,
        symbol: String,
        decimalPlaces: Int,
        isActive: Boolean
    ) {
        viewModelScope.launch {
            try {
                repository.updateCurrency(currencyId, name, symbol, decimalPlaces, isActive)
                _feedback.emit(UiFeedback("تم تحديث بيانات العملة"))
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر تحديث العملة", isError = true))
            }
        }
    }

    fun toggleCurrencyActive(currencyId: String, active: Boolean) {
        viewModelScope.launch {
            try {
                repository.setCurrencyActive(currencyId, active)
                _feedback.emit(UiFeedback(if (active) "تم تفعيل العملة" else "تم تعطيل العملة للعمليات الجديدة"))
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر تغيير حالة العملة", isError = true))
            }
        }
    }

    // --- Backups & Settings ---
    fun createManualBackup(onCreated: (BackupMetadataEntity) -> Unit = {}) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val meta = repository.createManualBackup()
                _feedback.emit(UiFeedback("تم إنشاء النسخة الاحتياطية والتحقق من سلامتها"))
                onCreated(meta)
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "فشل إنشاء النسخة الاحتياطية", isError = true))
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun exportBackupToUri(backup: BackupMetadataEntity, targetUri: Uri) {
        viewModelScope.launch {
            try {
                val ok = repository.backupManager.exportBackupToUri(backup, targetUri)
                if (ok) {
                    _feedback.emit(UiFeedback("تم تنزيل ملف النسخة الاحتياطية بنجاح"))
                } else {
                    _feedback.emit(UiFeedback("تعذّر العثور على ملف النسخة الاحتياطية", isError = true))
                }
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر تنزيل النسخة", isError = true))
            }
        }
    }

    fun deleteBackup(backup: BackupMetadataEntity) {
        viewModelScope.launch {
            try {
                repository.deleteBackup(backup)
                _feedback.emit(UiFeedback("تم حذف النسخة الاحتياطية"))
            } catch (e: Exception) {
                _feedback.emit(UiFeedback(e.message ?: "تعذّر حذف النسخة", isError = true))
            }
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateAutoBackupEnabled(enabled) }
    }

    fun setRetentionCount(count: Int) {
        viewModelScope.launch { repository.updateRetentionCount(count) }
    }

    fun setIncludeArchivedInGlobalSummary(include: Boolean) {
        viewModelScope.launch { repository.updateIncludeArchivedInGlobalSummary(include) }
    }

    // --- Restore Flow ---
    fun clearRestoreSession() {
        val current = _restoreState.value
        if (current.isTempFile) {
            current.stagedFile?.delete()
        }
        _restoreState.value = RestoreSessionState()
    }

    fun inspectBackupFromUri(uri: Uri) {
        clearRestoreSession()
        viewModelScope.launch {
            _restoreState.value = RestoreSessionState(isInspecting = true)
            try {
                val (tempFile, preview) = repository.inspectBackupUri(uri)
                _restoreState.value = RestoreSessionState(
                    isInspecting = false,
                    stagedFile = tempFile,
                    isTempFile = true,
                    preview = preview
                )
            } catch (e: Exception) {
                _restoreState.value = RestoreSessionState(
                    isInspecting = false,
                    errorMessage = e.message ?: "نسخة احتياطية غير صالحة"
                )
            }
        }
    }

    fun inspectLocalBackupById(backupId: String) {
        val backup = uiState.value.backups.find { it.id == backupId } ?: return
        clearRestoreSession()
        viewModelScope.launch {
            _restoreState.value = RestoreSessionState(isInspecting = true)
            try {
                val (file, preview) = repository.inspectLocalBackup(backup)
                _restoreState.value = RestoreSessionState(
                    isInspecting = false,
                    stagedFile = file,
                    isTempFile = false,
                    preview = preview
                )
            } catch (e: Exception) {
                _restoreState.value = RestoreSessionState(
                    isInspecting = false,
                    errorMessage = e.message ?: "نسخة احتياطية غير صالحة"
                )
            }
        }
    }

    fun confirmAndExecuteRestore(onRestored: () -> Unit) {
        val current = _restoreState.value
        val file = current.stagedFile ?: return
        viewModelScope.launch {
            _restoreState.value = current.copy(isRestoring = true, errorMessage = null)
            try {
                repository.restoreFromBackupFile(file)
                if (current.isTempFile) file.delete()
                _restoreState.value = RestoreSessionState()
                _feedback.emit(UiFeedback("تمت استعادة البيانات والمرفقات بنجاح بعد إنشاء نسخة أمان"))
                onRestored()
            } catch (e: Exception) {
                _restoreState.value = current.copy(
                    isRestoring = false,
                    errorMessage = e.message ?: "فشلت عملية الاستعادة"
                )
                _feedback.emit(UiFeedback(e.message ?: "فشلت عملية الاستعادة", isError = true))
            }
        }
    }

    fun emitFeedback(message: String, isError: Boolean = false) {
        viewModelScope.launch {
            _feedback.emit(UiFeedback(message, isError))
        }
    }

    private data class BaseDataBundle(
        val people: List<PersonEntity>,
        val currencies: List<CurrencyEntity>,
        val transactions: List<TransactionEntity>,
        val attachments: List<AttachmentEntity>,
        val auditLogs: List<AuditLogEntity>
    )
}
