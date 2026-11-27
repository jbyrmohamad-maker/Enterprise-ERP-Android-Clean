package com.enterprise.erp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.enterprise.erp.data.local.entity.*
import com.enterprise.erp.ui.components.UnifiedToolbar
import com.enterprise.erp.viewmodel.ErpViewModel
import com.enterprise.erp.viewmodel.SessionState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainErpScreen(viewModel: ErpViewModel, session: SessionState) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var selectedScreen by remember { mutableStateOf("الدليل المحاسبي") }

    val currencies by viewModel.currencies.collectAsState()
    val periods by viewModel.fiscalPeriods.collectAsState()
    val accounts by viewModel.chartOfAccounts.collectAsState()
    val subAccounts by viewModel.subAccounts.collectAsState()
    val journals by viewModel.journalEntries.collectAsState()

    val menuItems = listOf(
        "الدليل المحاسبي",
        "قيود اليومية",
        "المراجعة والترحيل",
        "تهيئة العملات",
        "الفترات المالية"
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(session.companyName, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${session.branchName} | ${session.yearNumber}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                        Text("المستخدم: ${session.userFullName}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(8.dp))
                menuItems.forEach { title ->
                    NavigationDrawerItem(
                        label = { Text(title) },
                        selected = selectedScreen == title,
                        onClick = {
                            selectedScreen = title
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
                Spacer(Modifier.weight(1f))
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                    label = { Text("تسجيل الخروج") },
                    selected = false,
                    onClick = { viewModel.logout() },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(selectedScreen) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "القائمة")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                when (selectedScreen) {
                    "الدليل المحاسبي" -> ChartOfAccountsView(
                        accounts = accounts,
                        onAddSubAccount = { parent, code, name, bal, rep ->
                            viewModel.addSubAccount(parent, code, name, bal, rep)
                        }
                    )
                    "قيود اليومية" -> JournalEntryView(
                        subAccounts = subAccounts,
                        currencies = currencies,
                        journals = journals,
                        onSaveJournal = { doc, date, desc, lines ->
                            viewModel.saveJournalEntry(doc, date, desc, lines)
                        }
                    )
                    "المراجعة والترحيل" -> PostingAuditView(
                        journals = journals,
                        onPost = { viewModel.postJournalEntry(it) }
                    )
                    "تهيئة العملات" -> CurrenciesView(currencies = currencies)
                    "الفترات المالية" -> FiscalPeriodsView(
                        periods = periods,
                        onToggleLock = { viewModel.togglePeriodLock(it) }
                    )
                }
            }
        }
    }
}

@Composable
fun ChartOfAccountsView(
    accounts: List<ChartOfAccountEntity>,
    onAddSubAccount: (String, String, String, String, String) -> Unit
) {
    var parentCode by remember { mutableStateOf("1211") }
    var newCode by remember { mutableStateOf("1211002") }
    var nameAr by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        UnifiedToolbar(
            onAdd = { nameAr = "" },
            onSave = {
                if (nameAr.isNotBlank()) {
                    onAddSubAccount(parentCode, newCode, nameAr, "DEBIT", "BALANCE_SHEET")
                    nameAr = ""
                }
            }
        )
        Card(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("إضافة حساب فرعي جديد (الرتبة 5)", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = parentCode,
                        onValueChange = { parentCode = it },
                        label = { Text("الحساب الرئيسي") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newCode,
                        onValueChange = { newCode = it },
                        label = { Text("رقم الحساب الفرعي") },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = nameAr,
                    onValueChange = { nameAr = it },
                    label = { Text("اسم الحساب بالعربية") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            items(accounts) { acc ->
                val isSub = acc.accountType == "SUB"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ((acc.levelNumber - 1) * 14).dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${acc.accountCode} - ${acc.nameAr}",
                        fontWeight = if (isSub) FontWeight.Normal else FontWeight.Bold,
                        color = if (isSub) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isSub) "فرعي" else "رئيسي",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun JournalEntryView(
    subAccounts: List<ChartOfAccountEntity>,
    currencies: List<CurrencyEntity>,
    journals: List<JournalEntryEntity>,
    onSaveJournal: (String, String, String, List<JournalEntryLineEntity>) -> Unit
) {
    var docNumber by remember { mutableStateOf("JV-${journals.size + 1}") }
    var description by remember { mutableStateOf("") }
    var debitAccCode by remember { mutableStateOf(subAccounts.firstOrNull()?.accountCode ?: "1211001") }
    var creditAccCode by remember { mutableStateOf(subAccounts.lastOrNull()?.accountCode ?: "4111001") }
    var amountText by remember { mutableStateOf("") }
    var selectedCurrencyCode by remember { mutableStateOf("YER") }

    val selectedCurrency = currencies.find { it.code == selectedCurrencyCode }
    val rate = selectedCurrency?.exchangeRate ?: 1.0

    Column(modifier = Modifier.fillMaxSize()) {
        UnifiedToolbar(
            onAdd = {
                docNumber = "JV-${journals.size + 1}"
                description = ""
                amountText = ""
            },
            onSave = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                val debitAcc = subAccounts.find { it.accountCode == debitAccCode }
                val creditAcc = subAccounts.find { it.accountCode == creditAccCode }
                val lines = listOf(
                    JournalEntryLineEntity(
                        journalEntryId = 0,
                        lineNumber = 1,
                        accountCode = debitAccCode,
                        accountName = debitAcc?.nameAr ?: "حساب مدين",
                        currencyCode = selectedCurrencyCode,
                        exchangeRate = rate,
                        foreignDebit = amt,
                        localDebit = amt * rate,
                        lineDescription = description
                    ),
                    JournalEntryLineEntity(
                        journalEntryId = 0,
                        lineNumber = 2,
                        accountCode = creditAccCode,
                        accountName = creditAcc?.nameAr ?: "حساب دائن",
                        currencyCode = selectedCurrencyCode,
                        exchangeRate = rate,
                        foreignCredit = amt,
                        localCredit = amt * rate,
                        lineDescription = description
                    )
                )
                onSaveJournal(docNumber, "2026-11-26", description, lines)
            }
        )
        LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إدخال قيد يومي مزدوج", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = docNumber, onValueChange = { docNumber = it }, label = { Text("رقم القيد") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = selectedCurrencyCode, onValueChange = { selectedCurrencyCode = it.uppercase() }, label = { Text("العملة (YER/USD/SAR)") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("البيان العام للقيد") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = debitAccCode, onValueChange = { debitAccCode = it }, label = { Text("رقم الحساب المدين (من حـ/)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = creditAccCode, onValueChange = { creditAccCode = it }, label = { Text("رقم الحساب الدائن (إلى حـ/)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("المبلغ (سعر الصرف الحالي: $rate)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            item {
                Text("القيود المسجلة (${journals.size})", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            }
            items(journals) { jv ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${jv.documentNumber}: ${jv.description}", fontWeight = FontWeight.Bold)
                            Text("المبلغ المحلي: ${"%.2f".format(jv.totalLocalDebit)} YER", style = MaterialTheme.typography.bodySmall)
                        }
                        AssistChip(onClick = {}, label = { Text(if (jv.status == "POSTED") "مرحّل" else "غير مرحّل") })
                    }
                }
            }
        }
    }
}

@Composable
fun PostingAuditView(journals: List<JournalEntryEntity>, onPost: (JournalEntryEntity) -> Unit) {
    LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(journals) { jv ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${jv.documentNumber} - ${jv.description}", fontWeight = FontWeight.Bold)
                        Text("مدين: ${jv.totalLocalDebit} | دائن: ${jv.totalLocalCredit}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (jv.status != "POSTED") {
                        Button(onClick = { onPost(jv) }) {
                            Text("ترحيل")
                        }
                    } else {
                        Text("مرحّل نهائياً", color = Color(0xFF059669), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CurrenciesView(currencies: List<CurrencyEntity>) {
    LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(currencies) { cur ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${cur.nameAr} (${cur.code})", fontWeight = FontWeight.Bold)
                        Text(if (cur.isLocal) "العملة المحلية للنظام" else "عملة أجنبية", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("سعر الصرف: ${cur.exchangeRate}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun FiscalPeriodsView(periods: List<FiscalPeriodEntity>, onToggleLock: (FiscalPeriodEntity) -> Unit) {
    LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(periods) { p ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${p.periodNumber} - ${p.nameAr} (${p.yearNumber})", fontWeight = FontWeight.Bold)
                        Text("${p.startDate} إلى ${p.endDate}", style = MaterialTheme.typography.bodySmall)
                    }
                    FilledTonalButton(onClick = { onToggleLock(p) }) {
                        Text(if (p.isClosed) "مقفلة (اضغط للفتح)" else "مفتوحة (اضغط للإقفال)")
                    }
                }
            }
        }
    }
}
