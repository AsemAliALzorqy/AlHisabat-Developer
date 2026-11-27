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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.MoneyFormatter
import com.example.ui.RestoreSessionState
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.LedgerCard
import com.example.ui.components.PrimaryButton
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
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestoreBackupScreen(
    preselectedBackupId: String?,
    restoreState: RestoreSessionState,
    onInspectLocalBackup: (String) -> Unit,
    onInspectExternalUri: (Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onClearSession: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConfirmDialog by remember { mutableStateOf(false) }

    val openZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onInspectExternalUri(uri)
        }
    }

    LaunchedEffect(preselectedBackupId) {
        if (!preselectedBackupId.isNullOrBlank()) {
            onInspectLocalBackup(preselectedBackupId)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "استعادة نسخة احتياطية",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onClearSession()
                            onBack()
                        },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Step 1: Select file
            LedgerCard(modifier = Modifier.widthIn(max = 720.dp)) {
                Text(
                    text = "اختيار ملف النسخة الاحتياطية (.zip)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "يتم التحقق من توافق الإصدار وسلامة البيانات والمرفقات عبر SHA-256 قبل إجراء أي استعادة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = "اختيار ملف ZIP من الجهاز",
                    onClick = {
                        openZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                    },
                    icon = Icons.Outlined.FolderOpen,
                    enabled = !restoreState.isInspecting && !restoreState.isRestoring,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pick_restore_zip_btn"
                )
            }

            if (restoreState.isInspecting) {
                LedgerCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = DeepPetrol)
                        Spacer(Modifier.width(12.dp))
                        Text("جاري فحص النسخة والتحقق من SHA-256...", color = PrimaryText)
                    }
                }
            }

            restoreState.errorMessage?.let { err ->
                LedgerCard(
                    modifier = Modifier.widthIn(max = 720.dp),
                    containerColor = StatusErrorBg,
                    borderColor = StatusError.copy(alpha = 0.4f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = StatusError)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "تعذّرت قراءة النسخة الاحتياطية",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusError
                            )
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PrimaryText
                            )
                        }
                    }
                }
            }

            // Steps 3-7: Preview, Compatibility, Safety Backup notice, Confirm
            restoreState.preview?.let { preview ->
                LedgerCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = LahuGreenText
                        )
                        Text(
                            text = "تم التحقق من سلامة النسخة بنجاح",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = LahuGreenText
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = BorderLight)
                    Spacer(Modifier.height(12.dp))

                    RestorePreviewRow("المصدر", preview.sourceLabel)
                    RestorePreviewRow("تاريخ النسخة", MoneyFormatter.formatDateTime(preview.createdAt))
                    RestorePreviewRow("النوع", preview.backupType.labelAr)
                    RestorePreviewRow("عدد الأشخاص", "${preview.peopleCount}")
                    RestorePreviewRow("عدد العملات", "${preview.currenciesCount}")
                    RestorePreviewRow("عدد العمليات", "${preview.transactionsCount}")
                    RestorePreviewRow("عدد المرفقات", "${preview.attachmentsCount}")
                    RestorePreviewRow("سجلات التغيير", "${preview.auditLogsCount}")
                    RestorePreviewRow("حجم الملف", MoneyFormatter.formatFileSize(preview.sizeBytes))
                    RestorePreviewRow(
                        "توافق الإصدار",
                        if (preview.isSchemaCompatible) "متوافق (v${preview.schemaVersion})" else "غير متوافق"
                    )

                    Spacer(Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusWarningBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = StatusWarning)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "تنبيه: ستُستبدل البيانات الحالية ببيانات هذه النسخة. سيقوم التطبيق تلقائياً بأخذ نسخة أمان محلية من وضعك الحالي قبل تنفيذ الاستعادة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryText
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    PrimaryButton(
                        text = if (restoreState.isRestoring) "جاري الاستعادة والتحقق..." else "تأكيد الاستعادة الآن",
                        onClick = { showConfirmDialog = true },
                        enabled = preview.isSchemaCompatible && !restoreState.isRestoring,
                        icon = Icons.Outlined.Restore,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "execute_restore_btn"
                    )
                }
            }
        }
    }

    if (showConfirmDialog) {
        ConfirmationDialog(
            title = "تأكيد استعادة البيانات",
            message = "سيتم إنشاء نسخة أمان للبيانات الحالية ثم استبدالها بالكامل بمحتوى النسخة المختارة والتحقق منها. هل تريد المتابعة؟",
            confirmText = "نعم، استعد البيانات",
            onConfirm = {
                showConfirmDialog = false
                onConfirmRestore()
            },
            onDismiss = { showConfirmDialog = false }
        )
    }
}

@Composable
private fun RestorePreviewRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = PrimaryText)
    }
}
