package com.enterprise.erp.data.local.dao

import androidx.room.*
import com.enterprise.erp.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SetupDao {
    @Query("SELECT * FROM companies WHERE isActive = 1")
    fun getAllCompanies(): Flow<List<CompanyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompany(company: CompanyEntity): Long

    @Query("SELECT * FROM branches WHERE companyId = :companyId")
    fun getBranchesByCompany(companyId: Long): Flow<List<BranchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranch(branch: BranchEntity): Long

    @Query("SELECT * FROM system_parameters WHERE companyId = :companyId LIMIT 1")
    fun getParameters(companyId: Long): Flow<SystemParametersEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveParameters(params: SystemParametersEntity)

    @Query("SELECT * FROM currencies WHERE companyId = :companyId")
    fun getCurrencies(companyId: Long): Flow<List<CurrencyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCurrency(currency: CurrencyEntity): Long

    @Query("SELECT * FROM fiscal_periods WHERE branchId = :branchId AND yearNumber = :year ORDER BY periodNumber ASC")
    fun getFiscalPeriods(branchId: Long, year: Int): Flow<List<FiscalPeriodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriods(periods: List<FiscalPeriodEntity>)

    @Query("UPDATE fiscal_periods SET isClosed = :isClosed WHERE id = :periodId")
    suspend fun updatePeriodStatus(periodId: Long, isClosed: Boolean)

    @Query("SELECT * FROM users WHERE id = :userId AND password = :password LIMIT 1")
    suspend fun authenticate(userId: Int, password: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)
}

@Dao
interface AccountingDao {
    @Query("SELECT * FROM chart_of_accounts WHERE companyId = :companyId ORDER BY accountCode ASC")
    fun getChartOfAccounts(companyId: Long): Flow<List<ChartOfAccountEntity>>

    @Query("SELECT * FROM chart_of_accounts WHERE companyId = :companyId AND accountType = 'SUB' AND isSuspended = 0 ORDER BY accountCode ASC")
    fun getSubAccounts(companyId: Long): Flow<List<ChartOfAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: ChartOfAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccountsBatch(accounts: List<ChartOfAccountEntity>)

    @Query("SELECT * FROM journal_entries WHERE branchId = :branchId ORDER BY id DESC")
    fun getJournalEntries(branchId: Long): Flow<List<JournalEntryEntity>>

    @Insert
    suspend fun insertJournalHeader(header: JournalEntryEntity): Long

    @Insert
    suspend fun insertJournalLines(lines: List<JournalEntryLineEntity>)

    @Transaction
    suspend fun saveCompleteJournal(header: JournalEntryEntity, lines: List<JournalEntryLineEntity>): Long {
        val entryId = insertJournalHeader(header)
        val mappedLines = lines.mapIndexed { idx, line ->
            line.copy(journalEntryId = entryId, lineNumber = idx + 1)
        }
        insertJournalLines(mappedLines)
        return entryId
    }

    @Query("UPDATE journal_entries SET status = :newStatus WHERE id = :entryId")
    suspend fun updateEntryStatus(entryId: Long, newStatus: String)
}
