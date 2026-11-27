package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Save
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CurrencyEntity
import com.example.data.local.entity.PersonEntity
import com.example.ui.components.CurrencyChip
import com.example.ui.components.LedgerCard
import com.example.ui.components.LedgerTextField
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditPersonScreen(
    existingPerson: PersonEntity?,
    activeCurrencies: List<CurrencyEntity>,
    allCurrencies: List<CurrencyEntity>,
    onSave: (name: String, defaultCurrencyId: String, notes: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectableCurrencies = remember(activeCurrencies, allCurrencies, existingPerson) {
        val list = activeCurrencies.toMutableList()
        if (existingPerson != null && list.none { it.id == existingPerson.defaultCurrencyId }) {
            allCurrencies.find { it.id == existingPerson.defaultCurrencyId }?.let { list.add(0, it) }
        }
        list
    }

    var name by remember(existingPerson?.id) { mutableStateOf(existingPerson?.name ?: "") }
    var notes by remember(existingPerson?.id) { mutableStateOf(existingPerson?.notes ?: "") }
    var selectedCurrencyId by remember(existingPerson?.id, selectableCurrencies) {
        mutableStateOf(
            existingPerson?.defaultCurrencyId
                ?: selectableCurrencies.firstOrNull()?.id
                ?: "SAR"
        )
    }
    var nameError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = NeutralBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingPerson == null) "إضافة شخص جديد" else "تعديل بيانات الشخص",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LedgerCard(
                modifier = Modifier.widthIn(max = 640.dp),
                contentPadding = PaddingValues(18.dp)
            ) {
                LedgerTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = null
                    },
                    label = "اسم الشخص",
                    placeholder = "مثال: محمد أحمد",
                    isError = nameError != null,
                    errorText = nameError,
                    testTag = "person_name_input"
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "العملة الافتراضية",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (existingPerson == null) {
                        "تُختار تلقائياً عند تسجيل عملية جديدة، ويمكنك اختيار عملة أخرى في أي عملية."
                    } else {
                        "تغيير العملة الافتراضية لا يغيّر عملات العمليات المسجلة سابقاً."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectableCurrencies.forEach { currency ->
                        CurrencyChip(
                            currency = currency,
                            selected = currency.id == selectedCurrencyId,
                            onClick = { selectedCurrencyId = currency.id },
                            modifier = Modifier.testTag("person_currency_chip_${currency.code}")
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                LedgerTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "ملاحظات اختيارية",
                    placeholder = "ملاحظة مختصرة للتعريف بالحساب (اختياري)",
                    singleLine = false,
                    maxLines = 3,
                    testTag = "person_notes_input"
                )

                Spacer(Modifier.height(24.dp))

                PrimaryButton(
                    text = if (existingPerson == null) "حفظ الشخص" else "حفظ التعديلات",
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) {
                            nameError = "يرجى إدخال اسم الشخص"
                        } else {
                            onSave(trimmed, selectedCurrencyId, notes.trim())
                        }
                    },
                    icon = Icons.Outlined.Save,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "save_person_button"
                )
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}
