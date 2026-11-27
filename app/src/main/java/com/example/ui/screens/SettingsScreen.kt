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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.MoneyFormatter
import com.example.ui.LedgerUiState
import com.example.ui.components.LedgerCard
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.PetrolTint
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText

@Composable
fun SettingsScreen(
    state: LedgerUiState,
    onOpenCurrencyManagement: () -> Unit,
    onOpenBackupSettings: () -> Unit,
    onOpenRestoreBackup: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenAuditHistory: () -> Unit,
    onToggleIncludeArchivedGlobal: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth()) {
                Text(
                    text = "الإعدادات",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "إدارة العملات، النسخ الاحتياطي، الأرشيف، وسجل التغييرات",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
            }
        }

        item {
            SettingsNavItem(
                icon = Icons.Outlined.CurrencyExchange,
                title = "إدارة العملات",
                subtitle = "${state.activeCurrencies.size} عملة مفعّلة من أصل ${state.currencies.size}",
                onClick = onOpenCurrencyManagement,
                testTag = "settings_currencies_item",
                modifier = Modifier.widthIn(max = 840.dp)
            )
        }

        item {
            SettingsNavItem(
                icon = Icons.Outlined.Backup,
                title = "النسخ الاحتياطي التلقائي واليدوي",
                subtitle = "النسخ المحفوظة: ${state.backups.size} • آخر فحص يومي: ${state.userSettings.lastAutoBackupDateKey ?: "غير مسجل"}",
                onClick = onOpenBackupSettings,
                testTag = "settings_backup_item",
                modifier = Modifier.widthIn(max = 840.dp)
            )
        }

        item {
            SettingsNavItem(
                icon = Icons.Outlined.Restore,
                title = "استعادة نسخة احتياطية",
                subtitle = "استيراد ملف ZIP والتحقق من سلامة البيانات والمرفقات",
                onClick = onOpenRestoreBackup,
                testTag = "settings_restore_item",
                modifier = Modifier.widthIn(max = 840.dp)
            )
        }

        item {
            SettingsNavItem(
                icon = Icons.Outlined.Archive,
                title = "الأرشيف",
                subtitle = "الأشخاص المؤرشفون: ${state.archivedPersonAccounts.size}",
                onClick = onOpenArchive,
                testTag = "settings_archive_item",
                modifier = Modifier.widthIn(max = 840.dp)
            )
        }

        item {
            SettingsNavItem(
                icon = Icons.Outlined.History,
                title = "سجل التغييرات العام",
                subtitle = "سجل كامل للإنشاء والتعديل والحذف (${state.auditLogs.size} سجل)",
                onClick = onOpenAuditHistory,
                testTag = "settings_audit_item",
                modifier = Modifier.widthIn(max = 840.dp)
            )
        }

        item {
            LedgerCard(modifier = Modifier.widthIn(max = 840.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تضمين المؤرشفين في الملخص العام",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "الأرشفة لا تعني زوال الدين؛ لذا تبقى أرصدة المؤرشفين ضمن ملخص الرئيسية افتراضياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = state.userSettings.includeArchivedInGlobalSummary,
                        onCheckedChange = onToggleIncludeArchivedGlobal,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DeepPetrol
                        )
                    )
                }
            }
        }

        item {
            LedgerCard(
                modifier = Modifier.widthIn(max = 840.dp),
                containerColor = PetrolTint
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = DeepPetrol)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "خصوصية وتخزين محلي كامل",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepPetrol
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "جميع الحسابات والعمليات والمرفقات تُخزن محلياً على جهازك فقط دون إرسال أي بيانات إلى الإنترنت أو السحابة. حجم المرفقات المحلية: ${MoneyFormatter.formatFileSize(state.attachmentsTotalBytes)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryText
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsNavItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    LedgerCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = DeepPetrol)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = null,
                tint = SecondaryText
            )
        }
    }
}
