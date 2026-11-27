package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AttachmentStorageManager
import com.example.data.local.entity.AttachmentEntity
import com.example.domain.model.MoneyFormatter
import com.example.domain.model.TransactionType
import com.example.ui.LedgerUiState
import com.example.ui.components.AttachmentItemCard
import com.example.ui.components.AttachmentPreviewDialog
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.TransactionTypeBadge
import com.example.ui.theme.AlayhRedBg
import com.example.ui.theme.AlayhRedText
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.LahuGreenBg
import com.example.ui.theme.LahuGreenText
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailsScreen(
    transactionId: String,
    state: LedgerUiState,
    attachmentStorage: AttachmentStorageManager,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenAuditHistory: () -> Unit,
    onAddAttachment: (personId: String, uri: Uri) -> Unit,
    onRemoveAttachment: (AttachmentEntity) -> Unit,
    onExportAttachment: (AttachmentEntity, Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val tx = state.transactions.find { it.id == transactionId }
    val person = tx?.let { t -> state.people.find { it.id == t.personId } }
    val attachments = remember(state.attachments, transactionId) {
        state.attachments.filter { it.transactionId == transactionId }
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var attachmentToDelete by remember { mutableStateOf<AttachmentEntity?>(null) }
    var previewAttachment by remember { mutableStateOf<AttachmentEntity?>(null) }
    var pendingExportAttachment by remember { mutableStateOf<AttachmentEntity?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && tx != null) {
            onAddAttachment(tx.personId, uri)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && tx != null) {
            onAddAttachment(tx.personId, uri)
        }
    }

    val saveAttachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val att = pendingExportAttachment
        if (uri != null && att != null) {
            onExportAttachment(att, uri)
        }
        pendingExportAttachment = null
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "تفاصيل العملية",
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
        if (tx == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.AttachFile,
                    title = "العملية غير موجودة",
                    description = "قد تكون هذه العملية قد حُذفت.",
                    actionText = "العودة",
                    onAction = onBack
                )
            }
            return@Scaffold
        }

        val amountColor = if (tx.type == TransactionType.LAHU) LahuGreenText else AlayhRedText
        val amountBg = if (tx.type == TransactionType.LAHU) LahuGreenBg else AlayhRedBg

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Amount & Type Card
            LedgerCard(modifier = Modifier.widthIn(max = 720.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TransactionTypeBadge(type = tx.type)
                    Text(
                        text = MoneyFormatter.formatDate(tx.transactionDate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = amountBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (tx.type == TransactionType.LAHU) {
                                "له (مستحق للشخص)"
                            } else {
                                "عليه (مستحق لي عند الشخص)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = amountColor
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = MoneyFormatter.formatIsolatedAmountWithCode(
                                tx.amountExact,
                                tx.currencyDecimalPlacesSnapshot,
                                tx.currencyCodeSnapshot
                            ),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = amountColor
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = BorderLight)
                Spacer(Modifier.height(12.dp))

                DetailInfoRow(label = "الشخص", value = person?.name ?: "غير معروف")
                Spacer(Modifier.height(8.dp))
                DetailInfoRow(
                    label = "العملة",
                    value = "${tx.currencyNameSnapshot} (${tx.currencyCodeSnapshot})"
                )
                Spacer(Modifier.height(8.dp))
                DetailInfoRow(
                    label = "البيان",
                    value = tx.note.ifBlank { "لا يوجد بيان" }
                )
                Spacer(Modifier.height(8.dp))
                DetailInfoRow(
                    label = "تاريخ الإنشاء",
                    value = MoneyFormatter.formatDateTime(tx.createdAt)
                )
                if (tx.updatedAt != tx.createdAt) {
                    Spacer(Modifier.height(8.dp))
                    DetailInfoRow(
                        label = "آخر تعديل",
                        value = MoneyFormatter.formatDateTime(tx.updatedAt)
                    )
                }
            }

            // Actions Row
            if (!tx.isDeleted) {
                Row(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrimaryButton(
                        text = "تعديل العملية",
                        onClick = onEdit,
                        icon = Icons.Outlined.Edit,
                        modifier = Modifier.weight(1f),
                        testTag = "tx_detail_edit_btn"
                    )
                    SecondaryButton(
                        text = "حذف العملية",
                        onClick = { showDeleteConfirm = true },
                        icon = Icons.Outlined.DeleteOutline,
                        contentColor = StatusError,
                        borderColor = StatusError.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f),
                        testTag = "tx_detail_delete_btn"
                    )
                }
            }

            SecondaryButton(
                text = "عرض سجل التغييرات لهذه العملية",
                onClick = onOpenAuditHistory,
                icon = Icons.Outlined.History,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                testTag = "tx_detail_audit_btn"
            )

            // Attachments Section
            LedgerCard(modifier = Modifier.widthIn(max = 720.dp)) {
                Text(
                    text = "المرفقات (${attachments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(8.dp))

                if (!tx.isDeleted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryButton(
                            text = "إضافة صورة",
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            icon = Icons.Outlined.Image,
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = "إضافة PDF",
                            onClick = {
                                pdfPicker.launch(arrayOf("application/pdf", "image/*"))
                            },
                            icon = Icons.Outlined.PictureAsPdf,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (attachments.isEmpty()) {
                    Text(
                        text = "لا توجد صور أو مستندات مرفقة بهذه العملية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        attachments.forEach { att ->
                            AttachmentItemCard(
                                attachment = att,
                                onPreview = { previewAttachment = att },
                                onDownload = {
                                    pendingExportAttachment = att
                                    saveAttachmentLauncher.launch(att.fileName)
                                },
                                onDelete = if (!tx.isDeleted) {
                                    { attachmentToDelete = att }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "حذف العملية",
            message = "سيتم استبعاد هذه العملية من الأرصدة الحالية مع الاحتفاظ بسجل حذفها في سجل التغييرات.",
            confirmText = "تأكيد الحذف",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    attachmentToDelete?.let { att ->
        ConfirmationDialog(
            title = "حذف المرفق",
            message = "هل تريد حذف المرفق «${att.fileName}»؟",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = {
                attachmentToDelete = null
                onRemoveAttachment(att)
            },
            onDismiss = { attachmentToDelete = null }
        )
    }

    previewAttachment?.let { att ->
        AttachmentPreviewDialog(
            attachment = att,
            localFile = attachmentStorage.resolveFile(att.localRelativePath),
            onSaveCopy = {
                pendingExportAttachment = att
                saveAttachmentLauncher.launch(att.fileName)
            },
            onDismiss = { previewAttachment = null }
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = SecondaryText
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = PrimaryText
        )
    }
}
