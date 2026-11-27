package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BackupMetadataEntity
import com.example.domain.model.BackupVerificationStatus
import com.example.domain.model.MoneyFormatter
import com.example.ui.LedgerUiState
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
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
import com.example.ui.theme.StatusErrorBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSettingsScreen(
    state: LedgerUiState,
    onBack: () -> Unit,
    onCreateManualBackup: () -> Unit,
    onExportBackup: (BackupMetadataEntity, Uri) -> Unit,
    onOpenRestoreScreen: (backupId: String?) -> Unit,
    onDeleteBackup: (BackupMetadataEntity) -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onChangeRetention: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingExportBackup by remember { mutableStateOf<BackupMetadataEntity?>(null) }
    var pendingDeleteBackup by remember { mutableStateOf<BackupMetadataEntity?>(null) }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val target = pendingExportBackup
        if (uri != null && target != null) {
            onExportBackup(target, uri)
        }
        pendingExportBackup = null
    }

    val lastVerified = state.backups.firstOrNull {
        it.verificationStatus == BackupVerificationStatus.VERIFIED
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "النسخ الاحتياطي",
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
            // Last successful backup card
            item {
                LedgerCard(modifier = Modifier.widthIn(max = 840.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = DeepPetrol
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "حالة النسخ الاحتياطي",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText
                            )
                            Text(
                                text = if (lastVerified != null) {
                                    "آخر نسخة موثّقة (${lastVerified.backupType.labelAr}): ${MoneyFormatter.formatDateTime(lastVerified.createdAt)}"
                                } else {
                                    "لم يتم إنشاء نسخة احتياطية بعد"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryButton(
                            text = if (state.isBackupBusy) "جاري الإنشاء..." else "إنشاء نسخة الآن",
                            onClick = onCreateManualBackup,
                            enabled = !state.isBackupBusy,
                            icon = Icons.Outlined.Backup,
                            modifier = Modifier.weight(1f),
                            testTag = "create_manual_backup_btn"
                        )
                        SecondaryButton(
                            text = "استعادة نسخة",
                            onClick = { onOpenRestoreScreen(null) },
                            icon = Icons.Outlined.Restore,
                            modifier = Modifier.weight(1f),
                            testTag = "open_restore_btn"
                        )
                    }
                }
            }

            // Auto backup & retention settings
            item {
                LedgerCard(modifier = Modifier.widthIn(max = 840.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "النسخ التلقائي اليومي",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "يُفحص ويُنشأ تلقائياً مرة واحدة يومياً عند فتح التطبيق، مع التحقق من سلامة الملف (SHA-256) دون الحاجة للإنترنت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = state.userSettings.autoBackupEnabled,
                            onCheckedChange = onToggleAutoBackup,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPetrol
                            )
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = BorderLight)
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "سياسة الاحتفاظ بالنسخ التلقائية",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "النسخ اليدوية ونسخ الأمان لا تُحذف تلقائياً أبداً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            7 to "آخر 7",
                            14 to "آخر 14",
                            30 to "آخر 30",
                            0 to "الاحتفاظ بالكل"
                        ).forEach { (count, label) ->
                            FilterChip(
                                selected = state.userSettings.autoBackupRetentionCount == count,
                                onClick = { onChangeRetention(count) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Advice notice
            item {
                LedgerCard(
                    modifier = Modifier.widthIn(max = 840.dp),
                    containerColor = PetrolTint,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = "تنبيه مهم: تُحفظ البيانات والنسخ التلقائية محلياً داخل مساحة التطبيق على الجهاز. نوصي بتنزيل نسخة ZIP خارجية وحفظها في مجلد آمن أو جهاز آخر بصورة منتظمة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PrimaryText
                    )
                }
            }

            // Backup History Header
            item {
                Row(
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "النسخ المحفوظة (${state.backups.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                }
            }

            if (state.backups.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Backup,
                        title = "لا توجد نسخ احتياطية محفوظة",
                        description = "اضغط على «إنشاء نسخة الآن» لحفظ نسخة كاملة مضغوطة تشمل الأشخاص والعمليات والمرفقات.",
                        modifier = Modifier.widthIn(max = 840.dp)
                    )
                }
            } else {
                items(state.backups, key = { it.id }) { backup ->
                    val isVerified = backup.verificationStatus == BackupVerificationStatus.VERIFIED
                    LedgerCard(
                        modifier = Modifier.widthIn(max = 840.dp),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = backup.backupType.labelAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPetrol
                                )
                                Text(
                                    text = MoneyFormatter.formatDateTime(backup.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isVerified) LahuGreenBg else StatusErrorBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isVerified) LahuGreenText else StatusError,
                                        modifier = Modifier.height(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = backup.verificationStatus.labelAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isVerified) LahuGreenText else StatusError
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${backup.peopleCount} شخص • ${backup.transactionsCount} عملية • ${backup.attachmentsCount} مرفق • ${MoneyFormatter.formatFileSize(backup.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryText
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SecondaryButton(
                                text = "تنزيل ZIP",
                                onClick = {
                                    pendingExportBackup = backup
                                    exportZipLauncher.launch(backup.fileName)
                                },
                                icon = Icons.Outlined.Download,
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton(
                                text = "استعادة",
                                onClick = { onOpenRestoreScreen(backup.id) },
                                icon = Icons.Outlined.Restore,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { pendingDeleteBackup = backup },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "حذف النسخة",
                                    tint = StatusError
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    pendingDeleteBackup?.let { backup ->
        ConfirmationDialog(
            title = "حذف النسخة الاحتياطية",
            message = "هل تريد حذف هذه النسخة المحلية (${backup.fileName})؟",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = {
                pendingDeleteBackup = null
                onDeleteBackup(backup)
            },
            onDismiss = { pendingDeleteBackup = null }
        )
    }
}
