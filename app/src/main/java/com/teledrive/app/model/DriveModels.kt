package com.teledrive.app.model

enum class FileType { PHOTO, VIDEO, DOC }

enum class DriveLayout { LIST, GRID }

enum class AuthStep { LOADING, API_SETUP, PHONE, OTP, PASSWORD, READY }

enum class TransferStatus { QUEUED, ACTIVE, PAUSED, DONE, CANCELLED, FAILED }

data class UserProfile(
    val id: Long = 0L,
    val fullName: String = "TeleDrive User",
    val username: String = "",
    val phone: String = ""
)

data class DriveSpace(
    val id: Long,
    val title: String,
    val isSavedMessages: Boolean = false
)

data class DriveFile(
    val messageId: Long,
    val chatId: Long,
    val fileId: Int,
    val thumbFileId: Int? = null,
    val name: String,
    val description: String,
    val type: FileType,
    val sizeBytes: Long,
    val dateSeconds: Long,
    val localPath: String? = null,
    val thumbPath: String? = null,
    val isApkUpload: Boolean = true,
    val isStarred: Boolean = false
)

data class TransferItem(
    val id: String,
    val fileId: Int,
    val name: String,
    val isUpload: Boolean,
    val totalBytes: Long,
    val transferredBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val status: TransferStatus = TransferStatus.ACTIVE,
    val chatId: Long = 0L,
    val messageId: Long = 0L
)

data class PendingUpload(
    val id: String,
    val uri: android.net.Uri,
    val name: String,
    val sizeBytes: Long,
    val type: FileType
)

data class AppSettings(
    val darkMode: Boolean = true,
    val onlyApkUploads: Boolean = true,
    val markerTag: String = "#TeleDrive",
    val originalQuality: Boolean = true,
    val customApiId: String = "",
    val customApiHash: String = "",
    val otaRepoOrUrl: String = "https://raw.githubusercontent.com/TAGxHarry/TeleDrive/main/version.json",
    val themePresetId: String = "amethyst",
    val dataSaver: Boolean = false,
    val downloadTreeUri: String = "",
    val downloadFolderLabel: String = "Downloads/TeleDrive",
    val backupEnabled: Boolean = false,
    val backupChatId: Long = 0L,
    val backupNetworkMode: String = "WIFI",
    val backupFolders: Set<String> = emptySet(),
    val backupAllFolders: Set<String> = emptySet(),
    val backupStartedAtSec: Long = 0L
)
