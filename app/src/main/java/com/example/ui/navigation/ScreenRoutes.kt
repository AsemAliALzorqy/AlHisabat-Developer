package com.example.ui.navigation

object ScreenRoutes {
    const val DASHBOARD = "dashboard"
    const val PEOPLE = "people"
    const val SETTINGS = "settings"

    const val ADD_PERSON = "add_person"
    const val EDIT_PERSON = "edit_person/{personId}"
    const val PERSON_DETAILS = "person_details/{personId}"
    const val ADD_TRANSACTION = "add_transaction?personId={personId}&presetType={presetType}"
    const val EDIT_TRANSACTION = "edit_transaction/{transactionId}"
    const val TRANSACTION_DETAILS = "transaction_details/{transactionId}"
    const val AUDIT_HISTORY = "audit_history?personId={personId}&transactionId={transactionId}"
    const val ARCHIVE = "archive"
    const val CURRENCY_MANAGEMENT = "currency_management"
    const val BACKUP_SETTINGS = "backup_settings"
    const val RESTORE_BACKUP = "restore_backup?backupId={backupId}"

    fun editPerson(personId: String) = "edit_person/$personId"
    fun personDetails(personId: String) = "person_details/$personId"
    fun addTransaction(personId: String? = null, presetType: String? = null): String {
        val params = buildList {
            if (!personId.isNullOrBlank()) add("personId=$personId")
            if (!presetType.isNullOrBlank()) add("presetType=$presetType")
        }
        return if (params.isEmpty()) "add_transaction" else "add_transaction?${params.joinToString("&")}"
    }

    fun editTransaction(transactionId: String) = "edit_transaction/$transactionId"
    fun transactionDetails(transactionId: String) = "transaction_details/$transactionId"
    fun auditHistory(personId: String? = null, transactionId: String? = null): String {
        val params = buildList {
            if (!personId.isNullOrBlank()) add("personId=$personId")
            if (!transactionId.isNullOrBlank()) add("transactionId=$transactionId")
        }
        return if (params.isEmpty()) "audit_history" else "audit_history?${params.joinToString("&")}"
    }

    fun restoreBackup(backupId: String? = null): String {
        return if (backupId.isNullOrBlank()) "restore_backup" else "restore_backup?backupId=$backupId"
    }
}
