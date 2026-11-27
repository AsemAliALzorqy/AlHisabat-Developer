package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.TransactionAuditSnapshot
import com.example.domain.model.AuditActionType
import com.example.domain.model.MoneyFormatter
import com.example.ui.LedgerUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.theme.AlayhRedBg
import com.example.ui.theme.AlayhRedText
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.LahuGreenBg
import com.example.ui.theme.LahuGreenText
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PetrolTint
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditHistoryScreen(
    state: LedgerUiState,
    personIdFilter: String?,
    transactionIdFilter: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var actionFilter by remember { mutableStateOf<AuditActionType?>(null) }

    val moshi = remember {
        Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }
    val snapshotAdapter = remember(moshi) {
        moshi.adapter(TransactionAuditSnapshot::class.java)
    }

    val peopleById = remember(state.people) { state.people.associateBy { it.id } }

    val filteredLogs = remember(state.auditLogs, personIdFilter, transactionIdFilter, actionFilter) {
        state.auditLogs.filter { log ->
            val matchPerson = personIdFilter == null || log.personId == personIdFilter
            val matchTx = transactionIdFilter == null || log.transactionId == transactionIdFilter
            val matchAction = actionFilter == null || log.actionType == actionFilter
            matchPerson && matchTx && matchAction
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            TopAppBar(
                title = {
                    val scopeLabel = when {
                        transactionIdFilter != null -> "سجل تغييرات العملية"
                        personIdFilter != null -> "سجل تغييرات ${peopleById[personIdFilter]?.name ?: "الحساب"}"
                        else -> "سجل التغييرات العام"
                    }
                    Text(
                        text = scopeLabel,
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = actionFilter == null,
                        onClick = { actionFilter = null },
                        label = { Text("الكل (${filteredLogs.size})") }
                    )
                    AuditActionType.entries.forEach { action ->
                        FilterChip(
                            selected = actionFilter == action,
                            onClick = { actionFilter = if (actionFilter == action) null else action },
                            label = { Text(action.labelAr) }
                        )
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "لا توجد تغييرات مسجلة",
                        description = "سيظهر هنا كل إنشاء أو تعديل أو حذف للعمليات مع الوقت والقيم السابقة والجديدة.",
                        modifier = Modifier.widthIn(max = 840.dp)
                    )
                }
            } else {
                items(filteredLogs, key = { it.id }) { log ->
                    val (badgeBg, badgeText) = when (log.actionType) {
                        AuditActionType.CREATE -> LahuGreenBg to LahuGreenText
                        AuditActionType.UPDATE -> StatusInfoBg to StatusInfo
                        AuditActionType.DELETE -> AlayhRedBg to AlayhRedText
                    }
                    val prevSnap = remember(log.previousValueJson) {
                        log.previousValueJson?.let {
                            try { snapshotAdapter.fromJson(it) } catch (_: Exception) { null }
                        }
                    }
                    val newSnap = remember(log.newValueJson) {
                        log.newValueJson?.let {
                            try { snapshotAdapter.fromJson(it) } catch (_: Exception) { null }
                        }
                    }

                    LedgerCard(
                        modifier = Modifier.widthIn(max = 840.dp),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeBg
                            ) {
                                Text(
                                    text = log.actionType.labelAr,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeText
                                )
                            }
                            Text(
                                text = MoneyFormatter.formatDateTime(log.timestamp),
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        if (personIdFilter == null) {
                            Text(
                                text = peopleById[log.personId]?.name ?: "حساب محذوف",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPetrol
                            )
                            Spacer(Modifier.height(2.dp))
                        }

                        Text(
                            text = log.changeSummary,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryText
                        )

                        if (prevSnap != null || newSnap != null) {
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (prevSnap != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = AlayhRedBg.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "القيمة السابقة: ${prevSnap.type} \u2066${prevSnap.amount} ${prevSnap.currencyCode}\u2069" +
                                                if (prevSnap.note.isNotBlank()) " — ${prevSnap.note}" else "",
                                            modifier = Modifier.padding(8.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PrimaryText
                                        )
                                    }
                                }
                                if (newSnap != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = PetrolTint.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "القيمة الجديدة: ${newSnap.type} \u2066${newSnap.amount} ${newSnap.currencyCode}\u2069" +
                                                if (newSnap.note.isNotBlank()) " — ${newSnap.note}" else "",
                                            modifier = Modifier.padding(8.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PrimaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
