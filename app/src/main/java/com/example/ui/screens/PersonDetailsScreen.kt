package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.BalanceDirection
import com.example.domain.model.LedgerCalculator
import com.example.domain.model.MoneyFormatter
import com.example.domain.model.TransactionType
import com.example.ui.LedgerUiState
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.CurrencyBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.TransactionCard
import com.example.ui.theme.AlayhRedBg
import com.example.ui.theme.AlayhRedText
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.LahuGreenBg
import com.example.ui.theme.LahuGreenText
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PetrolTint
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.util.Calendar

private enum class DateRangeFilter(val label: String) {
    ALL("كل الأوقات"),
    LAST_30_DAYS("آخر 30 يوماً"),
    THIS_YEAR("هذا العام")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailsScreen(
    personId: String,
    state: LedgerUiState,
    onBack: () -> Unit,
    onEditPerson: () -> Unit,
    onAddTransaction: (TransactionType?) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onOpenAuditHistory: () -> Unit,
    onArchiveOrRestore: () -> Unit,
    onPermanentDelete: () -> Unit,
    onCreateSafetyBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            val person = state.people.find { it.id == personId }
            TopAppBar(
                title = {
                    Text(
                        text = person?.name ?: "تفاصيل الحساب",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NeutralSurface,
                    titleContentColor = PrimaryText
                )
            )
        }
    ) { innerPadding ->
        PersonDetailsContent(
            personId = personId,
            state = state,
            showBackButton = false,
            onBack = onBack,
            onEditPerson = onEditPerson,
            onAddTransaction = onAddTransaction,
            onOpenTransaction = onOpenTransaction,
            onOpenAuditHistory = onOpenAuditHistory,
            onArchiveOrRestore = onArchiveOrRestore,
            onPermanentDelete = onPermanentDelete,
            onCreateSafetyBackup = onCreateSafetyBackup,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}

@Composable
fun PersonDetailsContent(
    personId: String,
    state: LedgerUiState,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditPerson: () -> Unit,
    onAddTransaction: (TransactionType?) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onOpenAuditHistory: () -> Unit,
    onArchiveOrRestore: () -> Unit,
    onPermanentDelete: () -> Unit,
    onCreateSafetyBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val person = state.people.find { it.id == personId }
    if (person == null) {
        EmptyStateCard(
            icon = Icons.Outlined.ReceiptLong,
            title = "الحساب غير موجود",
            description = "ربما تم حذف هذا الحساب.",
            actionText = "العودة",
            onAction = onBack,
            modifier = modifier.padding(16.dp)
        )
        return
    }

    val personTransactions = remember(state.transactions, personId) {
        state.transactions
            .filter { it.personId == personId && !it.isDeleted }
            .sortedWith(compareByDescending<com.example.data.local.entity.TransactionEntity> { it.transactionDate }.thenByDescending { it.createdAt })
    }
    val balances = remember(personTransactions, state.currenciesById) {
        LedgerCalculator.calculateCurrencyBalances(personTransactions, state.currenciesById)
    }
    val attachmentsByTx = remember(state.attachments) {
        state.attachments.groupBy { it.transactionId }
    }

    var selectedCurrencyFilter by rememberSaveable(personId) { mutableStateOf<String?>(null) }
    var selectedTypeFilter by rememberSaveable(personId) { mutableStateOf<TransactionType?>(null) }
    var dateFilter by rememberSaveable(personId) { mutableStateOf(DateRangeFilter.ALL) }
    var showMenu by remember { mutableStateOf(false) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirmStep1 by remember { mutableStateOf(false) }
    var showDeleteConfirmStep2 by remember { mutableStateOf(false) }

    LaunchedEffect(balances) {
        if (selectedCurrencyFilter != null && balances.none { it.currencyId == selectedCurrencyFilter }) {
            selectedCurrencyFilter = null
        }
    }

    val activeSummaryCurrency = remember(balances, selectedCurrencyFilter, person.defaultCurrencyId) {
        balances.find { it.currencyId == selectedCurrencyFilter }
            ?: balances.find { it.currencyId == person.defaultCurrencyId }
            ?: balances.firstOrNull()
    }

    val filteredTransactions = remember(personTransactions, selectedCurrencyFilter, selectedTypeFilter, dateFilter) {
        val now = System.currentTimeMillis()
        val thirtyDaysAgo = now - 30L * 24L * 60L * 60L * 1000L
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val startOfYear = cal.timeInMillis

        personTransactions.filter { tx ->
            val matchCurrency = selectedCurrencyFilter == null || tx.currencyId == selectedCurrencyFilter
            val matchType = selectedTypeFilter == null || tx.type == selectedTypeFilter
            val matchDate = when (dateFilter) {
                DateRangeFilter.ALL -> true
                DateRangeFilter.LAST_30_DAYS -> tx.transactionDate >= thirtyDaysAgo
                DateRangeFilter.THIS_YEAR -> tx.transactionDate >= startOfYear
            }
            matchCurrency && matchType && matchDate
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("person_details_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Account Header
        item {
            LedgerCard(modifier = Modifier.widthIn(max = 840.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = person.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                            if (person.isArchived) {
                                Spacer(Modifier.width(8.dp))
                                Surface(color = StatusWarningBg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "مؤرشف",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StatusWarning
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        val defCurr = state.currenciesById[person.defaultCurrencyId]
                        Text(
                            text = "العملة الافتراضية: ${defCurr?.name ?: person.defaultCurrencyId} (${defCurr?.code ?: person.defaultCurrencyId})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                        if (person.notes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = person.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEditPerson,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_person_btn")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل بيانات الشخص", tint = DeepPetrol)
                        }
                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("person_more_actions_btn")
                            ) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "إجراءات إضافية", tint = PrimaryText)
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("سجل التغييرات") },
                                    leadingIcon = { Icon(Icons.Outlined.History, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onOpenAuditHistory()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (person.isArchived) "استعادة من الأرشيف" else "أرشفة الشخص") },
                                    leadingIcon = {
                                        Icon(
                                            if (person.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showArchiveConfirm = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("حذف نهائي", color = StatusError) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = StatusError)
                                    },
                                    onClick = {
                                        showMenu = false
                                        showDeleteConfirmStep1 = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Currency Tabs / Selector
        if (balances.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCurrencyFilter == null,
                        onClick = { selectedCurrencyFilter = null },
                        label = { Text("الكل (${balances.size})") },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepPetrol,
                            selectedLabelColor = Color.White,
                            containerColor = NeutralSurface,
                            labelColor = PrimaryText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCurrencyFilter == null,
                            borderColor = BorderLight,
                            selectedBorderColor = DeepPetrol
                        )
                    )
                    balances.forEach { bal ->
                        val isSel = selectedCurrencyFilter == bal.currencyId
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedCurrencyFilter = bal.currencyId },
                            label = { Text("${bal.code} • ${bal.name}") },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepPetrol,
                                selectedLabelColor = Color.White,
                                containerColor = NeutralSurface,
                                labelColor = PrimaryText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSel,
                                borderColor = BorderLight,
                                selectedBorderColor = DeepPetrol
                            ),
                            modifier = Modifier.testTag("person_currency_tab_${bal.code}")
                        )
                    }
                }
            }
        }

        // 3. Currency Summary Card
        if (activeSummaryCurrency != null) {
            item {
                val netColor = when (activeSummaryCurrency.direction) {
                    BalanceDirection.LAHU -> LahuGreenText
                    BalanceDirection.ALAYH -> AlayhRedText
                    BalanceDirection.BALANCED -> DeepPetrol
                }
                val netBg = when (activeSummaryCurrency.direction) {
                    BalanceDirection.LAHU -> LahuGreenBg
                    BalanceDirection.ALAYH -> AlayhRedBg
                    BalanceDirection.BALANCED -> PetrolTint
                }

                LedgerCard(modifier = Modifier.widthIn(max = 840.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CurrencyBadge(code = activeSummaryCurrency.code, selected = true)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "ملخص ${activeSummaryCurrency.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText
                            )
                        }
                        StatusBadge(direction = activeSummaryCurrency.direction)
                    }

                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(netBg)
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "صافي الرصيد",
                                style = MaterialTheme.typography.bodySmall,
                                color = netColor
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (activeSummaryCurrency.direction == BalanceDirection.BALANCED) {
                                    "متوازن (0 ${activeSummaryCurrency.code})"
                                } else {
                                    "${activeSummaryCurrency.direction.labelAr}: ${
                                        MoneyFormatter.formatIsolatedAmountWithCode(
                                            activeSummaryCurrency.netAbsolute,
                                            activeSummaryCurrency.decimalPlaces,
                                            activeSummaryCurrency.code
                                        )
                                    }"
                                },
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = netColor,
                                modifier = Modifier.testTag("person_net_balance_text")
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = BorderLight)
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إجمالي له", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            Text(
                                text = MoneyFormatter.formatIsolatedAmountWithCode(
                                    activeSummaryCurrency.totalLahu,
                                    activeSummaryCurrency.decimalPlaces,
                                    activeSummaryCurrency.code
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = LahuGreenText,
                                modifier = Modifier.testTag("person_total_lahu_text")
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text("إجمالي عليه", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            Text(
                                text = MoneyFormatter.formatIsolatedAmountWithCode(
                                    activeSummaryCurrency.totalAlayh,
                                    activeSummaryCurrency.decimalPlaces,
                                    activeSummaryCurrency.code
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AlayhRedText,
                                modifier = Modifier.testTag("person_total_alayh_text")
                            )
                        }
                    }
                }
            }
        }

        // 4. Quick Actions: Green "إضافة له" and Red "إضافة عليه"
        item {
            Row(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrimaryButton(
                    text = "إضافة له",
                    onClick = { onAddTransaction(TransactionType.LAHU) },
                    icon = Icons.Outlined.Add,
                    containerColor = LahuGreenText,
                    modifier = Modifier.weight(1f),
                    testTag = "add_lahu_btn"
                )
                PrimaryButton(
                    text = "إضافة عليه",
                    onClick = { onAddTransaction(TransactionType.ALAYH) },
                    icon = Icons.Outlined.Add,
                    containerColor = AlayhRedText,
                    modifier = Modifier.weight(1f),
                    testTag = "add_alayh_btn"
                )
            }
        }

        // 5. Transaction Log Header & Filters
        item {
            Column(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سجل العمليات (${filteredTransactions.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        onClick = onOpenAuditHistory,
                        shape = RoundedCornerShape(8.dp),
                        color = PetrolTint,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.History,
                                contentDescription = null,
                                tint = DeepPetrol,
                                modifier = Modifier.height(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "سجل التغييرات",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepPetrol
                            )
                        }
                    }
                }

                // Type & Date Filters
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTypeFilter == null,
                        onClick = { selectedTypeFilter = null },
                        label = { Text("كل الأنواع") }
                    )
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.LAHU,
                        onClick = {
                            selectedTypeFilter = if (selectedTypeFilter == TransactionType.LAHU) null else TransactionType.LAHU
                        },
                        label = { Text("له") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LahuGreenBg,
                            selectedLabelColor = LahuGreenText
                        )
                    )
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.ALAYH,
                        onClick = {
                            selectedTypeFilter = if (selectedTypeFilter == TransactionType.ALAYH) null else TransactionType.ALAYH
                        },
                        label = { Text("عليه") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AlayhRedBg,
                            selectedLabelColor = AlayhRedText
                        )
                    )
                    DateRangeFilter.entries.forEach { range ->
                        FilterChip(
                            selected = dateFilter == range,
                            onClick = { dateFilter = range },
                            label = { Text(range.label) }
                        )
                    }
                }
            }
        }

        // Transactions List
        if (filteredTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "لا توجد عمليات مطابقة",
                    description = if (personTransactions.isEmpty()) {
                        "استخدم أزرار «إضافة له» أو «إضافة عليه» أعلاه لتسجيل أول عملية."
                    } else {
                        "لا توجد عمليات ضمن خيارات التصفية المحددة."
                    },
                    modifier = Modifier.widthIn(max = 840.dp)
                )
            }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                TransactionCard(
                    transaction = tx,
                    attachmentCount = attachmentsByTx[tx.id]?.size ?: 0,
                    onClick = { onOpenTransaction(tx.id) },
                    modifier = Modifier.widthIn(max = 840.dp)
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showArchiveConfirm) {
        ConfirmationDialog(
            title = if (person.isArchived) "استعادة من الأرشيف" else "أرشفة الحساب",
            message = if (person.isArchived) {
                "سيعود حساب «${person.name}» إلى قائمة الأشخاص النشطة مع جميع عملياته."
            } else {
                "سيختفي «${person.name}» من القائمة النشطة مع بقاء عملياته ومرفقاته وسجله، وبقاء رصيده ضمن ملخص الحسابات العام."
            },
            confirmText = if (person.isArchived) "استعادة" else "أرشفة",
            onConfirm = {
                showArchiveConfirm = false
                onArchiveOrRestore()
            },
            onDismiss = { showArchiveConfirm = false }
        )
    }

    if (showDeleteConfirmStep1) {
        ConfirmationDialog(
            title = "تحذير: حذف نهائي",
            message = "سيتم حذف «${person.name}» وجميع عملياته ومرفقاته وسجل التغييرات الخاص به نهائياً ولا يمكن التراجع عن ذلك.",
            confirmText = "متابعة للحذف",
            isDestructive = true,
            extraActionText = "إنشاء نسخة أمان قبل الحذف",
            onExtraAction = { onCreateSafetyBackup() },
            onConfirm = {
                showDeleteConfirmStep1 = false
                showDeleteConfirmStep2 = true
            },
            onDismiss = { showDeleteConfirmStep1 = false }
        )
    }

    if (showDeleteConfirmStep2) {
        ConfirmationDialog(
            title = "تأكيد الحذف النهائي",
            message = "هل أنت متأكد تماماً من الحذف النهائي لحساب «${person.name}»؟",
            confirmText = "نعم، احذف نهائياً",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirmStep2 = false
                onPermanentDelete()
            },
            onDismiss = { showDeleteConfirmStep2 = false }
        )
    }
}
