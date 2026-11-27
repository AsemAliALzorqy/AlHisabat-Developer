package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AttachmentStorageManager
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.MoneyFormatter
import com.example.domain.model.TransactionType
import com.example.ui.components.AmountInputField
import com.example.ui.components.AttachmentItemCard
import com.example.ui.components.AttachmentPreviewDialog
import com.example.ui.components.CurrencyChip
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.LedgerTextField
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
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
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    existingTransaction: TransactionEntity?,
    existingAttachments: List<AttachmentEntity>,
    people: List<PersonEntity>,
    activeCurrencies: List<CurrencyEntity>,
    allCurrencies: List<CurrencyEntity>,
    initialPersonId: String?,
    initialType: TransactionType?,
    attachmentStorage: AttachmentStorageManager,
    onSave: (
        personId: String,
        type: TransactionType,
        amount: BigDecimal,
        currencyId: String,
        transactionDate: Long,
        note: String,
        newAttachmentUris: List<Uri>,
        removedAttachmentIds: List<String>
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activePeople = remember(people, existingTransaction) {
        people.filter { !it.isArchived || it.id == existingTransaction?.personId }
    }

    val initialPerson = remember(activePeople, existingTransaction, initialPersonId) {
        activePeople.find { it.id == (existingTransaction?.personId ?: initialPersonId) }
            ?: activePeople.firstOrNull()
    }

    var selectedPersonId by remember(existingTransaction?.id, initialPerson?.id) {
        mutableStateOf(initialPerson?.id ?: "")
    }
    var selectedType by remember(existingTransaction?.id, initialType) {
        mutableStateOf(existingTransaction?.type ?: initialType ?: TransactionType.LAHU)
    }

    val selectableCurrencies = remember(activeCurrencies, allCurrencies, existingTransaction, selectedPersonId) {
        val list = activeCurrencies.toMutableList()
        val ensureId = existingTransaction?.currencyId
            ?: people.find { it.id == selectedPersonId }?.defaultCurrencyId
        if (ensureId != null && list.none { it.id == ensureId }) {
            allCurrencies.find { it.id == ensureId }?.let { list.add(0, it) }
        }
        list
    }

    var selectedCurrencyId by remember(existingTransaction?.id, initialPerson?.id) {
        mutableStateOf(
            existingTransaction?.currencyId
                ?: initialPerson?.defaultCurrencyId
                ?: selectableCurrencies.firstOrNull()?.id
                ?: "SAR"
        )
    }

    var amountInput by remember(existingTransaction?.id) {
        mutableStateOf(
            existingTransaction?.let { MoneyFormatter.formatEditableAmount(it.amountExact) } ?: ""
        )
    }
    var selectedDateMillis by remember(existingTransaction?.id) {
        mutableLongStateOf(existingTransaction?.transactionDate ?: System.currentTimeMillis())
    }
    var noteInput by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.note ?: "")
    }

    val pendingUris = remember(existingTransaction?.id) { mutableStateListOf<Uri>() }
    val removedExistingIds = remember(existingTransaction?.id) { mutableStateListOf<String>() }
    var previewAttachment by remember { mutableStateOf<AttachmentEntity?>(null) }

    var showPersonDropdown by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var personError by remember { mutableStateOf<String?>(null) }
    var attachmentNotice by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachmentNotice = null
            pendingUris.add(uri)
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri)
            if (mime != null && !attachmentStorage.isSupportedMimeType(mime)) {
                attachmentNotice = "نوع الملف غير مدعوم. يُسمح فقط بالصور وملفات PDF."
            } else {
                attachmentNotice = null
                pendingUris.add(uri)
            }
        }
    }

    val selectedPerson = people.find { it.id == selectedPersonId }
    val selectedCurrency = allCurrencies.find { it.id == selectedCurrencyId }
        ?: selectableCurrencies.firstOrNull()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingTransaction == null) "إضافة عملية مالية" else "تعديل العملية",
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
        if (activePeople.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.AttachFile,
                    title = "لا يوجد أشخاص بعد",
                    description = "أضف شخصاً أولاً لتتمكن من تسجيل عملية مالية له.",
                    actionText = "رجوع",
                    onAction = onBack
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LedgerCard(
                modifier = Modifier.widthIn(max = 680.dp),
                contentPadding = PaddingValues(18.dp)
            ) {
                // 1. الشخص (Person)
                Text(
                    text = "1. الشخص",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(6.dp))
                Box {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = existingTransaction == null) {
                                showPersonDropdown = true
                            }
                            .testTag("tx_person_selector"),
                        shape = RoundedCornerShape(12.dp),
                        color = NeutralSurface,
                        border = BorderStroke(
                            1.dp,
                            if (personError != null) StatusError else BorderLight
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = selectedPerson?.name ?: "اختر الشخص",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selectedPerson == null) SecondaryText else PrimaryText,
                                fontWeight = FontWeight.Medium
                            )
                            if (existingTransaction == null) {
                                Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = SecondaryText)
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = showPersonDropdown,
                        onDismissRequest = { showPersonDropdown = false }
                    ) {
                        activePeople.forEach { person ->
                            DropdownMenuItem(
                                text = { Text(person.name) },
                                onClick = {
                                    selectedPersonId = person.id
                                    personError = null
                                    // Automatically adopt person's default currency on selection
                                    selectedCurrencyId = person.defaultCurrencyId
                                    showPersonDropdown = false
                                }
                            )
                        }
                    }
                }
                if (personError != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(personError!!, style = MaterialTheme.typography.bodySmall, color = StatusError)
                }

                Spacer(Modifier.height(18.dp))

                // 2. نوع العملية: له أو عليه (Strictly 2 types)
                Text(
                    text = "2. نوع العملية",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TransactionTypeOptionButton(
                        title = "له",
                        subtitle = "مستحق للشخص (أنا مدين له)",
                        selected = selectedType == TransactionType.LAHU,
                        selectedBg = LahuGreenBg,
                        selectedText = LahuGreenText,
                        onClick = { selectedType = TransactionType.LAHU },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_type_lahu")
                    )
                    TransactionTypeOptionButton(
                        title = "عليه",
                        subtitle = "مستحق لي عنده (هو مدين لي)",
                        selected = selectedType == TransactionType.ALAYH,
                        selectedBg = AlayhRedBg,
                        selectedText = AlayhRedText,
                        onClick = { selectedType = TransactionType.ALAYH },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_type_alayh")
                    )
                }

                Spacer(Modifier.height(18.dp))

                // 3. العملة
                Text(
                    text = "3. العملة",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectableCurrencies.forEach { currency ->
                        CurrencyChip(
                            currency = currency,
                            selected = currency.id == selectedCurrencyId,
                            onClick = {
                                selectedCurrencyId = currency.id
                                if (amountError != null) amountError = null
                            },
                            modifier = Modifier.testTag("tx_currency_${currency.code}")
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // 4. المبلغ (أكبر وأوضح عنصر في النموذج)
                Text(
                    text = "4. المبلغ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(6.dp))
                AmountInputField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it
                        if (amountError != null) amountError = null
                    },
                    currencyCode = selectedCurrency?.code ?: selectedCurrencyId,
                    decimalPlaces = selectedCurrency?.decimalPlaces ?: 2,
                    isError = amountError != null,
                    errorText = amountError,
                    testTag = "tx_amount_input"
                )

                Spacer(Modifier.height(18.dp))

                // 5. التاريخ
                Text(
                    text = "5. التاريخ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(6.dp))
                DatePickerField(
                    selectedDateMillis = selectedDateMillis,
                    onDateSelected = { selectedDateMillis = it },
                    label = "تاريخ العملية"
                )

                Spacer(Modifier.height(18.dp))

                // 6. البيان (اختياري)
                Text(
                    text = "6. البيان (اختياري)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(6.dp))
                LedgerTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = "البيان أو الوصف",
                    placeholder = "مثال: فاتورة بضاعة، سلفة شخصية، إيجار...",
                    singleLine = false,
                    maxLines = 3,
                    testTag = "tx_note_input"
                )

                Spacer(Modifier.height(18.dp))

                // 7. المرفقات (اختياري)
                Text(
                    text = "7. المرفقات (اختياري)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecondaryButton(
                        text = "إرفاق صورة",
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        icon = Icons.Outlined.Image,
                        modifier = Modifier.weight(1f),
                        testTag = "tx_attach_image_btn"
                    )
                    SecondaryButton(
                        text = "إرفاق PDF",
                        onClick = {
                            pdfPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                        },
                        icon = Icons.Outlined.PictureAsPdf,
                        modifier = Modifier.weight(1f),
                        testTag = "tx_attach_pdf_btn"
                    )
                }
                if (attachmentNotice != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = attachmentNotice!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusError
                    )
                }

                // Existing attachments when editing
                val keptExisting = existingAttachments.filter { it.id !in removedExistingIds }
                if (keptExisting.isNotEmpty() || pendingUris.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        keptExisting.forEach { att ->
                            AttachmentItemCard(
                                attachment = att,
                                onPreview = { previewAttachment = att },
                                onDelete = { removedExistingIds.add(att.id) }
                            )
                        }
                        pendingUris.forEachIndexed { index, uri ->
                            val fileName = remember(uri) {
                                queryUriFileName(context, uri) ?: "مرفق جديد #${index + 1}"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PetrolTint,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = DeepPetrol)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = fileName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PrimaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { pendingUris.removeAt(index) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "إزالة المرفق", tint = StatusError)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // 8. زر الحفظ
                PrimaryButton(
                    text = if (existingTransaction == null) "حفظ العملية" else "حفظ التعديلات",
                    onClick = {
                        if (selectedPersonId.isBlank()) {
                            personError = "يرجى اختيار الشخص"
                            return@PrimaryButton
                        }
                        val decimals = selectedCurrency?.decimalPlaces ?: 2
                        val parsed = MoneyFormatter.parsePositiveAmount(amountInput, decimals)
                        if (parsed == null) {
                            amountError = if (decimals == 0) {
                                "أدخل مبلغاً صحيحاً أكبر من صفر وبدون كسور لهذه العملة"
                            } else {
                                "أدخل مبلغاً صحيحاً أكبر من صفر (حتى $decimals منازل عشرية)"
                            }
                            return@PrimaryButton
                        }
                        onSave(
                            selectedPersonId,
                            selectedType,
                            parsed,
                            selectedCurrencyId,
                            selectedDateMillis,
                            noteInput.trim(),
                            pendingUris.toList(),
                            removedExistingIds.toList()
                        )
                    },
                    icon = Icons.Outlined.Save,
                    containerColor = if (selectedType == TransactionType.LAHU) LahuGreenText else AlayhRedText,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "save_transaction_button"
                )
            }
            Spacer(Modifier.height(72.dp))
        }
    }

    previewAttachment?.let { att ->
        AttachmentPreviewDialog(
            attachment = att,
            localFile = attachmentStorage.resolveFile(att.localRelativePath),
            onSaveCopy = {},
            onDismiss = { previewAttachment = null }
        )
    }
}

@Composable
private fun TransactionTypeOptionButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    selectedBg: Color,
    selectedText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) selectedBg else NeutralSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) selectedText else BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) selectedText else PrimaryText
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) selectedText.copy(alpha = 0.9f) else SecondaryText
            )
        }
    }
}

private fun queryUriFileName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    } catch (_: Exception) {
        null
    }
}
