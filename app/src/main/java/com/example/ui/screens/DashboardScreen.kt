package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.LedgerUiState
import com.example.ui.components.BalanceSummaryCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.LoadingState
import com.example.ui.components.PersonCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SearchField
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.PetrolTint
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText

@Composable
fun DashboardScreen(
    state: LedgerUiState,
    onAddPerson: () -> Unit,
    onQuickAddTransaction: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenAllPeople: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var expandAllCurrencies by remember { mutableStateOf(false) }

    if (state.isLoading) {
        LoadingState(modifier = modifier)
        return
    }

    val filteredPeople = remember(state.activePersonAccounts, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            state.activePersonAccounts
        } else {
            state.activePersonAccounts.filter {
                it.person.name.contains(q, ignoreCase = true) ||
                    it.balances.any { b -> b.code.contains(q, ignoreCase = true) }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        item {
            Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الحسابات",
                            style = MaterialTheme.typography.headlineMedium,
                            color = DeepPetrol,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ملخص الحسابات والأرصدة حسب كل عملة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    PrimaryButton(
                        text = "إضافة شخص",
                        onClick = onAddPerson,
                        icon = Icons.Outlined.Add,
                        testTag = "dashboard_add_person_btn"
                    )
                }

                if (state.activePersonAccounts.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        text = "تسجيل عملية سريعة",
                        onClick = onQuickAddTransaction,
                        icon = Icons.Outlined.PostAdd,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "dashboard_quick_tx_btn"
                    )
                }
            }
        }

        // Financial Summary Section (per currency, never mixed)
        item {
            Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ملخص الحسابات",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (state.archivedPersonAccounts.isNotEmpty() && state.userSettings.includeArchivedInGlobalSummary) {
                        Surface(
                            color = PetrolTint,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "يشمل المؤرشفين",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepPetrol,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.globalSummary.isEmpty()) {
            item {
                LedgerCard(
                    modifier = Modifier.widthIn(max = 840.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = DeepPetrol
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "لا توجد أرصدة مسجلة بعد",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "تُجمع أرصدة كل عملة بشكل مستقل دون خلط العملات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }
                }
            }
        } else {
            val visibleSummaries = if (expandAllCurrencies) {
                state.globalSummary
            } else {
                state.globalSummary.take(2)
            }
            items(visibleSummaries, key = { "summary_${it.currencyId}" }) { summary ->
                BalanceSummaryCard(
                    summary = summary,
                    modifier = Modifier.widthIn(max = 840.dp)
                )
            }
            if (state.globalSummary.size > 2) {
                item {
                    Row(
                        modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(onClick = { expandAllCurrencies = !expandAllCurrencies }) {
                            Icon(
                                imageVector = if (expandAllCurrencies) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (expandAllCurrencies) {
                                    "إظهار عملات أقل"
                                } else {
                                    "عرض جميع العملات (${state.globalSummary.size})"
                                }
                            )
                        }
                    }
                }
            }
        }

        // People Section Header + Search
        item {
            Column(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الحسابات النشطة (${state.activePersonAccounts.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (state.activePersonAccounts.isNotEmpty()) {
                        TextButton(onClick = onOpenAllPeople) {
                            Text("عرض الكل", color = DeepPetrol)
                        }
                    }
                }

                if (state.activePersonAccounts.isNotEmpty()) {
                    SearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "ابحث باسم الشخص أو العملة...",
                        testTag = "dashboard_search_field"
                    )
                }
            }
        }

        // People List or Empty States
        when {
            state.activePersonAccounts.isEmpty() -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.PeopleOutline,
                        title = "لا يوجد أشخاص مضافون بعد",
                        description = "أضف أول شخص لبدء تسجيل التعاملات المالية ومتابعة الرصيد بدقة وبعدة عملات دون إنترنت.",
                        actionText = "إضافة شخص الآن",
                        onAction = onAddPerson,
                        modifier = Modifier.widthIn(max = 840.dp)
                    )
                }
            }
            filteredPeople.isEmpty() -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.SearchOff,
                        title = "لا توجد نتائج مطابقة",
                        description = "جرّب البحث باسم آخر أو تحقق من قائمة الأرشيف.",
                        modifier = Modifier.widthIn(max = 840.dp)
                    )
                }
            }
            else -> {
                items(filteredPeople, key = { "dash_person_${it.person.id}" }) { account ->
                    PersonCard(
                        account = account,
                        onOpenAccount = { onOpenPerson(account.person.id) },
                        modifier = Modifier.widthIn(max = 840.dp)
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
