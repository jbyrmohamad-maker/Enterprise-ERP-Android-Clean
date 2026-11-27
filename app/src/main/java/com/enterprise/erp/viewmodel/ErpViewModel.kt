package com.enterprise.erp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.enterprise.erp.data.local.AppDatabase
import com.enterprise.erp.data.local.entity.*
import com.enterprise.erp.domain.engine.AccountingValidationEngine
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SessionState(
    val isLoggedIn: Boolean = false,
    val companyId: Long = 1L,
    val companyName: String = "الشركة الرئيسية للتجارة والاستيراد",
    val branchId: Long = 1L,
    val branchName: String = "المركز الرئيسي",
    val yearNumber: Int = 2026,
    val userFullName: String = ""
)

class ErpViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val setupDao = db.setupDao()
    private val accountingDao = db.accountingDao()

    private val _session = MutableStateFlow(SessionState())
    val session: StateFlow<SessionState> = _session.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val companies: StateFlow<List<CompanyEntity>> = setupDao.getAllCompanies()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val branches: StateFlow<List<BranchEntity>> = setupDao.getBranchesByCompany(1L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currencies: StateFlow<List<CurrencyEntity>> = setupDao.getCurrencies(1L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fiscalPeriods: StateFlow<List<FiscalPeriodEntity>> = setupDao.getFiscalPeriods(1L, 2026)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chartOfAccounts: StateFlow<List<ChartOfAccountEntity>> = accountingDao.getChartOfAccounts(1L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subAccounts: StateFlow<List<ChartOfAccountEntity>> = accountingDao.getSubAccounts(1L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journalEntries: StateFlow<List<JournalEntryEntity>> = accountingDao.getJournalEntries(1L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun login(userId: Int, password: String, branch: BranchEntity?, year: Int) {
        viewModelScope.launch {
            val user = setupDao.authenticate(userId, password)
            if (user != null) {
                _session.value = SessionState(
                    isLoggedIn = true,
                    branchId = branch?.id ?: 1L,
                    branchName = branch?.nameAr ?: "المركز الرئيسي",
                    yearNumber = year,
                    userFullName = user.fullNameAr
                )
            } else {
                _statusMessage.value = "بيانات الدخول غير صحيحة. (جرب المستخدم 1 وكلمة المرور 123)"
            }
        }
    }

    fun logout() {
        _session.value = SessionState(isLoggedIn = false)
    }

    fun togglePeriodLock(period: FiscalPeriodEntity) {
        viewModelScope.launch {
            setupDao.updatePeriodStatus(period.id, !period.isClosed)
            _statusMessage.value = if (!period.isClosed) "تم إقفال فترة ${period.nameAr}" else "تم فتح فترة ${period.nameAr}"
        }
    }

    fun addSubAccount(parentCode: String, newCode: String, nameAr: String, normalBalance: String, reportType: String) {
        viewModelScope.launch {
            try {
                accountingDao.insertAccount(
                    ChartOfAccountEntity(
                        companyId = _session.value.companyId,
                        accountCode = newCode,
                        parentAccountCode = parentCode,
                        nameAr = nameAr,
                        levelNumber = 5,
                        accountType = "SUB",
                        normalBalance = normalBalance,
                        reportType = reportType
                    )
                )
                _statusMessage.value = "تم إضافة الحساب الفرعي ($nameAr) بنجاح."
            } catch (e: Exception) {
                _statusMessage.value = "خطأ: رقم الحساب مكرر أو غير صالح."
            }
        }
    }

    fun saveJournalEntry(docNumber: String, date: String, description: String, lines: List<JournalEntryLineEntity>) {
        viewModelScope.launch {
            val currencyMap = currencies.value.associateBy { it.code }
            val header = JournalEntryEntity(
                branchId = _session.value.branchId,
                yearNumber = _session.value.yearNumber,
                voucherType = "JOURNAL",
                documentNumber = docNumber,
                entryDate = date,
                description = description
            )
            val outcome = AccountingValidationEngine.validateJournal(header, lines, currencyMap)
            if (!outcome.isValid) {
                _statusMessage.value = outcome.errors.first()
                return@launch
            }
            val finalHeader = header.copy(
                totalLocalDebit = outcome.totalLocalDebit,
                totalLocalCredit = outcome.totalLocalCredit
            )
            accountingDao.saveCompleteJournal(finalHeader, lines)
            _statusMessage.value = "تم حفظ القيد اليومي رقم ($docNumber) بنجاح."
        }
    }

    fun postJournalEntry(entry: JournalEntryEntity) {
        viewModelScope.launch {
            if (entry.status == "POSTED") {
                _statusMessage.value = "الوثيقة مرحّلة مسبقاً."
                return@launch
            }
            accountingDao.updateEntryStatus(entry.id, "POSTED")
            _statusMessage.value = "تم ترحيل الوثيقة رقم (${entry.documentNumber}) إلى الأستاذ العام."
        }
    }
}
