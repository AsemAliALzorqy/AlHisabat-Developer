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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.example.domain.model.PersonAccountSummary
import com.example.ui.LedgerUiState
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.PersonCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PetrolTint
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    state: LedgerUiState,
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onRestorePerson: (String) -> Unit,
    onPermanentDeletePerson: (String) -> Unit,
    onCreateSafetyBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteStep1 by remember { mutableStateOf<PersonAccountSummary?>(null) }
    var pendingDeleteStep2 by remember { mutableStateOf<PersonAccountSummary?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "الأرشيف (${state.archivedPersonAccounts.size})",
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                LedgerCard(
                    modifier = Modifier.widthIn(max = 840.dp),
                    containerColor = PetrolTint,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = "تبقى أرصدة الأشخاص المؤرشفين وعملياتهم ومرفقاتهم محفوظة بالكامل وتدخل ضمن الملخص العام افتراضياً، ويمكنك استعادتهم في أي وقت.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText
                    )
                }
            }

            if (state.archivedPersonAccounts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Archive,
                        title = "الأرشيف فارغ",
                        description = "لا يوجد أشخاص مؤرشفون حالياً.",
                        modifier = Modifier.widthIn(max = 840.dp)
                    )
                }
            } else {
                items(state.archivedPersonAccounts, key = { it.person.id }) { account ->
                    Column(
                        modifier = Modifier.widthIn(max = 840.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PersonCard(
                            account = account,
                            onOpenAccount = { onOpenPerson(account.person.id) }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PrimaryButton(
                                text = "استعادة الحساب",
                                onClick = { onRestorePerson(account.person.id) },
                                icon = Icons.Outlined.Unarchive,
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton(
                                text = "حذف نهائي",
                                onClick = { pendingDeleteStep1 = account },
                                icon = Icons.Outlined.DeleteForever,
                                contentColor = StatusError,
                                borderColor = StatusError.copy(alpha = 0.4f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    pendingDeleteStep1?.let { account ->
        ConfirmationDialog(
            title = "تحذير: حذف نهائي",
            message = "سيتم حذف «${account.person.name}» وجميع عملياته ومرفقاته وسجل تغييراته نهائياً ولا يمكن التراجع.",
            confirmText = "متابعة",
            isDestructive = true,
            extraActionText = "إنشاء نسخة أمان أولاً",
            onExtraAction = onCreateSafetyBackup,
            onConfirm = {
                pendingDeleteStep1 = null
                pendingDeleteStep2 = account
            },
            onDismiss = { pendingDeleteStep1 = null }
        )
    }

    pendingDeleteStep2?.let { account ->
        ConfirmationDialog(
            title = "تأكيد الحذف النهائي",
            message = "هل تؤكد الحذف النهائي لحساب «${account.person.name}»؟",
            confirmText = "حذف نهائي",
            isDestructive = true,
            onConfirm = {
                val id = account.person.id
                pendingDeleteStep2 = null
                onPermanentDeletePerson(id)
            },
            onDismiss = { pendingDeleteStep2 = null }
        )
    }
}
