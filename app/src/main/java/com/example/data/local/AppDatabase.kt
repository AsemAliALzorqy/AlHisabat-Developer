package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.LedgerDao
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BackupMetadataEntity
import com.example.data.local.entity.Converters
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        PersonEntity::class,
        CurrencyEntity::class,
        TransactionEntity::class,
        AttachmentEntity::class,
        AuditLogEntity::class,
        BackupMetadataEntity::class
    ],
    version = AppDatabase.SCHEMA_VERSION,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao

    companion object {
        const val SCHEMA_VERSION = 1
        const val DATABASE_NAME = "al_hisabat_ledger.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            lateinit var db: AppDatabase
            db = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(sqlDb: SupportSQLiteDatabase) {
                        super.onCreate(sqlDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaultCurrenciesIfEmpty(db.ledgerDao())
                        }
                    }
                })
                .build()
            return db
        }

        suspend fun seedDefaultCurrenciesIfEmpty(dao: LedgerDao) {
            if (dao.getAllCurrenciesSnapshot().isEmpty()) {
                dao.insertCurrencies(defaultCurrencies())
            }
        }

        fun defaultCurrencies(): List<CurrencyEntity> = listOf(
            CurrencyEntity(
                id = "SAR",
                code = "SAR",
                name = "ريال سعودي",
                symbol = "ر.س",
                decimalPlaces = 2,
                isActive = true,
                isDefaultSeed = true,
                sortOrder = 1
            ),
            CurrencyEntity(
                id = "YER",
                code = "YER",
                name = "ريال يمني",
                symbol = "ر.ي",
                decimalPlaces = 0,
                isActive = true,
                isDefaultSeed = true,
                sortOrder = 2
            ),
            CurrencyEntity(
                id = "JOD",
                code = "JOD",
                name = "دينار أردني",
                symbol = "د.أ",
                decimalPlaces = 3,
                isActive = true,
                isDefaultSeed = true,
                sortOrder = 3
            ),
            CurrencyEntity(
                id = "USD",
                code = "USD",
                name = "دولار أمريكي",
                symbol = "$",
                decimalPlaces = 2,
                isActive = true,
                isDefaultSeed = true,
                sortOrder = 4
            ),
            CurrencyEntity(
                id = "AED",
                code = "AED",
                name = "درهم إماراتي",
                symbol = "د.إ",
                decimalPlaces = 2,
                isActive = true,
                isDefaultSeed = true,
                sortOrder = 5
            ),
            CurrencyEntity(
                id = "EGP",
                code = "EGP",
                name = "جنيه مصري",
                symbol = "ج.م",
                decimalPlaces = 2,
                isActive = true,
                isDefaultSeed = true,
                sortOrder = 6
            ),
            CurrencyEntity(
                id = "KWD",
                code = "KWD",
                name = "دينار كويتي",
                symbol = "د.ك",
                decimalPlaces = 3,
                isActive = true,
                isDefaultSeed = true,
                sortOrder = 7
            )
        )
    }
}
