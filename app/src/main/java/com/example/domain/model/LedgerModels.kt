package com.example.domain.model

import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.TransactionEntity
import java.math.BigDecimal

enum class TransactionType(val labelAr: String) {
    LAHU("له"),
    ALAYH("عليه")
}

enum class BalanceDirection(val labelAr: String) {
    LAHU("له"),
    ALAYH("عليه"),
    BALANCED("متوازن")
}

enum class AuditActionType(val labelAr: String) {
    CREATE("إنشاء"),
    UPDATE("تعديل"),
    DELETE("حذف")
}

enum class BackupType(val labelAr: String) {
    MANUAL("يدوية"),
    AUTO("تلقائية"),
    SAFETY_PRE_RESTORE("نسخة أمان قبل الاستعادة")
}

enum class BackupVerificationStatus(val labelAr: String) {
    VERIFIED("تم التحقق"),
    FAILED("فشل التحقق")
}

data class CurrencyBalanceSummary(
    val currencyId: String,
    val code: String,
    val name: String,
    val symbol: String,
    val decimalPlaces: Int,
    val totalLahu: BigDecimal,
    val totalAlayh: BigDecimal,
    val netAbsolute: BigDecimal,
    val direction: BalanceDirection,
    val transactionCount: Int
)

data class PersonAccountSummary(
    val person: PersonEntity,
    val defaultCurrency: CurrencyEntity?,
    val balances: List<CurrencyBalanceSummary>,
    val totalTransactionsCount: Int,
    val lastActivityAt: Long?
)

data class GlobalCurrencySummary(
    val currencyId: String,
    val code: String,
    val name: String,
    val symbol: String,
    val decimalPlaces: Int,
    val totalLahu: BigDecimal,
    val totalAlayh: BigDecimal,
    val netAbsolute: BigDecimal,
    val direction: BalanceDirection,
    val peopleCount: Int,
    val transactionsCount: Int
)

data class TransactionWithDetails(
    val transaction: TransactionEntity,
    val personName: String,
    val attachments: List<AttachmentEntity>
)

data class BackupPreview(
    val sourceLabel: String,
    val backupFormatVersion: Int,
    val schemaVersion: Int,
    val createdAt: Long,
    val backupType: BackupType,
    val peopleCount: Int,
    val currenciesCount: Int,
    val transactionsCount: Int,
    val attachmentsCount: Int,
    val auditLogsCount: Int,
    val sizeBytes: Long,
    val sha256: String,
    val isSchemaCompatible: Boolean
)

object LedgerCalculator {

    fun calculateCurrencyBalances(
        transactions: List<TransactionEntity>,
        currenciesById: Map<String, CurrencyEntity>
    ): List<CurrencyBalanceSummary> {
        val activeTxs = transactions.filter { !it.isDeleted }
        if (activeTxs.isEmpty()) return emptyList()

        return activeTxs
            .groupBy { it.currencyId }
            .map { (currencyId, txs) ->
                val liveCurrency = currenciesById[currencyId]
                val latestTx = txs.maxByOrNull { it.transactionDate } ?: txs.first()
                val code = liveCurrency?.code ?: latestTx.currencyCodeSnapshot
                val name = liveCurrency?.name ?: latestTx.currencyNameSnapshot
                val symbol = liveCurrency?.symbol ?: latestTx.currencySymbolSnapshot
                val decimalPlaces = liveCurrency?.decimalPlaces ?: latestTx.currencyDecimalPlacesSnapshot

                var totalLahu = BigDecimal.ZERO
                var totalAlayh = BigDecimal.ZERO
                for (tx in txs) {
                    val amt = tx.amountExact.toBigDecimalOrNull() ?: BigDecimal.ZERO
                    when (tx.type) {
                        TransactionType.LAHU -> totalLahu = totalLahu.add(amt)
                        TransactionType.ALAYH -> totalAlayh = totalAlayh.add(amt)
                    }
                }
                val net = totalLahu.subtract(totalAlayh)
                val cmp = net.compareTo(BigDecimal.ZERO)
                val direction = when {
                    cmp > 0 -> BalanceDirection.LAHU
                    cmp < 0 -> BalanceDirection.ALAYH
                    else -> BalanceDirection.BALANCED
                }
                CurrencyBalanceSummary(
                    currencyId = currencyId,
                    code = code,
                    name = name,
                    symbol = symbol,
                    decimalPlaces = decimalPlaces,
                    totalLahu = totalLahu,
                    totalAlayh = totalAlayh,
                    netAbsolute = net.abs(),
                    direction = direction,
                    transactionCount = txs.size
                )
            }
            .sortedWith(
                compareByDescending<CurrencyBalanceSummary> { it.direction != BalanceDirection.BALANCED }
                    .thenByDescending { it.transactionCount }
                    .thenBy { it.code }
            )
    }

    fun calculateGlobalSummary(
        people: List<PersonEntity>,
        transactions: List<TransactionEntity>,
        currenciesById: Map<String, CurrencyEntity>,
        includeArchived: Boolean = true
    ): List<GlobalCurrencySummary> {
        val includedPersonIds = if (includeArchived) {
            people.map { it.id }.toSet()
        } else {
            people.filter { !it.isArchived }.map { it.id }.toSet()
        }
        val activeTxs = transactions.filter { !it.isDeleted && it.personId in includedPersonIds }
        if (activeTxs.isEmpty()) return emptyList()

        return activeTxs
            .groupBy { it.currencyId }
            .map { (currencyId, txs) ->
                val liveCurrency = currenciesById[currencyId]
                val latestTx = txs.maxByOrNull { it.transactionDate } ?: txs.first()
                val code = liveCurrency?.code ?: latestTx.currencyCodeSnapshot
                val name = liveCurrency?.name ?: latestTx.currencyNameSnapshot
                val symbol = liveCurrency?.symbol ?: latestTx.currencySymbolSnapshot
                val decimalPlaces = liveCurrency?.decimalPlaces ?: latestTx.currencyDecimalPlacesSnapshot

                var totalLahu = BigDecimal.ZERO
                var totalAlayh = BigDecimal.ZERO
                val peopleInCurrency = HashSet<String>()
                for (tx in txs) {
                    peopleInCurrency.add(tx.personId)
                    val amt = tx.amountExact.toBigDecimalOrNull() ?: BigDecimal.ZERO
                    when (tx.type) {
                        TransactionType.LAHU -> totalLahu = totalLahu.add(amt)
                        TransactionType.ALAYH -> totalAlayh = totalAlayh.add(amt)
                    }
                }
                val net = totalLahu.subtract(totalAlayh)
                val cmp = net.compareTo(BigDecimal.ZERO)
                val direction = when {
                    cmp > 0 -> BalanceDirection.LAHU
                    cmp < 0 -> BalanceDirection.ALAYH
                    else -> BalanceDirection.BALANCED
                }
                GlobalCurrencySummary(
                    currencyId = currencyId,
                    code = code,
                    name = name,
                    symbol = symbol,
                    decimalPlaces = decimalPlaces,
                    totalLahu = totalLahu,
                    totalAlayh = totalAlayh,
                    netAbsolute = net.abs(),
                    direction = direction,
                    peopleCount = peopleInCurrency.size,
                    transactionsCount = txs.size
                )
            }
            .sortedWith(compareByDescending<GlobalCurrencySummary> { it.transactionsCount }.thenBy { it.code })
    }
}
