package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.BalanceDirection
import com.example.domain.model.CurrencyBalanceSummary
import com.example.domain.model.GlobalCurrencySummary
import com.example.domain.model.MoneyFormatter
import com.example.domain.model.PersonAccountSummary
import com.example.domain.model.TransactionType
import com.example.ui.theme.AlayhRedBg
import com.example.ui.theme.AlayhRedText
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.DisabledColor
import com.example.ui.theme.LahuGreenBg
import com.example.ui.theme.LahuGreenText
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PetrolTint
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryTeal
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = NeutralSurface,
    borderColor: Color = BorderLight,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = DeepPetrol,
    testTag: String? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
            disabledContainerColor = DisabledColor.copy(alpha = 0.35f),
            disabledContentColor = SecondaryText
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = DeepPetrol,
    borderColor: Color = BorderLight,
    testTag: String? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (enabled) borderColor else DisabledColor.copy(alpha = 0.3f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = contentColor,
            disabledContentColor = DisabledColor
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusBadge(
    direction: BalanceDirection,
    modifier: Modifier = Modifier
) {
    val (bg, fg, label) = when (direction) {
        BalanceDirection.LAHU -> Triple(LahuGreenBg, LahuGreenText, "له")
        BalanceDirection.ALAYH -> Triple(AlayhRedBg, AlayhRedText, "عليه")
        BalanceDirection.BALANCED -> Triple(PetrolTint, DeepPetrol, "متوازن")
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}

@Composable
fun TransactionTypeBadge(
    type: TransactionType,
    modifier: Modifier = Modifier
) {
    val (bg, fg, label) = when (type) {
        TransactionType.LAHU -> Triple(LahuGreenBg, LahuGreenText, "له")
        TransactionType.ALAYH -> Triple(AlayhRedBg, AlayhRedText, "عليه")
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}

@Composable
fun CurrencyBadge(
    code: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) DeepPetrol else PetrolTint
    ) {
        Text(
            text = code,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else DeepPetrol
        )
    }
}

@Composable
fun BalanceSummaryCard(
    summary: GlobalCurrencySummary,
    modifier: Modifier = Modifier
) {
    val netColor = when (summary.direction) {
        BalanceDirection.LAHU -> LahuGreenText
        BalanceDirection.ALAYH -> AlayhRedText
        BalanceDirection.BALANCED -> DeepPetrol
    }
    val netBg = when (summary.direction) {
        BalanceDirection.LAHU -> LahuGreenBg
        BalanceDirection.ALAYH -> AlayhRedBg
        BalanceDirection.BALANCED -> PetrolTint
    }

    LedgerCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CurrencyBadge(code = summary.code, selected = true)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = summary.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                    Text(
                        text = "${summary.peopleCount} حساب • ${summary.transactionsCount} عملية",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = netBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (summary.direction == BalanceDirection.BALANCED) {
                            "متوازن"
                        } else {
                            "${summary.direction.labelAr} ${MoneyFormatter.formatAmount(summary.netAbsolute, summary.decimalPlaces)}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = netColor
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = BorderLight)
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "إجمالي له (مستحق لهم)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = MoneyFormatter.formatIsolatedAmountWithCode(
                        summary.totalLahu,
                        summary.decimalPlaces,
                        summary.code
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = LahuGreenText
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "إجمالي عليه (مستحق لي)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = MoneyFormatter.formatIsolatedAmountWithCode(
                        summary.totalAlayh,
                        summary.decimalPlaces,
                        summary.code
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AlayhRedText
                )
            }
        }
    }
}

@Composable
fun PersonCard(
    account: PersonAccountSummary,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false
) {
    var expanded by remember(account.person.id) { mutableStateOf(false) }
    val initialChar = account.person.name.trim().firstOrNull()?.toString() ?: "؟"
    val borderColor = if (isSelected) DeepPetrol else BorderLight
    val containerColor = if (isSelected) PetrolTint.copy(alpha = 0.45f) else NeutralSurface

    LedgerCard(
        modifier = modifier.testTag("person_card_${account.person.id}"),
        onClick = onOpenAccount,
        containerColor = containerColor,
        borderColor = borderColor,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (account.person.isArchived) BorderLight else PetrolTint),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialChar,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DeepPetrol
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = account.person.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (account.person.isArchived) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StatusWarningBg
                        ) {
                            Text(
                                text = "مؤرشف",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusWarning
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                val defaultCode = account.defaultCurrency?.code ?: account.person.defaultCurrencyId
                val subtitle = if (account.balances.isEmpty()) {
                    "لا توجد عمليات • الافتراضية: $defaultCode"
                } else {
                    "${account.balances.size} عملة • ${account.totalTransactionsCount} عملية"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }

            if (account.balances.isNotEmpty()) {
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("expand_person_${account.person.id}")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "طي العملات" else "عرض تفاصيل العملات",
                        tint = SecondaryText
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = SecondaryText
                )
            }
        }

        if (account.balances.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val previewBalances = if (expanded) account.balances else account.balances.take(2)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                previewBalances.forEach { bal ->
                    PersonCurrencyRow(balance = bal, showDetails = expanded)
                }
            }
            if (!expanded && account.balances.size > 2) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "+ ${account.balances.size - 2} عملات أخرى (اضغط للتوسيع)",
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepPetrol,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { expanded = true }
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PersonCurrencyRow(
    balance: CurrencyBalanceSummary,
    showDetails: Boolean
) {
    val color = when (balance.direction) {
        BalanceDirection.LAHU -> LahuGreenText
        BalanceDirection.ALAYH -> AlayhRedText
        BalanceDirection.BALANCED -> DeepPetrol
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CurrencyBadge(code = balance.code)
                Spacer(Modifier.width(8.dp))
                StatusBadge(direction = balance.direction)
            }
            Text(
                text = if (balance.direction == BalanceDirection.BALANCED) {
                    "0 ${balance.code}"
                } else {
                    MoneyFormatter.formatIsolatedAmountWithCode(
                        balance.netAbsolute,
                        balance.decimalPlaces,
                        balance.code
                    )
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }

        AnimatedVisibility(
            visible = showDetails,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "له: ${MoneyFormatter.formatAmount(balance.totalLahu, balance.decimalPlaces)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LahuGreenText,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "عليه: ${MoneyFormatter.formatAmount(balance.totalAlayh, balance.decimalPlaces)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AlayhRedText,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun TransactionCard(
    transaction: TransactionEntity,
    attachmentCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    personName: String? = null
) {
    val amountColor = when (transaction.type) {
        TransactionType.LAHU -> LahuGreenText
        TransactionType.ALAYH -> AlayhRedText
    }
    LedgerCard(
        modifier = modifier.testTag("transaction_card_${transaction.id}"),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                TransactionTypeBadge(type = transaction.type)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (!personName.isNullOrBlank()) {
                        Text(
                            text = personName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = transaction.note.ifBlank { "بدون بيان" },
                        style = if (personName.isNullOrBlank()) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                        fontWeight = if (personName.isNullOrBlank()) FontWeight.Medium else FontWeight.Normal,
                        color = if (transaction.note.isBlank()) SecondaryText else PrimaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = MoneyFormatter.formatIsolatedAmountWithCode(
                        transaction.amountExact,
                        transaction.currencyDecimalPlacesSnapshot,
                        transaction.currencyCodeSnapshot
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (attachmentCount > 0) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = "عدد المرفقات $attachmentCount",
                            tint = DeepPetrol,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$attachmentCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepPetrol
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = MoneyFormatter.formatDate(transaction.transactionDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            }
        }
    }
}

@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "search_field"
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        placeholder = {
            Text(text = placeholder, style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
        },
        leadingIcon = {
            Icon(Icons.Outlined.Search, contentDescription = "بحث", tint = SecondaryText)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = "مسح البحث", tint = SecondaryText)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = NeutralSurface,
            unfocusedContainerColor = NeutralSurface,
            focusedBorderColor = DeepPetrol,
            unfocusedBorderColor = BorderLight,
            focusedTextColor = PrimaryText,
            unfocusedTextColor = PrimaryText
        )
    )
}

@Composable
fun LedgerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isError: Boolean = false,
    errorText: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder, color = SecondaryText) }
            } else null,
            isError = isError,
            singleLine = singleLine,
            maxLines = maxLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NeutralSurface,
                unfocusedContainerColor = NeutralSurface,
                focusedBorderColor = DeepPetrol,
                unfocusedBorderColor = BorderLight,
                errorBorderColor = StatusError,
                focusedTextColor = PrimaryText,
                unfocusedTextColor = PrimaryText
            )
        )
        if (isError && !errorText.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = StatusError
            )
        }
    }
}

@Composable
fun AmountInputField(
    value: String,
    onValueChange: (String) -> Unit,
    currencyCode: String,
    decimalPlaces: Int,
    isError: Boolean,
    errorText: String?,
    modifier: Modifier = Modifier,
    testTag: String = "amount_input"
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text("المبلغ ($currencyCode)") },
            placeholder = {
                val hint = if (decimalPlaces == 0) "0" else "0.${"0".repeat(decimalPlaces)}"
                Text(hint, style = MaterialTheme.typography.headlineMedium, color = DisabledColor)
            },
            trailingIcon = {
                CurrencyBadge(code = currencyCode, selected = true, modifier = Modifier.padding(end = 8.dp))
            },
            textStyle = MaterialTheme.typography.displaySmall.copy(color = PrimaryText),
            isError = isError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (decimalPlaces == 0) KeyboardType.Number else KeyboardType.Decimal
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NeutralSurface,
                unfocusedContainerColor = NeutralSurface,
                focusedBorderColor = DeepPetrol,
                unfocusedBorderColor = BorderLight,
                errorBorderColor = StatusError
            )
        )
        if (isError && !errorText.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = StatusError
            )
        } else {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (decimalPlaces == 0) {
                    "عملة بدون كسور عشرية"
                } else {
                    "دقة العملة: حتى $decimalPlaces منازل عشرية"
                },
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    selectedDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    label: String = "التاريخ",
    modifier: Modifier = Modifier,
    testTag: String = "date_picker_field"
) {
    var showDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { showDialog = true }
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = NeutralSurface,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = MoneyFormatter.formatDate(selectedDateMillis),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = PrimaryText
                )
            }
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = "تغيير التاريخ",
                tint = DeepPetrol
            )
        }
    }

    if (showDialog) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let(onDateSelected)
                        showDialog = false
                    }
                ) {
                    Text("تأكيد")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("إلغاء")
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun CurrencyChip(
    currency: CurrencyEntity,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 40.dp),
        label = {
            Text(
                text = "${currency.code} • ${currency.name}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else null,
        shape = RoundedCornerShape(10.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = PetrolTint,
            selectedLabelColor = DeepPetrol,
            selectedLeadingIconColor = DeepPetrol,
            containerColor = NeutralSurface,
            labelColor = PrimaryText
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = BorderLight,
            selectedBorderColor = DeepPetrol
        )
    )
}

@Composable
fun AttachmentItemCard(
    attachment: AttachmentEntity,
    onPreview: () -> Unit,
    onDownload: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isPdf = attachment.mimeType.equals("application/pdf", ignoreCase = true)
    LedgerCard(
        modifier = modifier,
        onClick = onPreview,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isPdf) AlayhRedBg else PetrolTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Image,
                    contentDescription = null,
                    tint = if (isPdf) AlayhRedText else DeepPetrol
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachment.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (isPdf) "مستند PDF" else "صورة"} • ${MoneyFormatter.formatFileSize(attachment.fileSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
            IconButton(
                onClick = onPreview,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = "معاينة المرفق",
                    tint = DeepPetrol
                )
            }
            if (onDownload != null) {
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = "حفظ المرفق",
                        tint = SecondaryTeal
                    )
                }
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "حذف المرفق",
                        tint = StatusError
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
    dismissText: String = "إلغاء",
    extraActionText: String? = null,
    onExtraAction: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeutralSurface,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PrimaryText
                )
                if (extraActionText != null && onExtraAction != null) {
                    SecondaryButton(
                        text = extraActionText,
                        onClick = onExtraAction,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) StatusError else DeepPetrol,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("dialog_confirm_button")
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissText, color = SecondaryText)
            }
        }
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    LedgerCard(
        modifier = modifier,
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(PetrolTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DeepPetrol,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryText
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText
            )
            if (actionText != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = actionText,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier, label: String = "جاري تحميل البيانات...") {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = DeepPetrol)
            Spacer(Modifier.height(12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
        }
    }
}
