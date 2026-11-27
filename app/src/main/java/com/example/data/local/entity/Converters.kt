package com.example.data.local.entity

import androidx.room.TypeConverter
import com.example.domain.model.AuditActionType
import com.example.domain.model.BackupType
import com.example.domain.model.BackupVerificationStatus
import com.example.domain.model.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromAuditActionType(value: AuditActionType): String = value.name

    @TypeConverter
    fun toAuditActionType(value: String): AuditActionType = AuditActionType.valueOf(value)

    @TypeConverter
    fun fromBackupType(value: BackupType): String = value.name

    @TypeConverter
    fun toBackupType(value: String): BackupType = BackupType.valueOf(value)

    @TypeConverter
    fun fromBackupVerificationStatus(value: BackupVerificationStatus): String = value.name

    @TypeConverter
    fun toBackupVerificationStatus(value: String): BackupVerificationStatus =
        BackupVerificationStatus.valueOf(value)
}
