package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BackupMetadataEntity
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    // --- Currencies ---
    @Query("SELECT * FROM currencies ORDER BY sortOrder ASC, code ASC")
    fun observeAllCurrencies(): Flow<List<CurrencyEntity>>

    @Query("SELECT * FROM currencies ORDER BY sortOrder ASC, code ASC")
    suspend fun getAllCurrenciesSnapshot(): List<CurrencyEntity>

    @Query("SELECT * FROM currencies WHERE id = :currencyId LIMIT 1")
    suspend fun getCurrencyById(currencyId: String): CurrencyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCurrencies(currencies: List<CurrencyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCurrency(currency: CurrencyEntity)

    @Query("SELECT COUNT(*) FROM transactions WHERE currencyId = :currencyId")
    suspend fun countTransactionsByCurrency(currencyId: String): Int

    @Query("SELECT COUNT(*) FROM people WHERE defaultCurrencyId = :currencyId")
    suspend fun countPeopleByDefaultCurrency(currencyId: String): Int

    @Query("DELETE FROM currencies WHERE id = :currencyId")
    suspend fun deleteCurrencyById(currencyId: String)

    // --- People ---
    @Query("SELECT * FROM people ORDER BY updatedAt DESC")
    fun observeAllPeople(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people ORDER BY updatedAt DESC")
    suspend fun getAllPeopleSnapshot(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE id = :personId LIMIT 1")
    suspend fun getPersonById(personId: String): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPerson(person: PersonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeople(people: List<PersonEntity>)

    @Query("UPDATE people SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :personId")
    suspend fun setPersonArchived(personId: String, archived: Boolean, updatedAt: Long)

    @Query("UPDATE people SET updatedAt = :updatedAt WHERE id = :personId")
    suspend fun touchPersonUpdatedAt(personId: String, updatedAt: Long)

    // --- Transactions ---
    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC, createdAt DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC, createdAt DESC")
    suspend fun getAllTransactionsSnapshot(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :txId LIMIT 1")
    suspend fun getTransactionById(txId: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    // --- Attachments ---
    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    fun observeAllAttachments(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    suspend fun getAllAttachmentsSnapshot(): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE transactionId = :transactionId")
    suspend fun getAttachmentsForTransaction(transactionId: String): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE personId = :personId")
    suspend fun getAttachmentsForPerson(personId: String): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(attachments: List<AttachmentEntity>)

    @Query("DELETE FROM attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: String)

    // --- Audit Logs ---
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun observeAllAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    suspend fun getAllAuditLogsSnapshot(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    // --- Backups ---
    @Query("SELECT * FROM backup_metadata ORDER BY createdAt DESC")
    fun observeAllBackups(): Flow<List<BackupMetadataEntity>>

    @Query("SELECT * FROM backup_metadata ORDER BY createdAt DESC")
    suspend fun getAllBackupsSnapshot(): List<BackupMetadataEntity>

    @Query("SELECT * FROM backup_metadata WHERE backupType = 'AUTO' AND localDateKey = :dateKey AND verificationStatus = 'VERIFIED' LIMIT 1")
    suspend fun getVerifiedAutoBackupForDate(dateKey: String): BackupMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupMetadata(metadata: BackupMetadataEntity)

    @Query("DELETE FROM backup_metadata WHERE id = :backupId")
    suspend fun deleteBackupMetadataById(backupId: String)

    // --- Atomic Composite Operations ---
    @Transaction
    suspend fun createTransactionWithAuditAndAttachments(
        transaction: TransactionEntity,
        attachments: List<AttachmentEntity>,
        auditLog: AuditLogEntity
    ) {
        upsertTransaction(transaction)
        if (attachments.isNotEmpty()) {
            insertAttachments(attachments)
        }
        insertAuditLog(auditLog)
        touchPersonUpdatedAt(transaction.personId, transaction.updatedAt)
    }

    @Transaction
    suspend fun updateTransactionWithAudit(
        transaction: TransactionEntity,
        newAttachments: List<AttachmentEntity>,
        removedAttachmentIds: List<String>,
        auditLog: AuditLogEntity
    ) {
        upsertTransaction(transaction)
        for (attId in removedAttachmentIds) {
            deleteAttachmentById(attId)
        }
        if (newAttachments.isNotEmpty()) {
            insertAttachments(newAttachments)
        }
        insertAuditLog(auditLog)
        touchPersonUpdatedAt(transaction.personId, transaction.updatedAt)
    }

    @Transaction
    suspend fun softDeleteTransactionWithAudit(
        deletedTx: TransactionEntity,
        auditLog: AuditLogEntity
    ) {
        upsertTransaction(deletedTx)
        insertAuditLog(auditLog)
        touchPersonUpdatedAt(deletedTx.personId, deletedTx.updatedAt)
    }

    @Query("DELETE FROM audit_logs WHERE personId = :personId")
    suspend fun deleteAuditLogsByPerson(personId: String)

    @Query("DELETE FROM attachments WHERE personId = :personId")
    suspend fun deleteAttachmentsByPerson(personId: String)

    @Query("DELETE FROM transactions WHERE personId = :personId")
    suspend fun deleteTransactionsByPerson(personId: String)

    @Query("DELETE FROM people WHERE id = :personId")
    suspend fun deletePersonById(personId: String)

    @Transaction
    suspend fun permanentlyDeletePersonCascade(personId: String) {
        deleteAuditLogsByPerson(personId)
        deleteAttachmentsByPerson(personId)
        deleteTransactionsByPerson(personId)
        deletePersonById(personId)
    }

    // --- Full Restore Atomic Swap ---
    @Query("DELETE FROM audit_logs")
    suspend fun clearAllAuditLogs()

    @Query("DELETE FROM attachments")
    suspend fun clearAllAttachments()

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM people")
    suspend fun clearAllPeople()

    @Query("DELETE FROM currencies")
    suspend fun clearAllCurrencies()

    @Transaction
    suspend fun replaceAllLedgerData(
        currencies: List<CurrencyEntity>,
        people: List<PersonEntity>,
        transactions: List<TransactionEntity>,
        attachments: List<AttachmentEntity>,
        auditLogs: List<AuditLogEntity>
    ) {
        clearAllAuditLogs()
        clearAllAttachments()
        clearAllTransactions()
        clearAllPeople()
        clearAllCurrencies()

        if (currencies.isNotEmpty()) insertCurrencies(currencies)
        if (people.isNotEmpty()) insertPeople(people)
        if (transactions.isNotEmpty()) insertTransactions(transactions)
        if (attachments.isNotEmpty()) insertAttachments(attachments)
        if (auditLogs.isNotEmpty()) insertAuditLogs(auditLogs)
    }
}
