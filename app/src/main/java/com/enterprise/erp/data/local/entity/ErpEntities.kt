package com.enterprise.erp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "companies")
data class CompanyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val nameAr: String,
    val nameEn: String = "",
    val logoUri: String? = null,
    val taxNumber: String = "",
    val isActive: Boolean = true
)

@Entity(
    tableName = "branches",
    foreignKeys = [ForeignKey(
        entity = CompanyEntity::class,
        parentColumns = ["id"],
        childColumns = ["companyId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("companyId")]
)
data class BranchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val code: String,
    val nameAr: String,
    val nameEn: String = "",
    val headerLine1: String = "",
    val headerLine2: String = "",
    val address: String = "",
    val phone: String = "",
    val isMain: Boolean = false
)

@Entity(tableName = "system_parameters")
data class SystemParametersEntity(
    @PrimaryKey val companyId: Long,
    val accountCodeType: String = "NUMERIC", // NUMERIC | ALPHANUMERIC
    val accountCodeLength: Int = 15,
    val subAccountLevel: Int = 5,
    val useForeignCurrencies: Boolean = true,
    val useDocumentAuditWorkflow: Boolean = true,
    val allowMultipleCashboxesPerAccount: Boolean = true,
    val allowMultipleBanksPerAccount: Boolean = true,
    val inventorySystem: String = "PERPETUAL", // PERPETUAL | PERIODIC
    val costingMethod: String = "WEIGHTED_AVG" // FIFO | WEIGHTED_AVG
)

@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val code: String,
    val nameAr: String,
    val fractionNameAr: String = "",
    val isLocal: Boolean = false,
    val isInventoryCurrency: Boolean = false,
    val exchangeRate: Double = 1.0,
    val minExchangeRate: Double? = null,
    val maxExchangeRate: Double? = null
)

@Entity(tableName = "fiscal_periods")
data class FiscalPeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val branchId: Long,
    val yearNumber: Int,
    val periodNumber: Int,
    val nameAr: String,
    val startDate: String,
    val endDate: String,
    val isClosed: Boolean = false
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Int,
    val username: String,
    val password: String,
    val fullNameAr: String,
    val isAdmin: Boolean = false
)

@Entity(
    tableName = "chart_of_accounts",
    indices = [Index(value = ["companyId", "accountCode"], unique = true)]
)
data class ChartOfAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val accountCode: String,
    val parentAccountCode: String? = null,
    val nameAr: String,
    val nameEn: String = "",
    val levelNumber: Int,
    val accountType: String, // MAIN | SUB
    val normalBalance: String, // DEBIT | CREDIT
    val reportType: String, // BALANCE_SHEET | INCOME_STATEMENT
    val analyticalType: String = "NONE", // NONE | CASHBOX | BANK | CUSTOMER | SUPPLIER | EMPLOYEE
    val isSuspended: Boolean = false
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val branchId: Long,
    val yearNumber: Int,
    val voucherType: String, // JOURNAL | PAYMENT_CASH | PAYMENT_CHECK | RECEIPT_CASH | RECEIPT_CHECK
    val documentNumber: String,
    val referenceNumber: String = "",
    val entryDate: String,
    val description: String,
    val totalLocalDebit: Double = 0.0,
    val totalLocalCredit: Double = 0.0,
    val status: String = "DRAFT" // DRAFT | ON_HOLD | AUDITED | POSTED
)

@Entity(
    tableName = "journal_entry_lines",
    foreignKeys = [ForeignKey(
        entity = JournalEntryEntity::class,
        parentColumns = ["id"],
        childColumns = ["journalEntryId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("journalEntryId")]
)
data class JournalEntryLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journalEntryId: Long,
    val lineNumber: Int,
    val accountCode: String,
    val accountName: String,
    val currencyCode: String,
    val exchangeRate: Double = 1.0,
    val foreignDebit: Double = 0.0,
    val foreignCredit: Double = 0.0,
    val localDebit: Double = 0.0,
    val localCredit: Double = 0.0,
    val lineDescription: String = ""
)
