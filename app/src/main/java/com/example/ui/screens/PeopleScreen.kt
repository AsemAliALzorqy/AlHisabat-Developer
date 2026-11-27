package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.TransactionType
import com.example.ui.LedgerUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersonCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SearchField
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText

@Composable
fun PeopleScreen(
    state: LedgerUiState,
    onAddPerson: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenArchive: () -> Unit,
    onEditPerson: (String) -> Unit,
    onAddTransaction: (personId: String, presetType: TransactionType?) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onOpenAuditHistory: (personId: String) -> Unit,
    onArchivePerson: (String) -> Unit,
    onPermanentDeletePerson: (String) -> Unit,
    onCreateSafetyBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTwoPanePersonId by rememberSaveable { mutableStateOf<String?>(null) }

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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 840.dp

        if (isTwoPane) {
            val activeSelection = filteredPeople.find { it.person.id == selectedTwoPanePersonId }
                ?: filteredPeople.firstOrNull()

            Row(modifier = Modifier.fillMaxSize()) {
                PeopleListColumn(
                    state = state,
                    filteredPeople = filteredPeople,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onAddPerson = onAddPerson,
                    onOpenArchive = onOpenArchive,
                    selectedPersonId = activeSelection?.person?.id,
                    onPersonClick = { selectedTwoPanePersonId = it },
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                )
                VerticalDivider(color = BorderLight)
                if (activeSelection != null) {
                    PersonDetailsContent(
                        personId = activeSelection.person.id,
                        state = state,
                        showBackButton = false,
                        onBack = {},
                        onEditPerson = { onEditPerson(activeSelection.person.id) },
                        onAddTransaction = { type -> onAddTransaction(activeSelection.person.id, type) },
                        onOpenTransaction = onOpenTransaction,
                        onOpenAuditHistory = { onOpenAuditHistory(activeSelection.person.id) },
                        onArchiveOrRestore = { onArchivePerson(activeSelection.person.id) },
                        onPermanentDelete = { onPermanentDeletePerson(activeSelection.person.id) },
                        onCreateSafetyBackup = onCreateSafetyBackup,
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        EmptyStateCard(
                            icon = Icons.Outlined.PeopleOutline,
                            title = "اختر شخصاً لعرض حسابه",
                            description = "أو أضف شخصاً جديداً لبدء تسجيل التعاملات."
                        )
                    }
                }
            }
        } else {
            PeopleListColumn(
                state = state,
                filteredPeople = filteredPeople,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onAddPerson = onAddPerson,
                onOpenArchive = onOpenArchive,
                selectedPersonId = null,
                onPersonClick = onOpenPerson,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun PeopleListColumn(
    state: LedgerUiState,
    filteredPeople: List<com.example.domain.model.PersonAccountSummary>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddPerson: () -> Unit,
    onOpenArchive: () -> Unit,
    selectedPersonId: String?,
    onPersonClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("people_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "الأشخاص",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "إجمالي الحسابات النشطة: ${state.activePersonAccounts.size}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                    }
                    PrimaryButton(
                        text = "إضافة شخص",
                        onClick = onAddPerson,
                        icon = Icons.Outlined.Add,
                        testTag = "people_add_btn"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SearchField(
                        query = searchQuery,
                        onQueryChange = onSearchChange,
                        placeholder = "ابحث عن شخص...",
                        modifier = Modifier.weight(1f),
                        testTag = "people_search_field"
                    )
                    SecondaryButton(
                        text = if (state.archivedPersonAccounts.isNotEmpty()) {
                            "الأرشيف (${state.archivedPersonAccounts.size})"
                        } else {
                            "الأرشيف"
                        },
                        onClick = onOpenArchive,
                        icon = Icons.Outlined.Archive,
                        testTag = "people_archive_btn"
                    )
                }
            }
        }

        when {
            state.activePersonAccounts.isEmpty() -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.PeopleOutline,
                        title = "لا يوجد أشخاص في القائمة النشطة",
                        description = if (state.archivedPersonAccounts.isNotEmpty()) {
                            "جميع الأشخاص حالياً في الأرشيف أو يمكنك إضافة شخص جديد."
                        } else {
                            "أضف شخصاً جديداً وحدد عملته الافتراضية لبدء متابعة الحسابات."
                        },
                        actionText = "إضافة شخص",
                        onAction = onAddPerson
                    )
                }
            }
            filteredPeople.isEmpty() -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.SearchOff,
                        title = "لا توجد نتائج مطابقة للبحث",
                        description = "لم يُعثر على حساب يطابق «$searchQuery»."
                    )
                }
            }
            else -> {
                items(filteredPeople, key = { "people_${it.person.id}" }) { account ->
                    PersonCard(
                        account = account,
                        isSelected = account.person.id == selectedPersonId,
                        onOpenAccount = { onPersonClick(account.person.id) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
