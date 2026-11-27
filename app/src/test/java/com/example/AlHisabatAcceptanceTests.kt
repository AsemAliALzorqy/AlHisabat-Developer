package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.AttachmentStorageManager
import com.example.data.local.entity.AttachmentEntity
import com.example.data.repository.LedgerRepository
import com.example.domain.model.AuditActionType
import com.example.domain.model.BalanceDirection
import com.example.domain.model.BackupType
import com.example.domain.model.LedgerCalculator
import com.example.domain.model.MoneyFormatter
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.math.BigDecimal
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlHisabatAcceptanceTests {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var attachmentStorage: AttachmentStorageManager
    private lateinit var repository: LedgerRepository

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        attachmentStorage = AttachmentStorageManager(context)
        attachmentStorage.attachmentsDir().deleteRecursively()
        attachmentStorage.attachmentsDir().mkdirs()

        repository = LedgerRepository(
            context = context,
            db = db,
            attachmentStorage = attachmentStorage,
            preferences = AppPreferences(context)
        )
        repository.ensureSeeded()
    }

    @After
    fun tearDown() {
        db.close()
        attachmentStorage.attachmentsDir().deleteRecursively()
        repository.backupManager.backupsDir().deleteRecursively()
    }

    @Test
    fun test1_balanceAccuracy_lahuAndAlayh() = runBlocking {
        val person = repository.addPerson("محمد", "SAR")
        repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("100.00"), "SAR", 1000L, "", emptyList())
        repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("50.00"), "SAR", 2000L, "", emptyList())
        repository.addTransaction(person.id, TransactionType.ALAYH, BigDecimal("40.00"), "SAR", 3000L, "", emptyList())

        val txs = repository.transactionsFlow.first().filter { it.personId == person.id }
        val currencies = repository.currenciesFlow.first().associateBy { it.id }
        val balances = LedgerCalculator.calculateCurrencyBalances(txs, currencies)

        assertEquals(1, balances.size)
        val sar = balances.first()
        assertEquals(0, sar.totalLahu.compareTo(BigDecimal("150")))
        assertEquals(0, sar.totalAlayh.compareTo(BigDecimal("40")))
        assertEquals(0, sar.netAbsolute.compareTo(BigDecimal("110")))
        assertEquals(BalanceDirection.LAHU, sar.direction)
    }

    @Test
    fun test2_balancedAccount_zeroNet() = runBlocking {
        val person = repository.addPerson("أحمد", "SAR")
        repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("100.00"), "SAR", 1000L, "", emptyList())
        repository.addTransaction(person.id, TransactionType.ALAYH, BigDecimal("100.00"), "SAR", 2000L, "", emptyList())

        val txs = repository.transactionsFlow.first().filter { it.personId == person.id }
        val currencies = repository.currenciesFlow.first().associateBy { it.id }
        val balances = LedgerCalculator.calculateCurrencyBalances(txs, currencies)

        assertEquals(1, balances.size)
        assertEquals(BalanceDirection.BALANCED, balances.first().direction)
        assertEquals(0, balances.first().netAbsolute.compareTo(BigDecimal.ZERO))
    }

    @Test
    fun test3_multiCurrencyIndependence_neverMixed() = runBlocking {
        val person = repository.addPerson("خالد", "SAR")
        repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("500.00"), "SAR", 1000L, "", emptyList())
        repository.addTransaction(person.id, TransactionType.ALAYH, BigDecimal("300.00"), "SAR", 2000L, "", emptyList())
        repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("100000"), "YER", 3000L, "", emptyList())

        val txs = repository.transactionsFlow.first().filter { it.personId == person.id }
        val currencies = repository.currenciesFlow.first().associateBy { it.id }
        val balances = LedgerCalculator.calculateCurrencyBalances(txs, currencies).associateBy { it.currencyId }

        assertEquals(2, balances.size)
        val sar = balances["SAR"]!!
        val yer = balances["YER"]!!

        assertEquals(0, sar.netAbsolute.compareTo(BigDecimal("200")))
        assertEquals(BalanceDirection.LAHU, sar.direction)

        assertEquals(0, yer.netAbsolute.compareTo(BigDecimal("100000")))
        assertEquals(BalanceDirection.LAHU, yer.direction)
    }

    @Test
    fun test4_changingDefaultCurrency_preservesOldTransactions() = runBlocking {
        val person = repository.addPerson("سالم", "SAR")
        val tx = repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("250.00"), "SAR", 1000L, "سلفة", emptyList())

        repository.updatePerson(person.id, "سالم", "YER", "")

        val updatedPerson = repository.peopleFlow.first().first { it.id == person.id }
        val preservedTx = repository.transactionsFlow.first().first { it.id == tx.id }

        assertEquals("YER", updatedPerson.defaultCurrencyId)
        assertEquals("SAR", preservedTx.currencyId)
        assertEquals("SAR", preservedTx.currencyCodeSnapshot)
    }

    @Test
    fun test5_editTransaction_updatesBalanceAndCreatesAuditLog() = runBlocking {
        val person = repository.addPerson("علي", "JOD")
        val tx = repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("100.000"), "JOD", 1000L, "أصل", emptyList())

        repository.updateTransaction(
            transactionId = tx.id,
            type = TransactionType.LAHU,
            amount = BigDecimal("80.000"),
            currencyId = "JOD",
            transactionDate = 1000L,
            note = "بعد التعديل",
            newAttachmentUris = emptyList(),
            attachmentIdsToRemove = emptyList()
        )

        val txs = repository.transactionsFlow.first().filter { it.personId == person.id }
        val currencies = repository.currenciesFlow.first().associateBy { it.id }
        val balances = LedgerCalculator.calculateCurrencyBalances(txs, currencies)
        assertEquals(0, balances.first().netAbsolute.compareTo(BigDecimal("80")))

        val logs = repository.auditLogsFlow.first().filter { it.transactionId == tx.id }
        val updateLog = logs.firstOrNull { it.actionType == AuditActionType.UPDATE }
        assertNotNull(updateLog)
        assertTrue(updateLog!!.previousValueJson!!.contains("100.000"))
        assertTrue(updateLog.newValueJson!!.contains("80.000"))
        assertTrue(updateLog.timestamp > 0L)
    }

    @Test
    fun test6_deleteTransaction_excludesFromBalancesAndRecordsAuditLog() = runBlocking {
        val person = repository.addPerson("عمر", "USD")
        val tx = repository.addTransaction(person.id, TransactionType.ALAYH, BigDecimal("75.00"), "USD", 1000L, "فاتورة", emptyList())

        repository.deleteTransaction(tx.id)

        val allPersonTxs = repository.transactionsFlow.first().filter { it.personId == person.id }
        assertTrue(allPersonTxs.first().isDeleted)

        val currencies = repository.currenciesFlow.first().associateBy { it.id }
        val balances = LedgerCalculator.calculateCurrencyBalances(allPersonTxs, currencies)
        assertTrue(balances.isEmpty())

        val deleteLog = repository.auditLogsFlow.first().firstOrNull {
            it.transactionId == tx.id && it.actionType == AuditActionType.DELETE
        }
        assertNotNull(deleteLog)
    }

    @Test
    fun test7_archivePerson_hidesFromActiveAndKeepsInGlobalSummary() = runBlocking {
        val person = repository.addPerson("ناصر", "SAR")
        repository.addTransaction(person.id, TransactionType.ALAYH, BigDecimal("600.00"), "SAR", 1000L, "", emptyList())

        repository.setPersonArchived(person.id, true)

        val people = repository.peopleFlow.first()
        val archivedPerson = people.first { it.id == person.id }
        assertTrue(archivedPerson.isArchived)

        val activeList = people.filter { !it.isArchived }
        assertFalse(activeList.any { it.id == person.id })

        val currencies = repository.currenciesFlow.first().associateBy { it.id }
        val globalSummary = LedgerCalculator.calculateGlobalSummary(
            people = people,
            transactions = repository.transactionsFlow.first(),
            currenciesById = currencies,
            includeArchived = true
        )
        val sarSummary = globalSummary.first { it.currencyId == "SAR" }
        assertEquals(0, sarSummary.totalAlayh.compareTo(BigDecimal("600")))
    }

    @Test
    fun test8_attachments_imageAndPdfPersistLocallyOffline() = runBlocking {
        val person = repository.addPerson("طارق", "SAR")
        val tx = repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("120.00"), "SAR", 1000L, "إيصال", emptyList())

        val fakeImageBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3)
        val fakePdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF".toByteArray()

        val imgEntity = attachmentStorage.saveFromStream(
            ByteArrayInputStream(fakeImageBytes),
            "receipt.png",
            "image/png",
            tx.id,
            person.id
        )
        val pdfEntity = attachmentStorage.saveFromStream(
            ByteArrayInputStream(fakePdfBytes),
            "contract.pdf",
            "application/pdf",
            tx.id,
            person.id
        )

        db.ledgerDao().insertAttachments(listOf(imgEntity, pdfEntity))

        val storedAttachments = db.ledgerDao().getAttachmentsForTransaction(tx.id)
        assertEquals(2, storedAttachments.size)

        for (att in storedAttachments) {
            val file = attachmentStorage.resolveFile(att.localRelativePath)
            assertTrue("Attachment file should exist locally", file.exists())
            assertTrue(file.length() > 0L)
        }
    }

    @Test
    fun test9_backupAndRestore_fullIntegrityWithAttachments() = runBlocking {
        val person = repository.addPerson("ياسر", "SAR")
        val tx = repository.addTransaction(person.id, TransactionType.LAHU, BigDecimal("450.50"), "SAR", 1000L, "مرفق مهم", emptyList())
        val pdfBytes = "%PDF-1.4\n%TestDocument\n%%EOF".toByteArray()
        val att = attachmentStorage.saveFromStream(
            ByteArrayInputStream(pdfBytes),
            "invoice.pdf",
            "application/pdf",
            tx.id,
            person.id
        )
        db.ledgerDao().insertAttachment(att)

        // Create and verify ZIP backup
        val backupMeta = repository.createManualBackup()
        val backupFile = File(backupMeta.localFilePath!!)
        assertTrue(backupFile.exists())
        assertEquals(1, backupMeta.peopleCount)
        assertEquals(1, backupMeta.transactionsCount)
        assertEquals(1, backupMeta.attachmentsCount)

        // Wipe database & attachments to simulate clean/different state
        repository.permanentlyDeletePerson(person.id)
        assertTrue(repository.peopleFlow.first().isEmpty())
        assertFalse(attachmentStorage.resolveFile(att.localRelativePath).exists())

        // Restore from backup
        val safetyBackup = repository.restoreFromBackupFile(backupFile)
        assertEquals(BackupType.SAFETY_PRE_RESTORE, safetyBackup.backupType)

        // Verify restored data, balance, and attachment file
        val restoredPeople = repository.peopleFlow.first()
        val restoredTxs = repository.transactionsFlow.first()
        val restoredAtts = repository.attachmentsFlow.first()

        assertEquals(1, restoredPeople.size)
        assertEquals("ياسر", restoredPeople.first().name)
        assertEquals(1, restoredTxs.size)
        assertEquals("450.50", restoredTxs.first().amountExact)
        assertEquals(1, restoredAtts.size)

        val restoredFile = attachmentStorage.resolveFile(restoredAtts.first().localRelativePath)
        assertTrue(restoredFile.exists())
        assertEquals(pdfBytes.size.toLong(), restoredFile.length())
    }

    @Test
    fun test10_numberParsingAndArabicDigits_validationRules() {
        // Valid Arabic-Indic digits
        val arabic = MoneyFormatter.parsePositiveAmount("١٥٠٫٢٥", 2)
        assertEquals(BigDecimal("150.25"), arabic)

        // Zero or negative rejected
        assertEquals(null, MoneyFormatter.parsePositiveAmount("0", 2))
        assertEquals(null, MoneyFormatter.parsePositiveAmount("-50", 2))
        assertEquals(null, MoneyFormatter.parsePositiveAmount("", 2))

        // Exceeding decimal precision rejected
        assertEquals(null, MoneyFormatter.parsePositiveAmount("10.5", 0))
        assertEquals(null, MoneyFormatter.parsePositiveAmount("10.123", 2))
    }
}
