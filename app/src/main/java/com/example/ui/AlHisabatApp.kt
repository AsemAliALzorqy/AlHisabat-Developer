package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.TransactionType
import com.example.ui.navigation.ScreenRoutes
import com.example.ui.screens.AddEditPersonScreen
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.AuditHistoryScreen
import com.example.ui.screens.BackupSettingsScreen
import com.example.ui.screens.CurrencyManagementScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.PersonDetailsScreen
import com.example.ui.screens.RestoreBackupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionDetailsScreen
import com.example.ui.theme.AlHisabatTheme
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PetrolTint
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = ScreenRoutes.DASHBOARD,
        label = "الرئيسية",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_dashboard"
    ),
    TopLevelDestination(
        route = ScreenRoutes.PEOPLE,
        label = "الأشخاص",
        selectedIcon = Icons.Filled.People,
        unselectedIcon = Icons.Outlined.PeopleOutline,
        testTag = "nav_people"
    ),
    TopLevelDestination(
        route = ScreenRoutes.SETTINGS,
        label = "الإعدادات",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun AlHisabatApp(
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val restoreSessionState by viewModel.restoreState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    var snackbarJob by remember { mutableStateOf<Job?>(null) }
    var lastSnackbarIsError by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.checkDailyAutoBackup()
    }

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { event ->
            snackbarJob?.cancel()
            snackbarHostState.currentSnackbarData?.dismiss()
            lastSnackbarIsError = event.isError
            snackbarJob = snackbarScope.launch {
                snackbarHostState.showSnackbar(
                    message = event.message,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    // Enforce true RTL across the entire application regardless of device locale
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlHisabatTheme {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            val showPrimaryNav = currentRoute in topLevelDestinations.map { it.route }

            LaunchedEffect(currentRoute) {
                if (currentRoute == ScreenRoutes.ADD_PERSON ||
                    currentRoute == ScreenRoutes.EDIT_PERSON ||
                    currentRoute == ScreenRoutes.ADD_TRANSACTION ||
                    currentRoute == ScreenRoutes.EDIT_TRANSACTION
                ) {
                    snackbarJob?.cancel()
                    snackbarHostState.currentSnackbarData?.dismiss()
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = NeutralBackground,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = if (lastSnackbarIsError) StatusError else StatusSuccess,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    },
                    bottomBar = {
                        if (showPrimaryNav && !useNavRail) {
                            NavigationBar(
                                containerColor = NeutralSurface,
                                tonalElevation = 0.dp
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = DeepPetrol,
                                            selectedTextColor = DeepPetrol,
                                            indicatorColor = PetrolTint,
                                            unselectedIconColor = SecondaryText,
                                            unselectedTextColor = SecondaryText
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // On tablet/desktop in RTL, start edge is the right side
                        if (showPrimaryNav && useNavRail) {
                            NavigationRail(
                                containerColor = NeutralSurface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = DeepPetrol,
                                            selectedTextColor = DeepPetrol,
                                            indicatorColor = PetrolTint,
                                            unselectedIconColor = SecondaryText,
                                            unselectedTextColor = SecondaryText
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                            VerticalDivider(color = BorderLight)
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ScreenRoutes.DASHBOARD,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            // 1. Dashboard
                            composable(ScreenRoutes.DASHBOARD) {
                                DashboardScreen(
                                    state = uiState,
                                    onAddPerson = { navController.navigate(ScreenRoutes.ADD_PERSON) },
                                    onQuickAddTransaction = {
                                        navController.navigate(ScreenRoutes.addTransaction())
                                    },
                                    onOpenPerson = { personId ->
                                        navController.navigate(ScreenRoutes.personDetails(personId))
                                    },
                                    onOpenAllPeople = {
                                        navController.navigate(ScreenRoutes.PEOPLE) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }

                            // 2. People
                            composable(ScreenRoutes.PEOPLE) {
                                PeopleScreen(
                                    state = uiState,
                                    onAddPerson = { navController.navigate(ScreenRoutes.ADD_PERSON) },
                                    onOpenPerson = { personId ->
                                        navController.navigate(ScreenRoutes.personDetails(personId))
                                    },
                                    onOpenArchive = { navController.navigate(ScreenRoutes.ARCHIVE) },
                                    onEditPerson = { personId ->
                                        navController.navigate(ScreenRoutes.editPerson(personId))
                                    },
                                    onAddTransaction = { personId, presetType ->
                                        navController.navigate(
                                            ScreenRoutes.addTransaction(personId, presetType?.name)
                                        )
                                    },
                                    onOpenTransaction = { txId ->
                                        navController.navigate(ScreenRoutes.transactionDetails(txId))
                                    },
                                    onOpenAuditHistory = { personId ->
                                        navController.navigate(ScreenRoutes.auditHistory(personId = personId))
                                    },
                                    onArchivePerson = { personId ->
                                        viewModel.setPersonArchived(personId, archived = true)
                                    },
                                    onPermanentDeletePerson = { personId ->
                                        viewModel.permanentlyDeletePerson(personId) {}
                                    },
                                    onCreateSafetyBackup = { viewModel.createManualBackup() }
                                )
                            }

                            // 3a. Add Person
                            composable(ScreenRoutes.ADD_PERSON) {
                                AddEditPersonScreen(
                                    existingPerson = null,
                                    activeCurrencies = uiState.activeCurrencies,
                                    allCurrencies = uiState.currencies,
                                    onSave = { name, defaultCurrencyId, notes ->
                                        viewModel.savePerson(null, name, defaultCurrencyId, notes) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            // 3b. Edit Person
                            composable(
                                route = ScreenRoutes.EDIT_PERSON,
                                arguments = listOf(navArgument("personId") { type = NavType.StringType })
                            ) { entry ->
                                val personId = entry.arguments?.getString("personId") ?: return@composable
                                val existing = uiState.people.find { it.id == personId }
                                AddEditPersonScreen(
                                    existingPerson = existing,
                                    activeCurrencies = uiState.activeCurrencies,
                                    allCurrencies = uiState.currencies,
                                    onSave = { name, defaultCurrencyId, notes ->
                                        viewModel.savePerson(personId, name, defaultCurrencyId, notes) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            // 4. Person Details
                            composable(
                                route = ScreenRoutes.PERSON_DETAILS,
                                arguments = listOf(navArgument("personId") { type = NavType.StringType })
                            ) { entry ->
                                val personId = entry.arguments?.getString("personId") ?: return@composable
                                val person = uiState.people.find { it.id == personId }
                                PersonDetailsScreen(
                                    personId = personId,
                                    state = uiState,
                                    onBack = { navController.popBackStack() },
                                    onEditPerson = {
                                        navController.navigate(ScreenRoutes.editPerson(personId))
                                    },
                                    onAddTransaction = { type ->
                                        navController.navigate(
                                            ScreenRoutes.addTransaction(personId, type?.name)
                                        )
                                    },
                                    onOpenTransaction = { txId ->
                                        navController.navigate(ScreenRoutes.transactionDetails(txId))
                                    },
                                    onOpenAuditHistory = {
                                        navController.navigate(ScreenRoutes.auditHistory(personId = personId))
                                    },
                                    onArchiveOrRestore = {
                                        val isCurrentlyArchived = person?.isArchived ?: false
                                        viewModel.setPersonArchived(personId, !isCurrentlyArchived) {
                                            if (!isCurrentlyArchived) {
                                                navController.popBackStack()
                                            }
                                        }
                                    },
                                    onPermanentDelete = {
                                        viewModel.permanentlyDeletePerson(personId) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onCreateSafetyBackup = { viewModel.createManualBackup() }
                                )
                            }

                            // 5a. Add Transaction
                            composable(
                                route = ScreenRoutes.ADD_TRANSACTION,
                                arguments = listOf(
                                    navArgument("personId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("presetType") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val personId = entry.arguments?.getString("personId")
                                val presetTypeStr = entry.arguments?.getString("presetType")
                                val presetType = presetTypeStr?.let {
                                    try { TransactionType.valueOf(it) } catch (_: Exception) { null }
                                }
                                AddEditTransactionScreen(
                                    existingTransaction = null,
                                    existingAttachments = emptyList(),
                                    people = uiState.people,
                                    activeCurrencies = uiState.activeCurrencies,
                                    allCurrencies = uiState.currencies,
                                    initialPersonId = personId,
                                    initialType = presetType,
                                    attachmentStorage = viewModel.repository.attachmentStorage,
                                    onSave = { pId, type, amount, currencyId, txDate, note, newUris, removedIds ->
                                        viewModel.saveTransaction(
                                            existingTransactionId = null,
                                            personId = pId,
                                            type = type,
                                            amount = amount,
                                            currencyId = currencyId,
                                            transactionDate = txDate,
                                            note = note,
                                            newAttachmentUris = newUris,
                                            removedAttachmentIds = removedIds
                                        ) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            // 5b. Edit Transaction
                            composable(
                                route = ScreenRoutes.EDIT_TRANSACTION,
                                arguments = listOf(navArgument("transactionId") { type = NavType.StringType })
                            ) { entry ->
                                val txId = entry.arguments?.getString("transactionId") ?: return@composable
                                val tx = uiState.transactions.find { it.id == txId }
                                val existingAttachments = uiState.attachments.filter { it.transactionId == txId }
                                AddEditTransactionScreen(
                                    existingTransaction = tx,
                                    existingAttachments = existingAttachments,
                                    people = uiState.people,
                                    activeCurrencies = uiState.activeCurrencies,
                                    allCurrencies = uiState.currencies,
                                    initialPersonId = tx?.personId,
                                    initialType = tx?.type,
                                    attachmentStorage = viewModel.repository.attachmentStorage,
                                    onSave = { pId, type, amount, currencyId, txDate, note, newUris, removedIds ->
                                        viewModel.saveTransaction(
                                            existingTransactionId = txId,
                                            personId = pId,
                                            type = type,
                                            amount = amount,
                                            currencyId = currencyId,
                                            transactionDate = txDate,
                                            note = note,
                                            newAttachmentUris = newUris,
                                            removedAttachmentIds = removedIds
                                        ) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            // 6. Transaction Details
                            composable(
                                route = ScreenRoutes.TRANSACTION_DETAILS,
                                arguments = listOf(navArgument("transactionId") { type = NavType.StringType })
                            ) { entry ->
                                val txId = entry.arguments?.getString("transactionId") ?: return@composable
                                TransactionDetailsScreen(
                                    transactionId = txId,
                                    state = uiState,
                                    attachmentStorage = viewModel.repository.attachmentStorage,
                                    onBack = { navController.popBackStack() },
                                    onEdit = { navController.navigate(ScreenRoutes.editTransaction(txId)) },
                                    onDelete = {
                                        viewModel.deleteTransaction(txId) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onOpenAuditHistory = {
                                        navController.navigate(ScreenRoutes.auditHistory(transactionId = txId))
                                    },
                                    onAddAttachment = { personId, uri ->
                                        viewModel.addAttachmentToTransaction(txId, personId, uri)
                                    },
                                    onRemoveAttachment = { att ->
                                        viewModel.removeAttachment(att)
                                    },
                                    onExportAttachment = { att, uri ->
                                        viewModel.exportAttachmentToUri(att, uri)
                                    }
                                )
                            }

                            // 7. Audit History
                            composable(
                                route = ScreenRoutes.AUDIT_HISTORY,
                                arguments = listOf(
                                    navArgument("personId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("transactionId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val personId = entry.arguments?.getString("personId")
                                val txId = entry.arguments?.getString("transactionId")
                                AuditHistoryScreen(
                                    state = uiState,
                                    personIdFilter = personId,
                                    transactionIdFilter = txId,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            // 8. Archive
                            composable(ScreenRoutes.ARCHIVE) {
                                ArchiveScreen(
                                    state = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenPerson = { personId ->
                                        navController.navigate(ScreenRoutes.personDetails(personId))
                                    },
                                    onRestorePerson = { personId ->
                                        viewModel.setPersonArchived(personId, archived = false)
                                    },
                                    onPermanentDeletePerson = { personId ->
                                        viewModel.permanentlyDeletePerson(personId) {}
                                    },
                                    onCreateSafetyBackup = { viewModel.createManualBackup() }
                                )
                            }

                            // 9. Currency Management
                            composable(ScreenRoutes.CURRENCY_MANAGEMENT) {
                                CurrencyManagementScreen(
                                    state = uiState,
                                    onBack = { navController.popBackStack() },
                                    onAddCurrency = { code, name, symbol, decimals ->
                                        viewModel.addCustomCurrency(code, name, symbol, decimals)
                                    },
                                    onUpdateCurrency = { id, name, symbol, decimals, active ->
                                        viewModel.updateCurrency(id, name, symbol, decimals, active)
                                    },
                                    onToggleActive = { id, active ->
                                        viewModel.toggleCurrencyActive(id, active)
                                    }
                                )
                            }

                            // 10. Backup Settings
                            composable(ScreenRoutes.BACKUP_SETTINGS) {
                                BackupSettingsScreen(
                                    state = uiState,
                                    onBack = { navController.popBackStack() },
                                    onCreateManualBackup = { viewModel.createManualBackup() },
                                    onExportBackup = { backup, uri ->
                                        viewModel.exportBackupToUri(backup, uri)
                                    },
                                    onOpenRestoreScreen = { backupId ->
                                        navController.navigate(ScreenRoutes.restoreBackup(backupId))
                                    },
                                    onDeleteBackup = { backup ->
                                        viewModel.deleteBackup(backup)
                                    },
                                    onToggleAutoBackup = { enabled ->
                                        viewModel.setAutoBackupEnabled(enabled)
                                    },
                                    onChangeRetention = { count ->
                                        viewModel.setRetentionCount(count)
                                    }
                                )
                            }

                            // 11. Restore Backup
                            composable(
                                route = ScreenRoutes.RESTORE_BACKUP,
                                arguments = listOf(
                                    navArgument("backupId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val backupId = entry.arguments?.getString("backupId")
                                RestoreBackupScreen(
                                    preselectedBackupId = backupId,
                                    restoreState = restoreSessionState,
                                    onInspectLocalBackup = { id ->
                                        viewModel.inspectLocalBackupById(id)
                                    },
                                    onInspectExternalUri = { uri ->
                                        viewModel.inspectBackupFromUri(uri)
                                    },
                                    onConfirmRestore = {
                                        viewModel.confirmAndExecuteRestore {
                                            navController.navigate(ScreenRoutes.DASHBOARD) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    inclusive = true
                                                }
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onClearSession = { viewModel.clearRestoreSession() },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            // 12. General Settings
                            composable(ScreenRoutes.SETTINGS) {
                                SettingsScreen(
                                    state = uiState,
                                    onOpenCurrencyManagement = {
                                        navController.navigate(ScreenRoutes.CURRENCY_MANAGEMENT)
                                    },
                                    onOpenBackupSettings = {
                                        navController.navigate(ScreenRoutes.BACKUP_SETTINGS)
                                    },
                                    onOpenRestoreBackup = {
                                        navController.navigate(ScreenRoutes.restoreBackup())
                                    },
                                    onOpenArchive = {
                                        navController.navigate(ScreenRoutes.ARCHIVE)
                                    },
                                    onOpenAuditHistory = {
                                        navController.navigate(ScreenRoutes.auditHistory())
                                    },
                                    onToggleIncludeArchivedGlobal = { include ->
                                        viewModel.setIncludeArchivedInGlobalSummary(include)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
