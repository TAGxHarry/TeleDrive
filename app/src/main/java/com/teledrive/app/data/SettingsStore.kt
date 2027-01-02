package com.teledrive.app.data

import android.content.Context
import com.teledrive.app.model.AppSettings

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("teledrive_prefs", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val rawApiId = prefs.getString("custom_api_id", "") ?: ""
        val rawApiHash = prefs.getString("custom_api_hash", "") ?: ""
        val rawOta = prefs.getString("ota_repo_or_url", "") ?: ""
        val rawTreeUri = prefs.getString("download_tree_uri", "") ?: ""

        val apiId = CryptoVault.decryptString(rawApiId)
        val apiHash = CryptoVault.decryptString(rawApiHash)
        val ota = CryptoVault.decryptString(rawOta)
        val treeUri = CryptoVault.decryptString(rawTreeUri)

        // Transparently migrate any legacy plaintext secrets to Android Keystore AES-256-GCM
        val needsMigration = (rawApiId.isNotEmpty() && !rawApiId.startsWith("enc:v1:")) ||
            (rawApiHash.isNotEmpty() && !rawApiHash.startsWith("enc:v1:"))
        if (needsMigration) {
            prefs.edit()
                .putString("custom_api_id", CryptoVault.encryptString(apiId))
                .putString("custom_api_hash", CryptoVault.encryptString(apiHash))
                .apply()
        }

        return AppSettings(
            darkMode = prefs.getBoolean("dark_mode", true),
            onlyApkUploads = prefs.getBoolean("only_apk_uploads", true),
            markerTag = prefs.getString("marker_tag", "#TeleDrive") ?: "#TeleDrive",
            originalQuality = prefs.getBoolean("original_quality", true),
            customApiId = apiId,
            customApiHash = apiHash,
            otaRepoOrUrl = ota,
            themePresetId = prefs.getString("theme_preset_id", "amethyst") ?: "amethyst",
            dataSaver = prefs.getBoolean("data_saver", false),
            downloadTreeUri = treeUri,
            downloadFolderLabel = prefs.getString("download_folder_label", "Downloads/TeleDrive") ?: "Downloads/TeleDrive",
            backupEnabled = prefs.getBoolean("backup_enabled", false),
            backupChatId = prefs.getLong("backup_chat_id", 0L),
            backupNetworkMode = prefs.getString("backup_network_mode", "WIFI") ?: "WIFI",
            backupFolders = prefs.getStringSet("backup_folders", emptySet()) ?: emptySet(),
            backupAllFolders = prefs.getStringSet("backup_all_folders", emptySet()) ?: emptySet(),
            backupStartedAtSec = prefs.getLong("backup_started_at_sec", 0L)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean("dark_mode", settings.darkMode)
            .putBoolean("only_apk_uploads", settings.onlyApkUploads)
            .putString("marker_tag", settings.markerTag.ifBlank { "#TeleDrive" })
            .putBoolean("original_quality", settings.originalQuality)
            .putString("custom_api_id", CryptoVault.encryptString(settings.customApiId.trim()))
            .putString("custom_api_hash", CryptoVault.encryptString(settings.customApiHash.trim()))
            .putString("ota_repo_or_url", CryptoVault.encryptString(settings.otaRepoOrUrl.trim()))
            .putString("theme_preset_id", settings.themePresetId)
            .putBoolean("data_saver", settings.dataSaver)
            .putString("download_tree_uri", CryptoVault.encryptString(settings.downloadTreeUri))
            .putString("download_folder_label", settings.downloadFolderLabel.ifBlank { "Downloads/TeleDrive" })
            .putBoolean("backup_enabled", settings.backupEnabled)
            .putLong("backup_chat_id", settings.backupChatId)
            .putString("backup_network_mode", settings.backupNetworkMode)
            .putStringSet("backup_folders", settings.backupFolders)
            .putStringSet("backup_all_folders", settings.backupAllFolders)
            .putLong("backup_started_at_sec", settings.backupStartedAtSec)
            .apply()
    }
}
