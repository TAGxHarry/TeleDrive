package com.teledrive.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.teledrive.app.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue

class TelegramRepository(private val context: Context) {

    companion object {
        const val MAX_UPLOAD_BYTES = 2L * 1024L * 1024L * 1024L // 2 GB limit
        const val SMALL_FILE_THRESHOLD_BYTES = 50L * 1024L * 1024L // 50 MB
        const val DEFAULT_API_ID = 0
        const val DEFAULT_API_HASH = ""

        @Volatile
        private var libsLoaded = false

        @Volatile
        private var INSTANCE: TelegramRepository? = null

        fun getInstance(context: Context): TelegramRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TelegramRepository(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun ensureNativeLibsLoaded() {
            if (libsLoaded) return
            synchronized(this) {
                if (libsLoaded) return
                try { System.loadLibrary("cryptox") } catch (_: Throwable) {}
                try { System.loadLibrary("sslx") } catch (_: Throwable) {}
                System.loadLibrary("tdjni")
                libsLoaded = true
            }
        }
    }

    private data class QueuedUploadTask(
        val transferId: String,
        val uri: Uri,
        val customName: String,
        val sizeBytes: Long,
        val type: FileType,
        val chatId: Long,
        val description: String,
        val markerTag: String,
        val originalQuality: Boolean
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var client: Client? = null

    private val _authStep = MutableStateFlow(AuthStep.LOADING)
    val authStep: StateFlow<AuthStep> = _authStep.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _passwordHint = MutableStateFlow("")
    val passwordHint: StateFlow<String> = _passwordHint.asStateFlow()

    private val _actionError = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val actionError: SharedFlow<String> = _actionError.asSharedFlow()

    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _spaces = MutableStateFlow<List<DriveSpace>>(emptyList())
    val spaces: StateFlow<List<DriveSpace>> = _spaces.asStateFlow()

    private val _transfers = MutableStateFlow<List<TransferItem>>(emptyList())
    val transfers: StateFlow<List<TransferItem>> = _transfers.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _isLoggingOut = MutableStateFlow(false)
    val isLoggingOut: StateFlow<Boolean> = _isLoggingOut.asStateFlow()

    private val _refreshSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val refreshSignal: SharedFlow<Unit> = _refreshSignal.asSharedFlow()

    private val _completedBackupKeys = MutableSharedFlow<String>(extraBufferCapacity = 256)
    val completedBackupKeys: SharedFlow<String> = _completedBackupKeys.asSharedFlow()

    private val _downloadedFilePaths = MutableSharedFlow<Pair<Int, String>>(extraBufferCapacity = 16)
    val downloadedFilePaths: SharedFlow<Pair<Int, String>> = _downloadedFilePaths.asSharedFlow()

    private val _deletedMessages = MutableSharedFlow<Pair<Long, Set<Long>>>(extraBufferCapacity = 32)
    val deletedMessages: SharedFlow<Pair<Long, Set<Long>>> = _deletedMessages.asSharedFlow()

    private val _downloadFolderFiles = MutableStateFlow<Map<String, Uri>>(emptyMap())
    val downloadFolderFiles: StateFlow<Map<String, Uri>> = _downloadFolderFiles.asStateFlow()

    @Volatile private var vaultChatId: Long? = null

    private val fileProgressSpeed = ConcurrentHashMap<Int, Pair<Long, Long>>()
    private val pendingDownloadNames = ConcurrentHashMap<Int, String>()
    private val uploadQueue = ConcurrentLinkedQueue<QueuedUploadTask>()
    private val cancelledTransferIds = ConcurrentHashMap.newKeySet<String>()
    private val pausedTransferIds = ConcurrentHashMap.newKeySet<String>()
    private val activeUploadTaskMap = ConcurrentHashMap<String, QueuedUploadTask>()
    private val pausedUploadTasks = ConcurrentHashMap<String, QueuedUploadTask>()
    private val pausedVaultUploadPayloads = ConcurrentHashMap<String, Triple<Long, File, String>>()
    private val activeUploadTempFiles = ConcurrentHashMap<String, File>()
    private val activeUploadThumbFiles = ConcurrentHashMap<String, File>()
    private val activeThumbDownloads = ConcurrentHashMap.newKeySet<Int>()

    @Volatile private var apiId: Int = DEFAULT_API_ID
    @Volatile private var apiHash: String = DEFAULT_API_HASH
    @Volatile private var tdlibParametersReady = false
    @Volatile private var dataSaverEnabled = false
    @Volatile private var configuredMarkerTag: String = "#TeleDrive"
    @Volatile private var customDownloadTreeUri: String = ""
    @Volatile private var logoutStartedAtMs: Long = 0L
    @Volatile private var isOnline: Boolean = true

    init {
        registerConnectivityObserver()
        scope.launch {
            _transfers
                .map { it.isNotEmpty() }
                .distinctUntilChanged()
                .collect { hasActive ->
                    if (hasActive) {
                        ensureForegroundService()
                    }
                }
        }
    }

    private fun registerConnectivityObserver() {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    isOnline = true
                    client?.send(TdApi.SetNetworkType(TdApi.NetworkTypeWiFi())) {}
                }

                override fun onLost(network: Network) {
                    val activeCaps = cm.getNetworkCapabilities(cm.activeNetwork)
                    val stillOnline = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    isOnline = stillOnline
                    val netType = if (stillOnline) TdApi.NetworkTypeWiFi() else TdApi.NetworkTypeNone()
                    client?.send(TdApi.SetNetworkType(netType)) {}
                }
            })
        } catch (_: Throwable) {}
    }

    fun getTdClient(): Client? = client

    fun setDataSaver(enabled: Boolean) {
        dataSaverEnabled = enabled
    }

    fun setMarkerTag(tag: String) {
        configuredMarkerTag = tag.trim().ifBlank { "#TeleDrive" }
    }

    private fun ensureForegroundService() {
        try {
            val intent = Intent(context, TransferForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Throwable) {}
    }

    fun init(customApiId: String, customApiHash: String) {
        apiId = customApiId.trim().toIntOrNull() ?: DEFAULT_API_ID
        apiHash = customApiHash.trim().ifBlank { DEFAULT_API_HASH }
        if (apiId == 0 || apiHash.isBlank()) {
            _authStep.value = AuthStep.API_SETUP
            return
        }
        if (client == null) {
            createClient()
        }
    }

    private fun createClient() {
        if (apiId == 0 || apiHash.isBlank()) {
            _authStep.value = AuthStep.API_SETUP
            return
        }
        try {
            ensureNativeLibsLoaded()
            try { Client.execute(TdApi.SetLogVerbosityLevel(1)) } catch (_: Throwable) {}
            client = Client.create(
                { obj -> handleUpdate(obj) },
                { err -> reportTdError(err?.message) },
                { err -> reportTdError(err?.message) }
            )
            client?.send(TdApi.SetOption("prefer_ipv6", TdApi.OptionValueBoolean(false))) {}
            val netType = if (isOnline) TdApi.NetworkTypeWiFi() else TdApi.NetworkTypeNone()
            client?.send(TdApi.SetNetworkType(netType)) {}
        } catch (t: Throwable) {
            _authError.value = "TDLib init failed: ${t.message}"
            _authStep.value = AuthStep.API_SETUP
        }
    }

    private fun reportTdError(message: String?) {
        if (message.isNullOrBlank()) return
        if (_authStep.value == AuthStep.READY) {
            _actionError.tryEmit(message)
        } else {
            _authError.value = message
        }
    }

    private fun handleUpdate(obj: TdApi.Object) {
        when (obj.constructor) {
            TdApi.UpdateAuthorizationState.CONSTRUCTOR -> {
                handleAuthState((obj as TdApi.UpdateAuthorizationState).authorizationState)
            }
            TdApi.UpdateFile.CONSTRUCTOR -> {
                handleFileUpdate((obj as TdApi.UpdateFile).file)
            }
            TdApi.UpdateMessageSendSucceeded.CONSTRUCTOR -> {
                val upd = obj as TdApi.UpdateMessageSendSucceeded
                completeUploadByMessage(upd.oldMessageId, upd.message)
            }
            TdApi.UpdateMessageSendFailed.CONSTRUCTOR -> {
                val upd = obj as TdApi.UpdateMessageSendFailed
                failUploadByMessage(upd.oldMessageId, upd.error?.message)
            }
            TdApi.UpdateDeleteMessages.CONSTRUCTOR -> {
                val upd = obj as TdApi.UpdateDeleteMessages
                if (upd.isPermanent && !upd.fromCache && upd.messageIds.isNotEmpty()) {
                    _deletedMessages.tryEmit(upd.chatId to upd.messageIds.toHashSet())
                }
            }
            TdApi.UpdateNewMessage.CONSTRUCTOR -> {
                val upd = obj as TdApi.UpdateNewMessage
                val msg = upd.message
                if (msg.sendingState == null && parseMessage(msg, configuredMarkerTag) != null) {
                    _refreshSignal.tryEmit(Unit)
                }
            }
            TdApi.UpdateMessageEdited.CONSTRUCTOR -> {
                _refreshSignal.tryEmit(Unit)
            }
        }
    }

    private fun handleAuthState(state: TdApi.AuthorizationState) {
        when (state.constructor) {
            TdApi.AuthorizationStateWaitTdlibParameters.CONSTRUCTOR -> {
                tdlibParametersReady = false
                if (apiId == 0 || apiHash.isBlank()) {
                    _authStep.value = AuthStep.API_SETUP
                    return
                }
                sendTdlibParameters()
            }
            TdApi.AuthorizationStateWaitPhoneNumber.CONSTRUCTOR -> {
                _passwordHint.value = ""
                if (_isLoggingOut.value) {
                    val elapsed = System.currentTimeMillis() - logoutStartedAtMs
                    if (elapsed >= 700L) {
                        _isLoggingOut.value = false
                    } else {
                        scope.launch {
                            delay(700L - elapsed)
                            _isLoggingOut.value = false
                        }
                    }
                }
                tdlibParametersReady = true
                _authStep.value = AuthStep.PHONE
            }
            TdApi.AuthorizationStateWaitCode.CONSTRUCTOR -> {
                _passwordHint.value = ""
                _authStep.value = AuthStep.OTP
            }
            TdApi.AuthorizationStateWaitPassword.CONSTRUCTOR -> {
                val waitPw = state as TdApi.AuthorizationStateWaitPassword
                _passwordHint.value = waitPw.passwordHint.orEmpty()
                _authStep.value = AuthStep.PASSWORD
            }
            TdApi.AuthorizationStateReady.CONSTRUCTOR -> {
                _authError.value = null
                _passwordHint.value = ""
                _isLoggingOut.value = false
                _authStep.value = AuthStep.READY
                val secPrefs = context.getSharedPreferences("teledrive_vault", Context.MODE_PRIVATE)
                if (!secPrefs.getBoolean("tdlib_db_encrypted", false)) {
                    val dbKey = CryptoVault.getOrCreateTdlibDbKey(secPrefs)
                    if (dbKey.isNotEmpty()) {
                        client?.send(TdApi.SetDatabaseEncryptionKey(dbKey)) { res ->
                            if (res is TdApi.Ok) {
                                secPrefs.edit().putBoolean("tdlib_db_encrypted", true).apply()
                            }
                        }
                    }
                }
                loadProfileAndSpaces()
                refreshCacheSize()
            }
            TdApi.AuthorizationStateClosed.CONSTRUCTOR -> {
                clearSessionState()
                client = null
                tdlibParametersReady = false
                _authStep.value = if (apiId == 0 || apiHash.isBlank()) AuthStep.API_SETUP else AuthStep.PHONE
                if (_isLoggingOut.value) {
                    val elapsed = System.currentTimeMillis() - logoutStartedAtMs
                    if (elapsed < 700L) {
                        scope.launch {
                            delay(700L - elapsed)
                            _isLoggingOut.value = false
                        }
                    } else {
                        _isLoggingOut.value = false
                    }
                }
                if (apiId != 0 && apiHash.isNotBlank()) {
                    createClient()
                }
            }
        }
    }

    private fun sendTdlibParameters() {
        val dbDir = File(context.filesDir, "tdlib_db").absolutePath
        val filesDir = File(context.filesDir, "tdlib_files").absolutePath
        val secPrefs = context.getSharedPreferences("teledrive_vault", Context.MODE_PRIVATE)
        val hasExistingLegacyDb = File(dbDir, "td.binlog").exists()
        val isEncryptedDb = secPrefs.getBoolean("tdlib_db_encrypted", false)
        val dbKey = if (isEncryptedDb || !hasExistingLegacyDb) {
            if (!isEncryptedDb) secPrefs.edit().putBoolean("tdlib_db_encrypted", true).apply()
            CryptoVault.getOrCreateTdlibDbKey(secPrefs)
        } else {
            ByteArray(0)
        }
        val params = TdApi.SetTdlibParameters().apply {
            useTestDc = false
            databaseDirectory = dbDir
            this.filesDirectory = filesDir
            databaseEncryptionKey = dbKey
            useFileDatabase = true
            useChatInfoDatabase = true
            useMessageDatabase = true
            useSecretChats = false
            this.apiId = this@TelegramRepository.apiId
            this.apiHash = this@TelegramRepository.apiHash
            systemLanguageCode = "en"
            deviceModel = Build.MODEL
            systemVersion = Build.VERSION.RELEASE
            applicationVersion = "1.0"
        }
        client?.send(params) { res ->
            if (res is TdApi.Error) _authError.value = res.message
        }
    }

    private fun clearSessionState() {
        _userProfile.value = UserProfile()
        _spaces.value = emptyList()
        vaultChatId = null
        _transfers.update { emptyList() }
        _passwordHint.value = ""
        uploadQueue.clear()
        cancelledTransferIds.clear()
        pendingDownloadNames.clear()
        activeUploadTempFiles.values.forEach { runCatching { it.deleteRecursively() } }
        activeUploadTempFiles.clear()
        activeUploadThumbFiles.values.forEach { runCatching { it.delete() } }
        activeUploadThumbFiles.clear()
        fileProgressSpeed.clear()
        activeThumbDownloads.clear()
    }

    fun saveApiAndProceed(newApiId: String, newApiHash: String) {
        val parsedId = newApiId.trim().toIntOrNull() ?: 0
        val cleanHash = newApiHash.trim()
        if (parsedId == 0 || cleanHash.isBlank()) {
            _authError.value = "Enter valid API ID & API Hash"
            return
        }
        val credentialsChanged = parsedId != apiId || cleanHash != apiHash
        apiId = parsedId
        apiHash = cleanHash
        _authError.value = null
        val tdClient = client
        if (tdClient == null) {
            createClient()
        } else if (!tdlibParametersReady) {
            sendTdlibParameters()
        } else if (credentialsChanged) {
            tdlibParametersReady = false
            _authStep.value = AuthStep.LOADING
            tdClient.send(TdApi.Close()) {}
        } else {
            _authStep.value = AuthStep.PHONE
        }
    }

    fun backToApiSetup() {
        _authError.value = null
        _authStep.value = AuthStep.API_SETUP
    }

    fun backToPhoneInput() {
        _authError.value = null
        _passwordHint.value = ""
        if (_authStep.value == AuthStep.OTP || _authStep.value == AuthStep.PASSWORD) {
            _authStep.value = AuthStep.LOADING
            client?.send(TdApi.LogOut()) {}
        } else {
            _authStep.value = AuthStep.PHONE
        }
    }

    fun sendPhoneNumber(phone: String) {
        _authError.value = null
        client?.send(TdApi.SetAuthenticationPhoneNumber(phone.trim(), null)) { res ->
            if (res is TdApi.Error) _authError.value = res.message
        }
    }

    fun verifyCode(code: String) {
        _authError.value = null
        client?.send(TdApi.CheckAuthenticationCode(code.trim())) { res ->
            if (res is TdApi.Error) _authError.value = res.message
        }
    }

    fun verifyPassword(password: String) {
        _authError.value = null
        client?.send(TdApi.CheckAuthenticationPassword(password)) { res ->
            if (res is TdApi.Error) _authError.value = res.message
        }
    }

    fun logOut() {
        logoutStartedAtMs = System.currentTimeMillis()
        _isLoggingOut.value = true
        val tdClient = client
        if (tdClient == null) {
            clearSessionState()
            scope.launch {
                delay(700L)
                _isLoggingOut.value = false
            }
            return
        }
        tdClient.send(TdApi.LogOut()) { res ->
            if (res is TdApi.Error) {
                _actionError.tryEmit(res.message)
                _isLoggingOut.value = false
            }
        }
    }

    fun refreshSpaces() {
        val uid = _userProfile.value.id
        if (uid != 0L) {
            loadSavedAndTeleDriveChannels(uid)
        } else if (_authStep.value == AuthStep.READY) {
            loadProfileAndSpaces()
        }
    }

    private fun loadProfileAndSpaces() {
        client?.send(TdApi.GetMe()) { res ->
            if (res is TdApi.User) {
                val fullName = listOf(res.firstName, res.lastName).filter { it.isNotBlank() }.joinToString(" ")
                val username = res.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" } ?: ""
                _userProfile.value = UserProfile(
                    id = res.id,
                    fullName = fullName.ifBlank { "Telegram User" },
                    username = username,
                    phone = res.phoneNumber
                )
                loadSavedAndTeleDriveChannels(res.id)
            }
        }
    }

    private fun loadSavedAndTeleDriveChannels(myUserId: Long) {
        val tag = configuredMarkerTag.ifBlank { "#TeleDrive" }
        val loaded = mutableListOf<DriveSpace>()
        val tdClient = client ?: return
        tdClient.send(TdApi.CreatePrivateChat(myUserId, false)) { savedRes ->
            if (savedRes is TdApi.Chat) {
                loaded.add(DriveSpace(savedRes.id, "My Space", isSavedMessages = true))
            }
            loadChatsLoop(tdClient, attemptsLeft = 4) {
                tdClient.send(TdApi.GetChats(TdApi.ChatListMain(), 200)) { chatsRes ->
                    if (chatsRes is TdApi.Chats) {
                        val chatIds = chatsRes.chatIds.filter { it != (savedRes as? TdApi.Chat)?.id }
                        if (chatIds.isEmpty()) {
                            _spaces.value = loaded
                            return@send
                        }
                        var remaining = chatIds.size
                        chatIds.forEach { cid ->
                            tdClient.send(TdApi.GetChat(cid)) { chatObj ->
                                if (chatObj is TdApi.Chat && chatObj.type is TdApi.ChatTypeSupergroup) {
                                    val sg = chatObj.type as TdApi.ChatTypeSupergroup
                                    if (sg.isChannel) {
                                        tdClient.send(TdApi.GetSupergroupFullInfo(sg.supergroupId)) { fullRes ->
                                            val desc = (fullRes as? TdApi.SupergroupFullInfo)?.description.orEmpty()
                                            if (desc.contains("#TeleDriveVault", ignoreCase = true) ||
                                                chatObj.title.equals("TeleDrive Vault", ignoreCase = true)
                                            ) {
                                                vaultChatId = chatObj.id
                                                val vlock = Regex("""\[vlock:([^\]]+)\]""").find(desc)?.groupValues?.getOrNull(1)
                                                if (!vlock.isNullOrBlank()) {
                                                    val vPrefs = context.getSharedPreferences("teledrive_vault", Context.MODE_PRIVATE)
                                                    CryptoVault.importVaultPasswordHash(vPrefs, vlock)
                                                }
                                            } else if (desc.contains(tag, ignoreCase = true) ||
                                                chatObj.title.contains(tag, ignoreCase = true)
                                            ) {
                                                synchronized(loaded) {
                                                    loaded.add(
                                                        DriveSpace(
                                                            id = chatObj.id,
                                                            title = chatObj.title.replace(tag, "", ignoreCase = true).trim()
                                                                .ifBlank { chatObj.title },
                                                            isSavedMessages = false
                                                        )
                                                    )
                                                }
                                            }
                                            synchronized(loaded) {
                                                remaining--
                                                if (remaining == 0) {
                                                    _spaces.value = loaded.sortedByDescending { it.isSavedMessages }
                                                }
                                            }
                                        }
                                        return@send
                                    }
                                }
                                synchronized(loaded) {
                                    remaining--
                                    if (remaining == 0) {
                                        _spaces.value = loaded.sortedByDescending { it.isSavedMessages }
                                    }
                                }
                            }
                        }
                    } else {
                        _spaces.value = loaded
                    }
                }
            }
        }
    }

    private fun loadChatsLoop(tdClient: Client, attemptsLeft: Int, onDone: () -> Unit) {
        if (attemptsLeft <= 0) {
            onDone()
            return
        }
        tdClient.send(TdApi.LoadChats(TdApi.ChatListMain(), 100)) { res ->
            if (res is TdApi.Ok) {
                loadChatsLoop(tdClient, attemptsLeft - 1, onDone)
            } else {
                onDone()
            }
        }
    }

    suspend fun createPrivateChannel(title: String, markerTag: String): DriveSpace? = suspendCancellableCoroutine { cont ->
        val cleanTitle = title.trim()
        val tdClient = client
        if (tdClient == null) {
            _actionError.tryEmit("Telegram client not ready")
            if (cont.isActive) cont.resume(null) {}
            return@suspendCancellableCoroutine
        }
        val tag = markerTag.trim().ifBlank { configuredMarkerTag }
        tdClient.send(TdApi.CreateNewSupergroupChat(cleanTitle, false, true, tag, null, 0, false)) { res ->
            if (res is TdApi.Chat) {
                tdClient.send(TdApi.OpenChat(res.id)) {
                    val space = DriveSpace(res.id, res.title, false)
                    _spaces.update { list -> (list + space).distinctBy { it.id } }
                    if (cont.isActive) cont.resume(space) {}
                }
            } else {
                val errMsg = (res as? TdApi.Error)?.message ?: "Failed to create space"
                _actionError.tryEmit(errMsg)
                if (cont.isActive) cont.resume(null) {}
            }
        }
    }

    fun renameChannel(chatId: Long, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        client?.send(TdApi.SetChatTitle(chatId, clean)) { res ->
            if (res is TdApi.Ok) {
                _spaces.update { list -> list.map { if (it.id == chatId) it.copy(title = clean) else it } }
            } else if (res is TdApi.Error) {
                _actionError.tryEmit(res.message)
            }
        }
    }

    fun deleteChannel(chatId: Long) {
        client?.send(TdApi.DeleteChat(chatId)) { res ->
            if (res is TdApi.Ok) {
                _spaces.update { list -> list.filterNot { it.id == chatId } }
            } else if (res is TdApi.Error) {
                _actionError.tryEmit(res.message)
            }
        }
    }

    private suspend fun openChatAwait(chatId: Long) {
        val tdClient = client ?: return
        suspendCancellableCoroutine<Unit> { cont ->
            tdClient.send(TdApi.OpenChat(chatId)) {
                if (cont.isActive) cont.resume(Unit) {}
            }
        }
    }

    suspend fun fetchMessages(
        chatId: Long,
        fromMessageId: Long,
        limit: Int = 50,
        query: String = "",
        onlyApkUploads: Boolean = true,
        markerTag: String = "#TeleDrive"
    ): List<DriveFile> {
        openChatAwait(chatId)
        val effectiveQuery = query.trim()

        if (effectiveQuery.isNotBlank()) {
            return suspendCancellableCoroutine { cont ->
                val tdClient = client
                if (tdClient == null) {
                    if (cont.isActive) cont.resume(emptyList()) {}
                    return@suspendCancellableCoroutine
                }
                tdClient.send(
                    TdApi.SearchChatMessages(chatId, null, effectiveQuery, null, fromMessageId, 0, limit, null)
                ) { res ->
                    if (res is TdApi.FoundChatMessages) {
                        val parsed = res.messages.mapNotNull { parseMessage(it, markerTag) }
                            .filter { !onlyApkUploads || it.isApkUpload }
                        if (cont.isActive) cont.resume(parsed) {}
                    } else {
                        if (cont.isActive) cont.resume(emptyList()) {}
                    }
                }
            }
        }

        val collected = mutableListOf<DriveFile>()
        var cursor = fromMessageId
        var retriedInitial = false
        while (collected.size < limit) {
            currentCoroutineContext().ensureActive()
            var raw = fetchRawHistoryPage(chatId, cursor, 50)
            if (raw.isEmpty()) {
                // Fresh login boundary: TDLib may need a moment to fetch older messages from server
                for (retry in 0..1) {
                    delay(450L)
                    raw = fetchRawHistoryPage(chatId, cursor, 50)
                    if (raw.isNotEmpty()) break
                }
            } else if (cursor == 0L && !retriedInitial && raw.size < 15) {
                retriedInitial = true
                delay(350L)
                raw = fetchRawHistoryPage(chatId, 0L, 50)
            }
            if (raw.isEmpty()) break
            val nextCursor = raw.last().id
            val parsed = raw.mapNotNull { parseMessage(it, markerTag) }
                .filter { !onlyApkUploads || it.isApkUpload }
            collected.addAll(parsed)
            if (nextCursor == cursor) break
            cursor = nextCursor
        }
        return collected.take(limit)
    }

    private suspend fun fetchRawHistoryPage(chatId: Long, fromMessageId: Long, limit: Int): Array<TdApi.Message> =
        suspendCancellableCoroutine { cont ->
            client?.send(TdApi.GetChatHistory(chatId, fromMessageId, 0, limit, false)) { res ->
                if (res is TdApi.Messages) {
                    if (cont.isActive) cont.resume(res.messages) {}
                } else {
                    if (cont.isActive) cont.resume(emptyArray()) {}
                }
            } ?: run {
                if (cont.isActive) cont.resume(emptyArray()) {}
            }
        }

    suspend fun fetchSpaceFileCount(chatId: Long, onlyApkUploads: Boolean, markerTag: String): Int? {
        val tdClient = client ?: return null
        val tag = markerTag.trim()
        if (onlyApkUploads && tag.isNotBlank()) {
            return suspendCancellableCoroutine { cont ->
                tdClient.send(
                    TdApi.SearchChatMessages(chatId, null, tag, null, 0L, 0, 1, null)
                ) { res ->
                    if (res is TdApi.FoundChatMessages && res.totalCount >= 0) {
                        if (cont.isActive) cont.resume(res.totalCount) {}
                    } else {
                        if (cont.isActive) cont.resume(null) {}
                    }
                }
            }
        }
        return null
    }

    private fun parseMessage(msg: TdApi.Message, markerTag: String): DriveFile? {
        val origDateSec = msg.forwardInfo?.date?.takeIf { it > 0 }?.toLong() ?: msg.date.toLong()
        return when (val c = msg.content) {
            is TdApi.MessageDocument -> {
                val rawCaption = c.caption?.text.orEmpty()
                val doc = c.document
                val (displayName, cleanDesc) = extractNameAndDesc(doc.fileName.ifBlank { "Document_${msg.id}" }, rawCaption, markerTag)
                val thumb = doc.thumbnail?.file
                maybePrefetchThumb(thumb)
                DriveFile(
                    messageId = msg.id,
                    chatId = msg.chatId,
                    fileId = doc.document.id,
                    thumbFileId = thumb?.id,
                    name = displayName,
                    description = cleanDesc,
                    type = detectTypeFromName(displayName, doc.mimeType),
                    sizeBytes = doc.document.size,
                    dateSeconds = origDateSec,
                    localPath = verifiedDownloadedPath(doc.document),
                    thumbPath = thumb?.local?.path?.takeIf { thumb.local.isDownloadingCompleted },
                    isApkUpload = rawCaption.contains(markerTag, ignoreCase = true),
                    isStarred = rawCaption.contains("#starred", ignoreCase = true)
                )
            }
            is TdApi.MessageVideo -> {
                val rawCaption = c.caption?.text.orEmpty()
                val vid = c.video
                val (displayName, cleanDesc) = extractNameAndDesc(vid.fileName.ifBlank { "Video_${msg.id}.mp4" }, rawCaption, markerTag)
                val thumb = vid.thumbnail?.file
                maybePrefetchThumb(thumb)
                DriveFile(
                    messageId = msg.id,
                    chatId = msg.chatId,
                    fileId = vid.video.id,
                    thumbFileId = thumb?.id,
                    name = displayName,
                    description = cleanDesc,
                    type = FileType.VIDEO,
                    sizeBytes = vid.video.size,
                    dateSeconds = origDateSec,
                    localPath = verifiedDownloadedPath(vid.video),
                    thumbPath = thumb?.local?.path?.takeIf { thumb.local.isDownloadingCompleted },
                    isApkUpload = rawCaption.contains(markerTag, ignoreCase = true),
                    isStarred = rawCaption.contains("#starred", ignoreCase = true)
                )
            }
            is TdApi.MessagePhoto -> {
                val rawCaption = c.caption?.text.orEmpty()
                val largest = c.photo.sizes.maxByOrNull { it.width * it.height } ?: return null
                val thumb = c.photo.sizes.minByOrNull { it.width * it.height }?.photo
                val (displayName, cleanDesc) = extractNameAndDesc("IMG_${origDateSec}.jpg", rawCaption, markerTag)
                maybePrefetchThumb(thumb)
                DriveFile(
                    messageId = msg.id,
                    chatId = msg.chatId,
                    fileId = largest.photo.id,
                    thumbFileId = thumb?.id,
                    name = displayName,
                    description = cleanDesc,
                    type = FileType.PHOTO,
                    sizeBytes = largest.photo.size,
                    dateSeconds = origDateSec,
                    localPath = verifiedDownloadedPath(largest.photo),
                    thumbPath = thumb?.local?.path?.takeIf { thumb.local.isDownloadingCompleted },
                    isApkUpload = rawCaption.contains(markerTag, ignoreCase = true),
                    isStarred = rawCaption.contains("#starred", ignoreCase = true)
                )
            }
            else -> null
        }
    }

    private fun verifiedDownloadedPath(f: TdApi.File): String? {
        if (!f.local.isDownloadingCompleted || f.local.path.isBlank()) return null
        val p = f.local.path
        if (p.contains("td_up_") || p.startsWith(context.cacheDir.absolutePath)) return null
        val file = File(p)
        return if (file.exists() && file.isFile && file.length() > 0L) p else null
    }

    private fun maybePrefetchThumb(thumb: TdApi.File?) {
        if (thumb == null || thumb.local.isDownloadingCompleted) return
        if (dataSaverEnabled) return
        val hasActiveDownload = _transfers.value.any { !it.isUpload && it.status == TransferStatus.ACTIVE }
        if (hasActiveDownload) return
        val tdClient = client ?: return
        activeThumbDownloads.add(thumb.id)
        tdClient.send(TdApi.DownloadFile(thumb.id, 8, 0, 0, false)) {
            activeThumbDownloads.remove(thumb.id)
        }
    }

    private fun formatTelegramDateTag(epochSeconds: Long): String {
        val fmt = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.US)
        val ms = System.currentTimeMillis() % 1000L
        val us = (System.nanoTime() / 1000L) % 1000L
        return "[dt:${fmt.format(Date(epochSeconds * 1000L))}.%03d%03d]".format(ms, us)
    }

    private fun extractNameAndDesc(fallbackName: String, rawCaption: String, markerTag: String): Pair<String, String> {
        var name = fallbackName
        var desc = rawCaption.replace(markerTag, "", ignoreCase = true)
        desc = desc.replace(Regex("""#starred\b""", RegexOption.IGNORE_CASE), "")
        desc = desc.replace(Regex("""\[dt:[^\]]+\]""", RegexOption.IGNORE_CASE), "")
        val match = Regex("""\[name:([^\]]+)\]""").find(desc)
        if (match != null) {
            name = match.groupValues[1].trim()
            desc = desc.replace(match.value, "")
        }
        return name to desc.trim()
    }

    fun detectTypeFromName(name: String, mime: String?): FileType {
        val m = mime.orEmpty().lowercase()
        val n = name.lowercase()
        return when {
            m.startsWith("image/") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp") -> FileType.PHOTO
            m.startsWith("video/") || n.endsWith(".mp4") || n.endsWith(".mkv") || n.endsWith(".mov") -> FileType.VIDEO
            else -> FileType.DOC
        }
    }

    fun buildPendingUpload(uri: Uri): PendingUpload {
        if (uri.scheme == "file") {
            val p = uri.path
            if (!p.isNullOrBlank() && isInsideAppPrivateDir(File(p))) {
                throw SecurityException("Access to internal app files is blocked")
            }
        }
        val (rawName, size) = queryUriMeta(uri)
        val name = CryptoVault.sanitizeFileName(rawName)
        val type = detectTypeFromName(name, context.contentResolver.getType(uri))
        return PendingUpload(
            id = UUID.randomUUID().toString(),
            uri = uri,
            name = name,
            sizeBytes = size,
            type = type
        )
    }

    fun isNetworkAllowedForBackup(mode: String): Boolean {
        if (mode == "NONE") return false
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        val hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val hasData = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        return when (mode) {
            "WIFI" -> hasWifi
            "DATA" -> hasData && !hasWifi
            "BOTH" -> hasWifi || hasData
            else -> false
        }
    }

    fun enqueueUploads(
        items: List<PendingUpload>,
        chatId: Long,
        description: String,
        markerTag: String,
        originalQuality: Boolean,
        idPrefix: String = "",
        onValidationError: (String) -> Unit
    ) {
        val oversized = items.firstOrNull { it.sizeBytes >= MAX_UPLOAD_BYTES }
        if (oversized != null) {
            onValidationError("\"${oversized.name}\" exceeds 2 GB max upload size")
            return
        }

        val newTransfers = items.map { p ->
            val tid = if (p.id.startsWith("backup_up_")) p.id else (idPrefix + UUID.randomUUID().toString())
            TransferItem(
                id = tid,
                fileId = 0,
                name = p.name,
                isUpload = true,
                totalBytes = p.sizeBytes.coerceAtLeast(1L),
                status = TransferStatus.QUEUED,
                chatId = chatId
            )
        }
        _transfers.update { newTransfers + it }
        items.forEachIndexed { idx, p ->
            val tid = newTransfers[idx].id
            uploadQueue.add(
                QueuedUploadTask(
                    transferId = tid,
                    uri = p.uri,
                    customName = p.name,
                    sizeBytes = p.sizeBytes,
                    type = p.type,
                    chatId = chatId,
                    description = description,
                    markerTag = markerTag,
                    originalQuality = originalQuality
                )
            )
        }
        processUploadQueue()
    }

    @Synchronized
    private fun processUploadQueue() {
        while (true) {
            val hasActiveUpload = _transfers.value.any { it.isUpload && it.status == TransferStatus.ACTIVE }
            if (hasActiveUpload) break
            val next = uploadQueue.poll() ?: break
            if (cancelledTransferIds.remove(next.transferId)) {
                removeTransfer(next.transferId)
                continue
            }
            val stillQueued = _transfers.value.any { it.id == next.transferId && it.status == TransferStatus.QUEUED }
            if (stillQueued) {
                activeUploadTaskMap[next.transferId] = next
                startQueuedUpload(next)
                break
            }
        }
    }

    private fun isInsideAppPrivateDir(file: File): Boolean {
        val canonical = file.canonicalPath
        val filesCanon = context.filesDir.canonicalPath
        val cacheCanon = context.cacheDir.canonicalPath
        return canonical == filesCanon || canonical.startsWith(filesCanon + File.separator) ||
            canonical == cacheCanon || canonical.startsWith(cacheCanon + File.separator)
    }

    private fun sanitizeFileName(rawName: String): String = CryptoVault.sanitizeFileName(rawName)

    private fun resolveDirectFilePath(uri: Uri): String? {
        try {
            if (uri.scheme == "file") {
                val p = uri.path ?: return null
                val f = File(p)
                if (isInsideAppPrivateDir(f)) return null
                if (f.exists() && f.isFile && f.canRead()) return f.absolutePath
            }
            if (DocumentsContract.isDocumentUri(context, uri) &&
                uri.authority == "com.android.externalstorage.documents"
            ) {
                val docId = DocumentsContract.getDocumentId(uri)
                val parts = docId.split(":")
                if (parts.size == 2 && parts[0].equals("primary", ignoreCase = true)) {
                    val f = File(Environment.getExternalStorageDirectory(), parts[1])
                    if (f.exists() && f.isFile && f.canRead()) return f.absolutePath
                }
            }
            if (uri.scheme == "content") {
                context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
                        if (idx >= 0) {
                            val p = c.getString(idx)
                            if (!p.isNullOrBlank()) {
                                val f = File(p)
                                if (f.exists() && f.isFile && f.canRead()) return f.absolutePath
                            }
                        }
                    }
                }
            }
        } catch (_: Throwable) {}
        return null
    }

    private fun cleanupUploadTemp(transferId: String) {
        activeUploadTempFiles.remove(transferId)?.let { runCatching { it.deleteRecursively() } }
        activeUploadThumbFiles.remove(transferId)?.let { runCatching { it.delete() } }
    }

    private fun startQueuedUpload(task: QueuedUploadTask) {
        _transfers.update { list ->
            list.map { if (it.id == task.transferId) it.copy(status = TransferStatus.ACTIVE) else it }
        }
        scope.launch {
            var handedOffToSend = false
            try {
                if (cancelledTransferIds.contains(task.transferId)) return@launch

                val directPath = resolveDirectFilePath(task.uri)
                val uploadFilePath: String = if (directPath != null) {
                    directPath
                } else {
                    val safeName = sanitizeFileName(task.customName)
                    val upDir = File(context.cacheDir, "up_${UUID.randomUUID()}").apply { mkdirs() }
                    activeUploadTempFiles[task.transferId] = upDir
                    val cacheCopy = File(upDir, safeName)
                    if (!cacheCopy.canonicalPath.startsWith(upDir.canonicalPath + File.separator)) {
                        throw SecurityException("Invalid upload filename")
                    }
                    val input = context.contentResolver.openInputStream(task.uri)
                        ?: throw IllegalStateException("Cannot open input stream for ${task.customName}")
                    input.use { stream ->
                        FileOutputStream(cacheCopy).use { out ->
                            val buf = ByteArray(256 * 1024)
                            while (true) {
                                if (cancelledTransferIds.contains(task.transferId)) {
                                    throw CancellationException("Upload cancelled")
                                }
                                val read = stream.read(buf)
                                if (read == -1) break
                                out.write(buf, 0, read)
                            }
                        }
                    }
                    cacheCopy.absolutePath
                }

                if (cancelledTransferIds.contains(task.transferId)) return@launch

                val dtTag = formatTelegramDateTag(System.currentTimeMillis() / 1000L)
                val finalCaption = listOf(task.description.trim(), dtTag, task.markerTag.trim())
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                val formatted = TdApi.FormattedText(finalCaption, emptyArray())

                val videoThumb = if (task.type == FileType.VIDEO) createVideoThumbnail(task.transferId, uploadFilePath) else null

                val content: TdApi.InputMessageContent = if (!task.originalQuality && task.type == FileType.PHOTO) {
                    TdApi.InputMessagePhoto(
                        TdApi.InputPhoto(TdApi.InputFileLocal(uploadFilePath), null, null, intArrayOf(), 0, 0),
                        formatted, false, null, false
                    )
                } else {
                    TdApi.InputMessageDocument(
                        TdApi.InputDocument(TdApi.InputFileLocal(uploadFilePath), videoThumb, false),
                        formatted
                    )
                }

                delay(380L)
                if (cancelledTransferIds.contains(task.transferId)) return@launch

                handedOffToSend = true
                sendUploadWithRetry(task, content, attempt = 0)
            } catch (t: Throwable) {
                if (t !is CancellationException && !cancelledTransferIds.contains(task.transferId)) {
                    _actionError.tryEmit(t.message ?: "Upload failed for ${task.customName}")
                }
            } finally {
                if (!handedOffToSend || cancelledTransferIds.contains(task.transferId)) {
                    cleanupUploadTemp(task.transferId)
                    removeTransfer(task.transferId)
                    processUploadQueue()
                }
            }
        }
    }

    private fun sendUploadWithRetry(
        task: QueuedUploadTask,
        content: TdApi.InputMessageContent,
        attempt: Int
    ) {
        val tdClient = client
        if (tdClient == null || cancelledTransferIds.contains(task.transferId)) {
            if (tdClient == null && !cancelledTransferIds.contains(task.transferId)) {
                _actionError.tryEmit("Telegram client disconnected")
            }
            cleanupUploadTemp(task.transferId)
            removeTransfer(task.transferId)
            processUploadQueue()
            return
        }
        tdClient.send(TdApi.SendMessage(task.chatId, null, null, null, null, content)) { res ->
            when (res) {
                is TdApi.Message -> {
                    if (cancelledTransferIds.contains(task.transferId)) {
                        tdClient.send(TdApi.DeleteMessages(task.chatId, longArrayOf(res.id), true)) {}
                        cleanupUploadTemp(task.transferId)
                        removeTransfer(task.transferId)
                        processUploadQueue()
                        return@send
                    }
                    val fileId = extractFileIdFromMessage(res)
                    _transfers.update { list ->
                        list.map { if (it.id == task.transferId) it.copy(fileId = fileId, messageId = res.id) else it }
                    }
                }
                is TdApi.Error -> {
                    val isFlood = res.code == 429 || res.message.contains("FLOOD_WAIT", ignoreCase = true) ||
                        res.message.contains("Too Many Requests", ignoreCase = true)
                    if (isFlood && attempt < 4 && !cancelledTransferIds.contains(task.transferId)) {
                        val waitSec = Regex("""(\d+)""").find(res.message)?.groupValues?.get(1)?.toLongOrNull() ?: 4L
                        scope.launch {
                            delay((waitSec.coerceIn(2L, 30L)) * 1000L)
                            sendUploadWithRetry(task, content, attempt + 1)
                        }
                    } else {
                        if (!cancelledTransferIds.contains(task.transferId)) {
                            _actionError.tryEmit(res.message)
                        }
                        cleanupUploadTemp(task.transferId)
                        removeTransfer(task.transferId)
                        processUploadQueue()
                    }
                }
                else -> {
                    cleanupUploadTemp(task.transferId)
                    removeTransfer(task.transferId)
                    processUploadQueue()
                }
            }
        }
    }

    private fun createVideoThumbnail(transferId: String, videoPath: String): TdApi.InputThumbnail? {
        val retriever = MediaMetadataRetriever()
        var bmp: Bitmap? = null
        var scaled: Bitmap? = null
        return try {
            retriever.setDataSource(videoPath)
            bmp = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
                ?: return null
            val maxDim = 320
            val scale = minOf(maxDim.toFloat() / bmp.width.coerceAtLeast(1), maxDim.toFloat() / bmp.height.coerceAtLeast(1), 1f)
            val w = (bmp.width * scale).toInt().coerceAtLeast(1)
            val h = (bmp.height * scale).toInt().coerceAtLeast(1)
            scaled = if (scale < 1f) Bitmap.createScaledBitmap(bmp, w, h, true) else bmp
            val thumbFile = File(context.cacheDir, "vthumb_${UUID.randomUUID()}.jpg")
            activeUploadThumbFiles[transferId] = thumbFile
            FileOutputStream(thumbFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
            }
            TdApi.InputThumbnail(TdApi.InputFileLocal(thumbFile.absolutePath), w, h)
        } catch (_: Throwable) {
            null
        } finally {
            try {
                if (scaled != null && scaled !== bmp) scaled.recycle()
            } catch (_: Throwable) {}
            try {
                bmp?.recycle()
            } catch (_: Throwable) {}
            try { retriever.release() } catch (_: Throwable) {}
        }
    }

    private fun extractFileIdFromMessage(msg: TdApi.Message): Int {
        return when (val mc = msg.content) {
            is TdApi.MessageDocument -> mc.document.document.id
            is TdApi.MessageVideo -> mc.video.video.id
            is TdApi.MessagePhoto -> mc.photo.sizes.lastOrNull()?.photo?.id ?: 0
            else -> 0
        }
    }

    private fun completeUploadByMessage(oldMessageId: Long, finalMsg: TdApi.Message) {
        val matching = _transfers.value.firstOrNull {
            it.isUpload && (it.messageId == oldMessageId || it.messageId == finalMsg.id)
        }
        if (matching != null) {
            if (matching.id.startsWith("backup_up_")) {
                val key = matching.id.substringAfter("|", "")
                if (key.isNotEmpty()) _completedBackupKeys.tryEmit(key)
            }
            cleanupUploadTemp(matching.id)
            removeTransfer(matching.id)
        }
        _refreshSignal.tryEmit(Unit)
        processUploadQueue()
    }

    private fun failUploadByMessage(oldMessageId: Long, errorMsg: String?) {
        val matching = _transfers.value.firstOrNull { it.isUpload && it.messageId == oldMessageId }
        if (matching != null) {
            if (matching.id in pausedTransferIds) return
            cleanupUploadTemp(matching.id)
            removeTransfer(matching.id)
        }
        if (!errorMsg.isNullOrBlank()) _actionError.tryEmit(errorMsg)
        processUploadQueue()
    }

    fun downloadFile(file: DriveFile) {
        if (!file.localPath.isNullOrBlank() && File(file.localPath).exists()) {
            saveToDownloads(file.localPath, file.name)
            return
        }
        val existing = _transfers.value.firstOrNull { !it.isUpload && it.fileId == file.fileId }
        if (existing != null) {
            if (existing.status == TransferStatus.PAUSED) resumeTransfer(existing)
            return
        }
        // Cancel background thumbnail downloads so main file gets full bandwidth
        activeThumbDownloads.toList().forEach { thumbId ->
            activeThumbDownloads.remove(thumbId)
            client?.send(TdApi.CancelDownloadFile(thumbId, false)) {}
        }
        pendingDownloadNames[file.fileId] = file.name
        val item = TransferItem(
            id = UUID.randomUUID().toString(),
            fileId = file.fileId,
            name = file.name,
            isUpload = false,
            totalBytes = file.sizeBytes.coerceAtLeast(1L),
            chatId = file.chatId,
            messageId = file.messageId
        )
        _transfers.update { listOf(item) + it }

        client?.send(TdApi.DownloadFile(file.fileId, 32, 0L, 0L, false)) { res ->
            if (res is TdApi.File && res.local.isDownloadingCompleted) {
                val destName = pendingDownloadNames.remove(file.fileId) ?: file.name
                saveToDownloads(res.local.path, destName)
                if (res.local.path.isNotBlank()) {
                    _downloadedFilePaths.tryEmit(res.id to res.local.path)
                }
                removeTransferByFileId(file.fileId, isUpload = false)
            }
        }
    }

    fun pauseTransfer(transfer: TransferItem) {
        if (transfer.status != TransferStatus.ACTIVE && transfer.status != TransferStatus.QUEUED) return
        pausedTransferIds.add(transfer.id)
        if (transfer.isUpload) {
            if (transfer.fileId != 0) client?.send(TdApi.CancelPreliminaryUploadFile(transfer.fileId)) {}
            if (transfer.chatId != 0L && transfer.messageId != 0L) {
                client?.send(TdApi.DeleteMessages(transfer.chatId, longArrayOf(transfer.messageId), true)) {}
            }
            activeUploadTaskMap.remove(transfer.id)?.let { pausedUploadTasks[transfer.id] = it }
            val iter = uploadQueue.iterator()
            while (iter.hasNext()) {
                val q = iter.next()
                if (q.transferId == transfer.id) {
                    iter.remove()
                    pausedUploadTasks[transfer.id] = q
                    break
                }
            }
            _transfers.update { list ->
                list.map {
                    if (it.id == transfer.id) {
                        it.copy(status = TransferStatus.PAUSED, speedBytesPerSec = 0L, messageId = 0L, fileId = 0)
                    } else it
                }
            }
            processUploadQueue()
        } else {
            client?.send(TdApi.CancelDownloadFile(transfer.fileId, false)) {}
            _transfers.update { list ->
                list.map {
                    if (it.id == transfer.id) it.copy(status = TransferStatus.PAUSED, speedBytesPerSec = 0L) else it
                }
            }
        }
    }

    fun resumeTransfer(transfer: TransferItem) {
        if (transfer.status != TransferStatus.PAUSED) return
        pausedTransferIds.remove(transfer.id)
        if (transfer.isUpload) {
            val vaultPayload = pausedVaultUploadPayloads.remove(transfer.id)
            if (vaultPayload != null) {
                val (cid, tempEnc, captionText) = vaultPayload
                _transfers.update { list ->
                    list.map { if (it.id == transfer.id) it.copy(status = TransferStatus.ACTIVE) else it }
                }
                val content = TdApi.InputMessageDocument(
                    TdApi.InputDocument(TdApi.InputFileLocal(tempEnc.absolutePath), null, false),
                    TdApi.FormattedText(captionText, emptyArray())
                )
                client?.send(TdApi.SendMessage(cid, null, null, null, null, content)) { res ->
                    if (res is TdApi.Message) {
                        val fid = extractFileIdFromMessage(res)
                        _transfers.update { list ->
                            list.map { t -> if (t.id == transfer.id) t.copy(fileId = fid, messageId = res.id) else t }
                        }
                    }
                }
                return
            }
            val queued = pausedUploadTasks.remove(transfer.id)
            if (queued != null) {
                _transfers.update { list ->
                    list.map { if (it.id == transfer.id) it.copy(status = TransferStatus.QUEUED, transferredBytes = 0L) else it }
                }
                uploadQueue.add(queued)
                processUploadQueue()
            }
            return
        }
        _transfers.update { list ->
            list.map { if (it.id == transfer.id) it.copy(status = TransferStatus.ACTIVE) else it }
        }
        if (transfer.id.startsWith("vault_dl_")) return
        client?.send(TdApi.DownloadFile(transfer.fileId, 32, 0L, 0L, false)) { res ->
            if (res is TdApi.File && res.local.isDownloadingCompleted) {
                val destName = pendingDownloadNames.remove(transfer.fileId) ?: transfer.name
                saveToDownloads(res.local.path, destName)
                if (res.local.path.isNotBlank()) {
                    _downloadedFilePaths.tryEmit(res.id to res.local.path)
                }
                removeTransferByFileId(transfer.fileId, isUpload = false)
            }
        }
    }

    fun pauseAllDownloads() {
        _transfers.value
            .filter { !it.isUpload && it.status == TransferStatus.ACTIVE }
            .forEach { pauseTransfer(it) }
    }

    fun resumeAllDownloads() {
        _transfers.value
            .filter { !it.isUpload && it.status == TransferStatus.PAUSED }
            .forEach { resumeTransfer(it) }
    }

    fun cancelTransfer(transfer: TransferItem) {
        cancelledTransferIds.add(transfer.id)
        pausedTransferIds.remove(transfer.id)
        pausedUploadTasks.remove(transfer.id)
        activeUploadTaskMap.remove(transfer.id)
        pausedVaultUploadPayloads.remove(transfer.id)?.second?.let { runCatching { it.delete() } }
        if (transfer.status == TransferStatus.QUEUED) {
            removeTransfer(transfer.id)
            return
        }
        if (transfer.isUpload) {
            if (transfer.fileId != 0) client?.send(TdApi.CancelPreliminaryUploadFile(transfer.fileId)) {}
            if (transfer.chatId != 0L && transfer.messageId != 0L) {
                client?.send(TdApi.DeleteMessages(transfer.chatId, longArrayOf(transfer.messageId), true)) {}
            }
            cleanupUploadTemp(transfer.id)
        } else {
            client?.send(TdApi.CancelDownloadFile(transfer.fileId, false)) {}
            client?.send(TdApi.DeleteFile(transfer.fileId)) {}
            pendingDownloadNames.remove(transfer.fileId)
        }
        removeTransfer(transfer.id)
        processUploadQueue()
    }

    fun cancelBackupTransfers(folderName: String? = null) {
        val prefix = if (folderName.isNullOrBlank()) "backup_up_" else "backup_up_${folderName.trim().lowercase()}|"
        val matching = _transfers.value.filter { it.isUpload && it.id.startsWith(prefix) }
        if (matching.isEmpty()) return
        val matchIds = matching.map { it.id }.toSet()
        val iter = uploadQueue.iterator()
        while (iter.hasNext()) {
            if (iter.next().transferId in matchIds) iter.remove()
        }
        matching.forEach { t ->
            cancelledTransferIds.add(t.id)
            pausedTransferIds.remove(t.id)
            pausedUploadTasks.remove(t.id)
            activeUploadTaskMap.remove(t.id)
            if (t.status == TransferStatus.ACTIVE) {
                if (t.fileId != 0) client?.send(TdApi.CancelPreliminaryUploadFile(t.fileId)) {}
                if (t.chatId != 0L && t.messageId != 0L) {
                    client?.send(TdApi.DeleteMessages(t.chatId, longArrayOf(t.messageId), true)) {}
                }
                cleanupUploadTemp(t.id)
            }
        }
        _transfers.update { list -> list.filterNot { it.id in matchIds } }
        processUploadQueue()
    }

    fun cancelAllTransfers() {
        uploadQueue.clear()
        val snapshot = _transfers.value
        snapshot.forEach { t ->
            cancelledTransferIds.add(t.id)
            if (t.isUpload) {
                if (t.fileId != 0) client?.send(TdApi.CancelPreliminaryUploadFile(t.fileId)) {}
                if (t.chatId != 0L && t.messageId != 0L) {
                    client?.send(TdApi.DeleteMessages(t.chatId, longArrayOf(t.messageId), true)) {}
                }
                cleanupUploadTemp(t.id)
            } else {
                client?.send(TdApi.CancelDownloadFile(t.fileId, false)) {}
                client?.send(TdApi.DeleteFile(t.fileId)) {}
                pendingDownloadNames.remove(t.fileId)
            }
        }
        _transfers.update { emptyList() }
    }

    fun setDownloadTreeUri(uri: String) {
        customDownloadTreeUri = uri.trim()
        refreshDownloadFolderIndex()
    }

    fun refreshDownloadFolderIndex() {
        val treeUriStr = customDownloadTreeUri
        scope.launch(Dispatchers.IO) {
            val map = linkedMapOf<String, Uri>()
            try {
                if (treeUriStr.isNotBlank()) {
                    val tree = DocumentFile.fromTreeUri(context, Uri.parse(treeUriStr))
                    if (tree != null && tree.exists()) {
                        tree.listFiles().forEach { df ->
                            val n = df.name
                            if (df.isFile && !n.isNullOrBlank()) {
                                map[CryptoVault.sanitizeFileName(n)] = df.uri
                            }
                        }
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val proj = arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME)
                    val sel = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
                    val args = arrayOf("%TeleDrive%")
                    context.contentResolver.query(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        proj,
                        sel,
                        args,
                        null
                    )?.use { c ->
                        val idIdx = c.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                        val nameIdx = c.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                        while (c.moveToNext()) {
                            val id = c.getLong(idIdx)
                            val n = c.getString(nameIdx) ?: continue
                            val itemUri = Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id.toString())
                            map[CryptoVault.sanitizeFileName(n)] = itemUri
                        }
                    }
                } else {
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "TeleDrive")
                    dir.listFiles()?.forEach { f ->
                        if (f.isFile && f.length() > 0L) {
                            map[CryptoVault.sanitizeFileName(f.name)] = Uri.fromFile(f)
                        }
                    }
                }
            } catch (_: Throwable) {}
            _downloadFolderFiles.value = map
        }
    }

    suspend fun ensureVaultChannel(): Long? {
        vaultChatId?.let { return it }
        val tdClient = client ?: return null
        val created = suspendCancellableCoroutine<Long?> { cont ->
            tdClient.send(
                TdApi.CreateNewSupergroupChat(
                    "TeleDrive Vault",
                    false,
                    true,
                    "TeleDrive Encrypted Vault #TeleDriveVault",
                    null,
                    0,
                    false
                )
            ) { res ->
                if (res is TdApi.Chat) {
                    vaultChatId = res.id
                    if (cont.isActive) cont.resume(res.id) {}
                } else {
                    if (cont.isActive) cont.resume(null) {}
                }
            }
        }
        created?.let { openChatAwait(it) }
        return created
    }

    suspend fun syncCloudVaultLock(): Boolean {
        val tdClient = client ?: return false
        val vPrefs = context.getSharedPreferences("teledrive_vault", Context.MODE_PRIVATE)
        // Always refresh chat list so a newly synced/second device discovers TeleDrive Vault before deciding
        suspendCancellableCoroutine<Unit> { cont ->
            loadChatsLoop(tdClient, attemptsLeft = 4) {
                tdClient.send(TdApi.GetChats(TdApi.ChatListMain(), 200)) { chatsRes ->
                    if (chatsRes !is TdApi.Chats) {
                        if (cont.isActive) cont.resume(Unit) {}
                        return@send
                    }
                    val ids = chatsRes.chatIds
                    if (ids.isEmpty()) {
                        if (cont.isActive) cont.resume(Unit) {}
                        return@send
                    }
                    var rem = ids.size
                    ids.forEach { cid ->
                        tdClient.send(TdApi.GetChat(cid)) { chatObj ->
                            if (chatObj is TdApi.Chat && chatObj.type is TdApi.ChatTypeSupergroup) {
                                val sg = chatObj.type as TdApi.ChatTypeSupergroup
                                if (sg.isChannel) {
                                    tdClient.send(TdApi.GetSupergroupFullInfo(sg.supergroupId)) { fullRes ->
                                        val desc = (fullRes as? TdApi.SupergroupFullInfo)?.description.orEmpty()
                                        if (desc.contains("#TeleDriveVault", ignoreCase = true) ||
                                            chatObj.title.equals("TeleDrive Vault", ignoreCase = true)
                                        ) {
                                            vaultChatId = chatObj.id
                                            val vlock = Regex("""\[vlock:([^\]]+)\]""").find(desc)?.groupValues?.getOrNull(1)
                                            if (!vlock.isNullOrBlank()) {
                                                CryptoVault.importVaultPasswordHash(vPrefs, vlock)
                                            }
                                            val alock = Regex("""\[alock:([^\]]+)\]""").find(desc)?.groupValues?.getOrNull(1)
                                            if (!alock.isNullOrBlank()) {
                                                CryptoVault.importAppLockPinHash(vPrefs, alock)
                                            }
                                        }
                                        synchronized(ids) {
                                            rem--
                                            if (rem == 0 && cont.isActive) cont.resume(Unit) {}
                                        }
                                    }
                                    return@send
                                }
                            }
                            synchronized(ids) {
                                rem--
                                if (rem == 0 && cont.isActive) cont.resume(Unit) {}
                            }
                        }
                    }
                }
            }
        }
        return CryptoVault.hasVaultPassword(vPrefs)
    }

    private suspend fun updateVaultChannelLocks(vlock: String?, alock: String?) {
        val cid = ensureVaultChannel() ?: return
        val tdClient = client ?: return
        val parts = mutableListOf("TeleDrive Encrypted Vault #TeleDriveVault")
        if (!vlock.isNullOrBlank()) parts.add("[vlock:$vlock]")
        if (!alock.isNullOrBlank()) parts.add("[alock:$alock]")
        suspendCancellableCoroutine<Unit> { cont ->
            tdClient.send(TdApi.SetChatDescription(cid, parts.joinToString(" "))) {
                if (cont.isActive) cont.resume(Unit) {}
            }
        }
    }

    suspend fun syncVaultPasswordToCloud(payload: String) {
        val vPrefs = context.getSharedPreferences("teledrive_vault", Context.MODE_PRIVATE)
        updateVaultChannelLocks(vlock = payload, alock = CryptoVault.exportAppLockPinHash(vPrefs))
    }

    suspend fun syncAppLockToCloud(payload: String?) {
        val vPrefs = context.getSharedPreferences("teledrive_vault", Context.MODE_PRIVATE)
        updateVaultChannelLocks(vlock = CryptoVault.exportVaultPasswordHash(vPrefs), alock = payload)
    }

    suspend fun syncCloudAppLock(): Boolean {
        syncCloudVaultLock()
        val vPrefs = context.getSharedPreferences("teledrive_vault", Context.MODE_PRIVATE)
        return CryptoVault.hasAppLockPin(vPrefs)
    }

    suspend fun fetchVaultFiles(password: String): List<DriveFile> {
        val cid = ensureVaultChannel() ?: return emptyList()
        openChatAwait(cid)
        val raw = fetchRawHistoryPage(cid, 0L, 100)
        return raw.mapNotNull { msg ->
            val doc = (msg.content as? TdApi.MessageDocument)?.document ?: return@mapNotNull null
            val rawCaption = (msg.content as TdApi.MessageDocument).caption?.text.orEmpty()
            if (!rawCaption.contains("#TeleDriveVault", ignoreCase = true) &&
                !doc.fileName.endsWith(".tdv", ignoreCase = true)
            ) return@mapNotNull null

            val match = Regex("""\[vname:([^\]]+)\]""").find(rawCaption)
            val decryptedName = match?.groupValues?.getOrNull(1)?.let { enc ->
                CryptoVault.decryptVaultString(enc, password)
            } ?: doc.fileName
            DriveFile(
                messageId = msg.id,
                chatId = msg.chatId,
                fileId = doc.document.id,
                name = decryptedName,
                description = "",
                type = detectTypeFromName(decryptedName, null),
                sizeBytes = doc.document.size,
                dateSeconds = msg.date.toLong(),
                localPath = verifiedDownloadedPath(doc.document),
                isApkUpload = true
            )
        }
    }

    suspend fun uploadVaultFiles(uris: List<Uri>, password: String): Int = withContext(Dispatchers.IO) {
        val cid = ensureVaultChannel() ?: return@withContext 0
        val tdClient = client ?: return@withContext 0
        var uploaded = 0
        for (uri in uris) {
            val (rawName, _) = queryUriMeta(uri)
            val safeName = CryptoVault.sanitizeFileName(rawName)
            val tempEnc = File(context.cacheDir, "td_vault_${UUID.randomUUID()}.tdv")
            val transferId = "vault_up_${UUID.randomUUID()}"
            try {
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    FileOutputStream(tempEnc).use { out ->
                        CryptoVault.encryptVaultFile(inp, out, password, safeName)
                    }
                } ?: continue

                val item = TransferItem(
                    id = transferId,
                    fileId = 0,
                    name = safeName,
                    isUpload = true,
                    totalBytes = tempEnc.length().coerceAtLeast(1L),
                    status = TransferStatus.ACTIVE,
                    chatId = cid
                )
                _transfers.update { listOf(item) + it }

                val encName = CryptoVault.encryptVaultString(safeName, password)
                val captionText = "[vname:$encName] #TeleDriveVault"
                pausedVaultUploadPayloads[transferId] = Triple(cid, tempEnc, captionText)
                val content = TdApi.InputMessageDocument(
                    TdApi.InputDocument(TdApi.InputFileLocal(tempEnc.absolutePath), null, false),
                    TdApi.FormattedText(captionText, emptyArray())
                )
                val sentMsg = suspendCancellableCoroutine<TdApi.Message?> { cont ->
                    tdClient.send(TdApi.SendMessage(cid, null, null, null, null, content)) { res ->
                        if (res is TdApi.Message) {
                            val fid = extractFileIdFromMessage(res)
                            _transfers.update { list ->
                                list.map { t -> if (t.id == transferId) t.copy(fileId = fid, messageId = res.id) else t }
                            }
                            if (cont.isActive) cont.resume(res) {}
                        } else {
                            if (cont.isActive) cont.resume(null) {}
                        }
                    }
                }
                if (sentMsg != null) {
                    // Wait for upload completion (including while paused/resumed)
                    for (waitIdx in 0..3600) {
                        if (cancelledTransferIds.contains(transferId)) break
                        val cur = _transfers.value.firstOrNull { it.id == transferId } ?: break
                        if (cur.status != TransferStatus.PAUSED && sentMsg.sendingState == null) break
                        delay(250L)
                    }
                    if (!cancelledTransferIds.contains(transferId)) uploaded++
                }
            } catch (_: Throwable) {
                tempEnc.delete()
            } finally {
                pausedVaultUploadPayloads.remove(transferId)
                removeTransfer(transferId)
                runCatching { tempEnc.delete() }
            }
        }
        uploaded
    }

    suspend fun downloadAndDecryptVaultFile(
        file: DriveFile,
        password: String,
        saveToDownloads: Boolean
    ): File? = withContext(Dispatchers.IO) {
        val tdClient = client ?: return@withContext null
        val transferId = "vault_dl_${UUID.randomUUID()}"
        val encPath = if (!file.localPath.isNullOrBlank() && File(file.localPath).exists()) {
            file.localPath
        } else {
            val dlItem = TransferItem(
                id = transferId,
                fileId = file.fileId,
                name = file.name,
                isUpload = false,
                totalBytes = file.sizeBytes.coerceAtLeast(1L),
                status = TransferStatus.ACTIVE,
                chatId = file.chatId,
                messageId = file.messageId
            )
            _transfers.update { listOf(dlItem) + it }
            try {
                var downloadedPath: String? = null
                while (!cancelledTransferIds.contains(transferId)) {
                    while (pausedTransferIds.contains(transferId) && !cancelledTransferIds.contains(transferId)) {
                        delay(250L)
                    }
                    if (cancelledTransferIds.contains(transferId)) break
                    val attemptPath = suspendCancellableCoroutine<String?> { cont ->
                        tdClient.send(TdApi.DownloadFile(file.fileId, 32, 0L, 0L, true)) { res ->
                            if (res is TdApi.File && res.local.isDownloadingCompleted && res.local.path.isNotBlank()) {
                                if (cont.isActive) cont.resume(res.local.path) {}
                            } else {
                                if (cont.isActive) cont.resume(null) {}
                            }
                        }
                    }
                    if (attemptPath != null) {
                        downloadedPath = attemptPath
                        break
                    }
                    if (!pausedTransferIds.contains(transferId)) break
                }
                downloadedPath
            } finally {
                pausedTransferIds.remove(transferId)
                removeTransfer(transferId)
            }
        } ?: return@withContext null

        val outDir = File(context.cacheDir, "vault_dec").apply { mkdirs() }
        val tmpOut = File(outDir, "dec_${UUID.randomUUID()}_${CryptoVault.sanitizeFileName(file.name)}")
        val restoredName = try {
            File(encPath).inputStream().use { inp ->
                FileOutputStream(tmpOut).use { out ->
                    CryptoVault.decryptVaultFile(inp, out, password)
                }
            }
        } catch (_: Throwable) {
            null
        }
        if (restoredName == null) {
            tmpOut.delete()
            return@withContext null
        }
        val finalFile = File(outDir, CryptoVault.sanitizeFileName(restoredName))
        if (tmpOut.absolutePath != finalFile.absolutePath) {
            tmpOut.renameTo(finalFile)
        }
        if (saveToDownloads) {
            saveToDownloads(finalFile.absolutePath, restoredName)
        }
        finalFile
    }

    suspend fun reencryptAllVaultFiles(oldPassword: String, newPassword: String) = withContext(Dispatchers.IO) {
        val cid = ensureVaultChannel() ?: return@withContext
        val tdClient = client ?: return@withContext
        val currentFiles = fetchVaultFiles(oldPassword)
        for (vf in currentFiles) {
            val decFile = downloadAndDecryptVaultFile(vf, oldPassword, saveToDownloads = false) ?: continue
            val tempEnc = File(context.cacheDir, "td_vault_${UUID.randomUUID()}.tdv")
            try {
                decFile.inputStream().use { inp ->
                    FileOutputStream(tempEnc).use { out ->
                        CryptoVault.encryptVaultFile(inp, out, newPassword, vf.name)
                    }
                }
                val encName = CryptoVault.encryptVaultString(vf.name, newPassword)
                val content = TdApi.InputMessageDocument(
                    TdApi.InputDocument(TdApi.InputFileLocal(tempEnc.absolutePath), null, false),
                    TdApi.FormattedText("[vname:$encName] #TeleDriveVault", emptyArray())
                )
                val transferId = "vault_re_${UUID.randomUUID()}"
                _transfers.update {
                    listOf(
                        TransferItem(
                            id = transferId,
                            fileId = 0,
                            name = vf.name,
                            isUpload = true,
                            totalBytes = tempEnc.length().coerceAtLeast(1L),
                            status = TransferStatus.ACTIVE,
                            chatId = cid
                        )
                    ) + it
                }
                val sentMsg = suspendCancellableCoroutine<TdApi.Message?> { cont ->
                    tdClient.send(TdApi.SendMessage(cid, null, null, null, null, content)) { res ->
                        if (res is TdApi.Message) {
                            val fid = extractFileIdFromMessage(res)
                            _transfers.update { list ->
                                list.map { t -> if (t.id == transferId) t.copy(fileId = fid, messageId = res.id) else t }
                            }
                            if (cont.isActive) cont.resume(res) {}
                        } else {
                            if (cont.isActive) cont.resume(null) {}
                        }
                    }
                }
                if (sentMsg != null) {
                    for (waitIdx in 0..600) {
                        val stillSending = _transfers.value.any { it.id == transferId }
                        if (!stillSending || sentMsg.sendingState == null) break
                        delay(250L)
                    }
                    deleteFileAsync(vf)
                }
                removeTransfer(transferId)
            } catch (_: Throwable) {
            } finally {
                runCatching { tempEnc.delete() }
                runCatching { decFile.delete() }
            }
        }
    }

    fun editFileCaption(file: DriveFile, newName: String, newDesc: String, markerTag: String) {
        val cleanName = CryptoVault.sanitizeFileName(newName.ifBlank { file.name })
        val cleanDesc = CryptoVault.sanitizeInput(newDesc, maxLen = 400, allowNewlines = true)
            .replace(Regex("""\[(?:name|dt):[^\]]*\]""", RegexOption.IGNORE_CASE), "")
            .trim()
        val cleanTag = CryptoVault.sanitizeInput(markerTag, maxLen = 32)
        val dtTag = formatTelegramDateTag(file.dateSeconds)
        val captionText = buildString {
            append("[name:$cleanName]")
            if (cleanDesc.isNotBlank()) append(" $cleanDesc")
            append(" $dtTag")
            if (cleanTag.isNotBlank()) append(" $cleanTag")
            if (file.isStarred) append(" #starred")
        }
        client?.send(
            TdApi.EditMessageCaption(file.chatId, file.messageId, null, TdApi.FormattedText(captionText, emptyArray()), false)
        ) { res ->
            if (res is TdApi.Message) {
                _refreshSignal.tryEmit(Unit)
            } else if (res is TdApi.Error) {
                _actionError.tryEmit(res.message)
            }
        }
    }

    suspend fun toggleStarredAsync(files: List<DriveFile>, star: Boolean, markerTag: String): Boolean {
        val tdClient = client ?: return false
        var anyChanged = false
        for (file in files) {
            val cleanName = file.name.trim().ifBlank { "File_${file.messageId}" }
            val dtTag = formatTelegramDateTag(file.dateSeconds)
            val captionText = buildString {
                append("[name:$cleanName]")
                if (file.description.isNotBlank()) append(" ${file.description.trim()}")
                append(" $dtTag")
                if (markerTag.isNotBlank()) append(" ${markerTag.trim()}")
                if (star) append(" #starred")
            }
            val ok = suspendCancellableCoroutine<Boolean> { cont ->
                tdClient.send(
                    TdApi.EditMessageCaption(file.chatId, file.messageId, null, TdApi.FormattedText(captionText, emptyArray()), false)
                ) { res ->
                    if (res is TdApi.Message) {
                        if (cont.isActive) cont.resume(true) {}
                    } else {
                        val msg = (res as? TdApi.Error)?.message
                        if (!msg.isNullOrBlank()) _actionError.tryEmit(msg)
                        if (cont.isActive) cont.resume(false) {}
                    }
                }
            }
            if (ok) anyChanged = true
        }
        if (anyChanged) _refreshSignal.tryEmit(Unit)
        return anyChanged
    }

    suspend fun fetchMessageLink(file: DriveFile): String? {
        val tdClient = client ?: return null
        val tdLink = suspendCancellableCoroutine<String?> { cont ->
            tdClient.send(TdApi.GetMessageLink(file.chatId, file.messageId, 0, 0, "", false, false)) { res ->
                if (res is TdApi.MessageLink && res.link.isNotBlank()) {
                    if (cont.isActive) cont.resume(res.link) {}
                } else {
                    if (cont.isActive) cont.resume(null) {}
                }
            }
        }
        if (!tdLink.isNullOrBlank()) return tdLink
        val serverMsgId = file.messageId ushr 20
        val myId = _userProfile.value.id
        return when {
            file.chatId > 0L && myId > 0L && serverMsgId > 0L -> "tg://openmessage?user_id=$myId&message_id=$serverMsgId"
            file.chatId < -1000000000000L && serverMsgId > 0L -> "https://t.me/c/${(-file.chatId) - 1000000000000L}/$serverMsgId"
            else -> "tg://resolve"
        }
    }

    fun deleteFromDevice(files: List<DriveFile>) {
        val folderMap = _downloadFolderFiles.value
        scope.launch(Dispatchers.IO) {
            files.forEach { file ->
                if (file.fileId != 0) {
                    client?.send(TdApi.DeleteFile(file.fileId)) {}
                }
                val key = CryptoVault.sanitizeFileName(file.name)
                val uri = folderMap[key]
                if (uri != null) {
                    try {
                        if (uri.scheme == "file") {
                            uri.path?.let { File(it).delete() }
                        } else {
                            val df = DocumentFile.fromSingleUri(context, uri)
                            if (df != null && df.exists()) {
                                df.delete()
                            } else {
                                context.contentResolver.delete(uri, null, null)
                            }
                        }
                    } catch (_: Throwable) {}
                }
            }
            refreshDownloadFolderIndex()
        }
    }

    suspend fun copyOrMoveFileAsync(file: DriveFile, targetChatId: Long, isMove: Boolean): Boolean {
        val tdClient = client ?: run {
            _actionError.tryEmit("Telegram client not ready")
            return false
        }
        openChatAwait(targetChatId)
        val forwarded = suspendCancellableCoroutine<Boolean> { cont ->
            tdClient.send(
                TdApi.ForwardMessages(targetChatId, null, file.chatId, longArrayOf(file.messageId), null, false, false)
            ) { res ->
                if (res is TdApi.Messages) {
                    if (cont.isActive) cont.resume(true) {}
                } else {
                    val msg = (res as? TdApi.Error)?.message ?: "Failed to forward ${file.name}"
                    _actionError.tryEmit(msg)
                    if (cont.isActive) cont.resume(false) {}
                }
            }
        }
        if (!forwarded) return false
        if (isMove) {
            val deleted = deleteFileAsync(file)
            if (!deleted) return false
        }
        _refreshSignal.tryEmit(Unit)
        return true
    }

    suspend fun deleteFileAsync(file: DriveFile): Boolean {
        val tdClient = client ?: run {
            _actionError.tryEmit("Telegram client not ready")
            return false
        }
        return suspendCancellableCoroutine { cont ->
            tdClient.send(TdApi.DeleteMessages(file.chatId, longArrayOf(file.messageId), true)) { res ->
                if (res is TdApi.Ok) {
                    if (cont.isActive) cont.resume(true) {}
                } else {
                    val msg = (res as? TdApi.Error)?.message ?: "Failed to delete ${file.name}"
                    _actionError.tryEmit(msg)
                    if (cont.isActive) cont.resume(false) {}
                }
            }
        }
    }

    suspend fun deleteFilesBatchAsync(files: List<DriveFile>): List<DriveFile> {
        val tdClient = client ?: run {
            _actionError.tryEmit("Telegram client not ready")
            return files
        }
        val failed = mutableListOf<DriveFile>()
        val byChat = files.groupBy { it.chatId }
        for ((chatId, chatFiles) in byChat) {
            val chunks = chatFiles.chunked(100)
            for ((idx, chunk) in chunks.withIndex()) {
                if (idx > 0) delay(200L)
                val msgIds = chunk.map { it.messageId }.toLongArray()
                val ok = suspendCancellableCoroutine<Boolean> { cont ->
                    tdClient.send(TdApi.DeleteMessages(chatId, msgIds, true)) { res ->
                        if (res is TdApi.Ok) {
                            if (cont.isActive) cont.resume(true) {}
                        } else {
                            val msg = (res as? TdApi.Error)?.message ?: "Failed to delete ${chunk.size} files"
                            _actionError.tryEmit(msg)
                            if (cont.isActive) cont.resume(false) {}
                        }
                    }
                }
                if (!ok) failed.addAll(chunk)
            }
        }
        return failed
    }

    fun copyOrMoveFile(file: DriveFile, targetChatId: Long, isMove: Boolean) {
        scope.launch { copyOrMoveFileAsync(file, targetChatId, isMove) }
    }

    fun deleteFile(file: DriveFile) {
        scope.launch { deleteFileAsync(file) }
    }

    fun clearCache() {
        client?.send(TdApi.OptimizeStorage(0L, 0, 0, 0, emptyArray(), longArrayOf(), longArrayOf(), false, 20)) {
            refreshCacheSize()
        }
    }

    fun refreshCacheSize() {
        client?.send(TdApi.GetStorageStatisticsFast()) { res ->
            if (res is TdApi.StorageStatisticsFast) {
                _cacheSizeBytes.value = res.filesSize
            }
        }
    }

    private fun handleFileUpdate(file: TdApi.File) {
        val now = System.currentTimeMillis()
        val matching = _transfers.value.firstOrNull { it.fileId == file.id && it.status == TransferStatus.ACTIVE }
            ?: return

        val currentBytes = if (matching.isUpload) file.remote.uploadedSize else file.local.downloadedSize
        val done = if (matching.isUpload) file.remote.isUploadingCompleted else file.local.isDownloadingCompleted

        if (done) {
            if (!matching.isUpload) {
                val destName = pendingDownloadNames.remove(file.id) ?: matching.name
                saveToDownloads(file.local.path, destName)
                if (file.local.path.isNotBlank()) {
                    _downloadedFilePaths.tryEmit(file.id to file.local.path)
                }
                removeTransfer(matching.id)
            } else {
                // Keep upload ACTIVE until UpdateMessageSendSucceeded finalizes the message
                _transfers.update { list ->
                    list.map { item ->
                        if (item.id != matching.id) item
                        else item.copy(transferredBytes = item.totalBytes, speedBytesPerSec = 0L)
                    }
                }
            }
            return
        }

        val prev = fileProgressSpeed[file.id]
        val speed = if (prev != null && (now - prev.second) >= 250L) {
            val deltaBytes = (currentBytes - prev.first).coerceAtLeast(0L)
            val deltaMs = (now - prev.second).coerceAtLeast(1L)
            val instant = (deltaBytes * 1000L) / deltaMs
            fileProgressSpeed[file.id] = currentBytes to now
            if (matching.speedBytesPerSec > 0L) {
                (matching.speedBytesPerSec * 0.6 + instant * 0.4).toLong()
            } else instant
        } else {
            if (prev == null) fileProgressSpeed[file.id] = currentBytes to now
            matching.speedBytesPerSec
        }

        _transfers.update { list ->
            list.map { item ->
                if (item.id != matching.id) item
                else item.copy(transferredBytes = currentBytes, speedBytesPerSec = speed)
            }
        }
    }

    private fun removeTransfer(id: String) {
        var removedFileId = 0
        _transfers.update { list ->
            val target = list.firstOrNull { it.id == id }
            if (target != null) removedFileId = target.fileId
            list.filterNot { it.id == id }
        }
        if (removedFileId != 0) fileProgressSpeed.remove(removedFileId)
        cancelledTransferIds.remove(id)
    }

    private fun removeTransferByFileId(fileId: Int, isUpload: Boolean) {
        _transfers.update { list ->
            list.filterNot { it.fileId == fileId && it.isUpload == isUpload }
        }
        if (fileId != 0) fileProgressSpeed.remove(fileId)
    }

    private fun saveToDownloads(sourcePath: String, fileName: String) {
        if (sourcePath.isBlank()) return
        val safeName = sanitizeFileName(fileName)
        val treeUriStr = customDownloadTreeUri
        scope.launch {
            val src = File(sourcePath)
            if (!src.exists()) return@launch
            if (treeUriStr.isNotBlank()) {
                try {
                    val tree = DocumentFile.fromTreeUri(context, Uri.parse(treeUriStr))
                    if (tree != null && tree.canWrite()) {
                        val ext = safeName.substringAfterLast('.', "").lowercase()
                        val mime = if (ext.isNotBlank()) {
                            android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
                        } else "application/octet-stream"
                        val docFile = tree.createFile(mime, safeName)
                        if (docFile != null) {
                            context.contentResolver.openOutputStream(docFile.uri)?.use { out ->
                                src.inputStream().use { inp -> inp.copyTo(out) }
                            }
                            refreshDownloadFolderIndex()
                            return@launch
                        }
                    }
                } catch (_: Throwable) {}
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TeleDrive")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { out ->
                        src.inputStream().use { inp -> inp.copyTo(out) }
                    }
                }
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "TeleDrive")
                dir.mkdirs()
                val dest = File(dir, safeName)
                if (!dest.canonicalPath.startsWith(dir.canonicalPath + File.separator)) return@launch
                src.copyTo(dest, overwrite = true)
            }
            refreshDownloadFolderIndex()
        }
    }

    private fun queryUriMeta(uri: Uri): Pair<String, Long> {
        var name = "file_${System.currentTimeMillis()}"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }
}
