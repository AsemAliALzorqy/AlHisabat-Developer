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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CurrencyEntity
import com.example.ui.LedgerUiState
import com.example.ui.components.CurrencyBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.LedgerTextField
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PetrolTint
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyManagementScreen(
    state: LedgerUiState,
    onBack: () -> Unit,
    onAddCurrency: (code: String, name: String, symbol: String, decimalPlaces: Int) -> Unit,
    onUpdateCurrency: (currencyId: String, name: String, symbol: String, decimalPlaces: Int, isActive: Boolean) -> Unit,
    onToggleActive: (currencyId: String, active: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCurrency by remember { mutableStateOf<CurrencyEntity?>(null) }

    val txCountByCurrency = remember(state.transactions) {
        state.transactions.groupingBy { it.currencyId }.eachCount()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "إدارة العملات",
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
                        text = "كل عملة مستقلة تماماً في الحساب والأرصدة. لا تُحذف العملات المستخدمة في عمليات سابقة؛ بل يمكنك تعطيلها للعمليات الجديدة مع الحفاظ على السجلات التاريخية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText
                    )
                }
            }

            item {
                PrimaryButton(
                    text = "إضافة عملة مخصصة",
                    onClick = { showAddDialog = true },
                    icon = Icons.Outlined.Add,
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
                    testTag = "add_custom_currency_btn"
                )
            }

            if (state.currencies.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.CurrencyExchange,
                        title = "لا توجد عملات",
                        description = "أضف عملة جديدة للبدء.",
                        modifier = Modifier.widthIn(max = 840.dp)
                    )
                }
            } else {
                items(state.currencies, key = { it.id }) { currency ->
                    val usageCount = txCountByCurrency[currency.id] ?: 0
                    LedgerCard(
                        modifier = Modifier.widthIn(max = 840.dp),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                CurrencyBadge(code = currency.code, selected = currency.isActive)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = currency.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PrimaryText
                                        )
                                        if (!currency.isActive) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                color = StatusWarningBg,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "معطّلة للجديد",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusWarning
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "الرمز: ${currency.symbol} • الكسور: ${currency.decimalPlaces} • العمليات: $usageCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingCurrency = currency },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "تعديل العملة", tint = DeepPetrol)
                                }
                                Switch(
                                    checked = currency.isActive,
                                    onCheckedChange = { onToggleActive(currency.id, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = DeepPetrol
                                    )
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddDialog) {
        CurrencyEditorDialog(
            existing = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { code, name, symbol, decimals ->
                showAddDialog = false
                onAddCurrency(code, name, symbol, decimals)
            }
        )
    }

    editingCurrency?.let { curr ->
        CurrencyEditorDialog(
            existing = curr,
            onDismiss = { editingCurrency = null },
            onConfirm = { _, name, symbol, decimals ->
                editingCurrency = null
                onUpdateCurrency(curr.id, name, symbol, decimals, curr.isActive)
            }
        )
    }
}

@Composable
private fun CurrencyEditorDialog(
    existing: CurrencyEntity?,
    onDismiss: () -> Unit,
    onConfirm: (code: String, name: String, symbol: String, decimalPlaces: Int) -> Unit
) {
    var code by remember(existing) { mutableStateOf(existing?.code ?: "") }
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var symbol by remember(existing) { mutableStateOf(existing?.symbol ?: "") }
    var decimalPlaces by remember(existing) { mutableIntStateOf(existing?.decimalPlaces ?: 2) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeutralSurface,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = if (existing == null) "إضافة عملة جديدة" else "تعديل ${existing.code}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (existing == null) {
                    LedgerTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(8); errorMsg = null },
                        label = "رمز العملة (مثل EUR, TRY)",
                        placeholder = "EUR",
                        keyboardType = KeyboardType.Ascii,
                        testTag = "currency_code_input"
                    )
                }
                LedgerTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = "اسم العملة",
                    placeholder = "يورو",
                    testTag = "currency_name_input"
                )
                LedgerTextField(
                    value = symbol,
                    onValueChange = { symbol = it },
                    label = "رمز العرض",
                    placeholder = "€",
                    testTag = "currency_symbol_input"
                )
                Column {
                    Text(
                        text = "عدد المنازل العشرية",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 2, 3).forEach { dec ->
                            FilterChip(
                                selected = decimalPlaces == dec,
                                onClick = { decimalPlaces = dec },
                                label = { Text("$dec") }
                            )
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanCode = code.trim().uppercase()
                    val cleanName = name.trim()
                    if (existing == null && cleanCode.isEmpty()) {
                        errorMsg = "يرجى إدخال رمز العملة"
                        return@Button
                    }
                    if (cleanName.isEmpty()) {
                        errorMsg = "يرجى إدخال اسم العملة"
                        return@Button
                    }
                    onConfirm(cleanCode, cleanName, symbol.trim().ifEmpty { cleanCode }, decimalPlaces)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPetrol)
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
