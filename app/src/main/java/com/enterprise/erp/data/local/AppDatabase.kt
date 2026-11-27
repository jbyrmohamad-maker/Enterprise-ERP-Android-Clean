package com.enterprise.erp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.enterprise.erp.data.local.dao.AccountingDao
import com.enterprise.erp.data.local.dao.SetupDao
import com.enterprise.erp.data.local.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CompanyEntity::class,
        BranchEntity::class,
        SystemParametersEntity::class,
        CurrencyEntity::class,
        FiscalPeriodEntity::class,
        UserEntity::class,
        ChartOfAccountEntity::class,
        JournalEntryEntity::class,
        JournalEntryLineEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun setupDao(): SetupDao
    abstract fun accountingDao(): AccountingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "enterprise_erp_db"
                )
                    .addCallback(DatabaseSeedCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseSeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    seedInitialData(database.setupDao(), database.accountingDao())
                }
            }
        }

        private suspend fun seedInitialData(setupDao: SetupDao, accountingDao: AccountingDao) {
            val companyId = setupDao.insertCompany(
                CompanyEntity(
                    id = 1,
                    code = "COMP-01",
                    nameAr = "الشركة الرئيسية للتجارة والاستيراد",
                    nameEn = "Main Trading & Import Co."
                )
            )
            val branchId = setupDao.insertBranch(
                BranchEntity(
                    id = 1,
                    companyId = companyId,
                    code = "BR-01",
                    nameAr = "المركز الرئيسي",
                    nameEn = "Headquarters",
                    isMain = true
                )
            )
            setupDao.saveParameters(SystemParametersEntity(companyId = companyId))
            setupDao.insertUser(
                UserEntity(
                    id = 1,
                    username = "admin",
                    password = "123",
                    fullNameAr = "مدير النظام العام",
                    isAdmin = true
                )
            )

            // العملات الافتراضية
            setupDao.insertCurrency(
                CurrencyEntity(companyId = companyId, code = "YER", nameAr = "ريال يمني", fractionNameAr = "فلس", isLocal = true, exchangeRate = 1.0)
            )
            setupDao.insertCurrency(
                CurrencyEntity(companyId = companyId, code = "USD", nameAr = "دولار أمريكي", fractionNameAr = "سنت", isLocal = false, isInventoryCurrency = true, exchangeRate = 535.0, minExchangeRate = 520.0, maxExchangeRate = 560.0)
            )
            setupDao.insertCurrency(
                CurrencyEntity(companyId = companyId, code = "SAR", nameAr = "ريال سعودي", fractionNameAr = "هللة", isLocal = false, exchangeRate = 142.0, minExchangeRate = 138.0, maxExchangeRate = 148.0)
            )

            // الفترات الشهرية لعام 2026
            val months = listOf(
                "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
                "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
            )
            val periods = months.mapIndexed { idx, name ->
                val m = (idx + 1).toString().padStart(2, '0')
                FiscalPeriodEntity(
                    branchId = branchId,
                    yearNumber = 2026,
                    periodNumber = idx + 1,
                    nameAr = name,
                    startDate = "2026-$m-01",
                    endDate = "2026-$m-28",
                    isClosed = false
                )
            }
            setupDao.insertPeriods(periods)

            // الدليل المحاسبي القياسي (5 رتب)
            val initialCoa = listOf(
                ChartOfAccountEntity(companyId = companyId, accountCode = "1", nameAr = "الأصول", levelNumber = 1, accountType = "MAIN", normalBalance = "DEBIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "12", parentAccountCode = "1", nameAr = "الأصول المتداولة", levelNumber = 2, accountType = "MAIN", normalBalance = "DEBIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "121", parentAccountCode = "12", nameAr = "النقدية في الصناديق", levelNumber = 3, accountType = "MAIN", normalBalance = "DEBIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "1211", parentAccountCode = "121", nameAr = "الصناديق", levelNumber = 4, accountType = "MAIN", normalBalance = "DEBIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "1211001", parentAccountCode = "1211", nameAr = "الصندوق الرئيسي", levelNumber = 5, accountType = "SUB", normalBalance = "DEBIT", reportType = "BALANCE_SHEET", analyticalType = "CASHBOX"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "122", parentAccountCode = "12", nameAr = "النقدية في البنوك", levelNumber = 3, accountType = "MAIN", normalBalance = "DEBIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "1221", parentAccountCode = "122", nameAr = "البنوك", levelNumber = 4, accountType = "MAIN", normalBalance = "DEBIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "1221001", parentAccountCode = "1221", nameAr = "حساب البنوك", levelNumber = 5, accountType = "SUB", normalBalance = "DEBIT", reportType = "BALANCE_SHEET", analyticalType = "BANK"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "125", parentAccountCode = "12", nameAr = "المدينون والعملاء", levelNumber = 3, accountType = "MAIN", normalBalance = "DEBIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "1251", parentAccountCode = "125", nameAr = "العملاء", levelNumber = 4, accountType = "MAIN", normalBalance = "DEBIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "1251001", parentAccountCode = "1251", nameAr = "حساب العملاء", levelNumber = 5, accountType = "SUB", normalBalance = "DEBIT", reportType = "BALANCE_SHEET", analyticalType = "CUSTOMER"),

                ChartOfAccountEntity(companyId = companyId, accountCode = "2", nameAr = "الخصوم وحقوق الملكية", levelNumber = 1, accountType = "MAIN", normalBalance = "CREDIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "21", parentAccountCode = "2", nameAr = "حقوق الملكية", levelNumber = 2, accountType = "MAIN", normalBalance = "CREDIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "211", parentAccountCode = "21", nameAr = "رأس المال", levelNumber = 3, accountType = "MAIN", normalBalance = "CREDIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "2111", parentAccountCode = "211", nameAr = "رأس المال المدفوع", levelNumber = 4, accountType = "MAIN", normalBalance = "CREDIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "2111001", parentAccountCode = "2111", nameAr = "رأس المال المدفوع", levelNumber = 5, accountType = "SUB", normalBalance = "CREDIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "22", parentAccountCode = "2", nameAr = "الخصوم المتداولة", levelNumber = 2, accountType = "MAIN", normalBalance = "CREDIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "221", parentAccountCode = "22", nameAr = "الموردون", levelNumber = 3, accountType = "MAIN", normalBalance = "CREDIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "2211", parentAccountCode = "221", nameAr = "الموردون", levelNumber = 4, accountType = "MAIN", normalBalance = "CREDIT", reportType = "BALANCE_SHEET"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "2211001", parentAccountCode = "2211", nameAr = "حساب الموردين", levelNumber = 5, accountType = "SUB", normalBalance = "CREDIT", reportType = "BALANCE_SHEET", analyticalType = "SUPPLIER"),

                ChartOfAccountEntity(companyId = companyId, accountCode = "3", nameAr = "المصروفات", levelNumber = 1, accountType = "MAIN", normalBalance = "DEBIT", reportType = "INCOME_STATEMENT"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "31", parentAccountCode = "3", nameAr = "تكلفة النشاط", levelNumber = 2, accountType = "MAIN", normalBalance = "DEBIT", reportType = "INCOME_STATEMENT"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "311", parentAccountCode = "31", nameAr = "تكلفة المبيعات", levelNumber = 3, accountType = "MAIN", normalBalance = "DEBIT", reportType = "INCOME_STATEMENT"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "3111", parentAccountCode = "311", nameAr = "تكلفة البضاعة المباعة", levelNumber = 4, accountType = "MAIN", normalBalance = "DEBIT", reportType = "INCOME_STATEMENT"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "3111001", parentAccountCode = "3111", nameAr = "حساب تكلفة المبيعات", levelNumber = 5, accountType = "SUB", normalBalance = "DEBIT", reportType = "INCOME_STATEMENT"),

                ChartOfAccountEntity(companyId = companyId, accountCode = "4", nameAr = "الإيرادات", levelNumber = 1, accountType = "MAIN", normalBalance = "CREDIT", reportType = "INCOME_STATEMENT"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "41", parentAccountCode = "4", nameAr = "إيرادات النشاط", levelNumber = 2, accountType = "MAIN", normalBalance = "CREDIT", reportType = "INCOME_STATEMENT"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "411", parentAccountCode = "41", nameAr = "إيرادات المبيعات", levelNumber = 3, accountType = "MAIN", normalBalance = "CREDIT", reportType = "INCOME_STATEMENT"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "4111", parentAccountCode = "411", nameAr = "المبيعات", levelNumber = 4, accountType = "MAIN", normalBalance = "CREDIT", reportType = "INCOME_STATEMENT"),
                ChartOfAccountEntity(companyId = companyId, accountCode = "4111001", parentAccountCode = "4111", nameAr = "حساب إيرادات المبيعات", levelNumber = 5, accountType = "SUB", normalBalance = "CREDIT", reportType = "INCOME_STATEMENT")
            )
            accountingDao.insertAccountsBatch(initialCoa)
        }
    }
}
