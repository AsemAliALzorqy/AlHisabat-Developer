package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AuditActionType
import com.example.domain.model.BackupType
import com.example.domain.model.BackupVerificationStatus
import com.example.domain.model.TransactionType
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey val id: String,
    val name: String,
    val defaultCurrencyId: String,
    val notes: String = "",
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val symbol: String,
    val decimalPlaces: Int,
    val isActive: Boolean = true,
    val isDefaultSeed: Boolean = false,
    val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["personId"]),
        Index(value = ["currencyId"]),
        Index(value = ["transactionDate"]),
        Index(value = ["isDeleted"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val personId: String,
    val type: TransactionType,
    val amountExact: String,
    val currencyId: String,
    val currencyCodeSnapshot: String,
    val currencyNameSnapshot: String,
    val currencySymbolSnapshot: String,
    val currencyDecimalPlacesSnapshot: Int,
    val transactionDate: Long,
    val note: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "attachments",
    indices = [
        Index(value = ["transactionId"]),
        Index(value = ["personId"])
    ]
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val personId: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val localRelativePath: String,
    val sha256: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "audit_logs",
    indices = [
        Index(value = ["transactionId"]),
        Index(value = ["personId"]),
        Index(value = ["timestamp"])
    ]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val personId: String,
    val actionType: AuditActionType,
    val changeSummary: String,
    val previousValueJson: String? = null,
    val newValueJson: String? = null,
    val timestamp: Long
)

@Entity(
    tableName = "backup_metadata",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["localDateKey"])
    ]
)
data class BackupMetadataEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val localFilePath: String?,
    val backupType: BackupType,
    val createdAt: Long,
    val localDateKey: String,
    val sizeBytes: Long,
    val schemaVersion: Int,
    val peopleCount: Int,
    val transactionsCount: Int,
    val attachmentsCount: Int,
    val sha256: String,
    val verificationStatus: BackupVerificationStatus
)
