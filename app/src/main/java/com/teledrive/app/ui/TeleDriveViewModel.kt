package com.teledrive.app.ui

import android.app.Application
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.teledrive.app.data.CryptoVault
import com.teledrive.app.data.OtaState
import com.teledrive.app.data.OtaUpdater
import com.teledrive.app.data.SettingsStore
import com.teledrive.app.data.TelegramRepository
import com.teledrive.app.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UndoAction(
    val label: String,
    val restore: () -> Unit
)

class TeleDriveViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val vaultPrefs = application.getSharedPreferences("teledrive_vault", Context.MODE_PRIVATE)
    private val repo = TelegramRepository.getInstance(application)
    private val otaUpdater = OtaUpdater(application)

    private val _otaState = MutableStateFlow<OtaState>(OtaState.Idle)
    val otaState: StateFlow<OtaState> = _otaState.asStateFlow()

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val authStep: StateFlow<AuthStep> = repo.authStep
    val authError: StateFlow<String?> = repo.authError
    val passwordHint: StateFlow<String> = repo.passwordHint
    val actionError: SharedFlow<String> = repo.actionError
    val userProfile: StateFlow<UserProfile> = repo.userProfile
    val spaces: StateFlow<List<DriveSpace>> = repo.spaces
    val transfers: StateFlow<List<TransferItem>> = repo.transfers
    val cacheSizeBytes: StateFlow<Long> = repo.cacheSizeBytes
    val isLoggingOut: StateFlow<Boolean> = repo.isLoggingOut

    private val _activeChatId = MutableStateFlow<Long?>(null)
    val activeChatId: StateFlow<Long?> = _activeChatId.asStateFlow()

    private val _isStarredView = MutableStateFlow(false)
    val isStarredView: StateFlow<Boolean> = _isStarredView.asStateFlow()

    private val _layout = MutableStateFlow(DriveLayout.LIST)
    val layout: StateFlow<DriveLayout> = _layout.asStateFlow()

    private val _selectedTab = MutableStateFlow<FileType?>(null)
    val selectedTab: StateFlow<FileType?> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _files = MutableStateFlow<List<DriveFile>>(emptyList())
    val files: StateFlow<List<DriveFile>> = _files.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _totalFileCount = MutableStateFlow<Int?>(null)
    val totalFileCount: StateFlow<Int?> = _totalFileCount.asStateFlow()

    val downloadFolderFiles: StateFlow<Map<String, android.net.Uri>> = repo.downloadFolderFiles

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _vaultFiles = MutableStateFlow<List<DriveFile>>(emptyList())
    val vaultFiles: StateFlow<List<DriveFile>> = _vaultFiles.asStateFlow()

    private val _vaultLoading = MutableStateFlow(false)
    val vaultLoading: StateFlow<Boolean> = _vaultLoading.asStateFlow()

    private val _vaultBusy = MutableStateFlow(false)
    val vaultBusy: StateFlow<Boolean> = _vaultBusy.asStateFlow()

    private val _vaultChecking = MutableStateFlow(false)
    val vaultChecking: StateFlow<Boolean> = _vaultChecking.asStateFlow()

    private val _vaultHasCloudPassword = MutableStateFlow(false)
    val vaultHasCloudPassword: StateFlow<Boolean> = _vaultHasCloudPassword.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(CryptoVault.hasAppLockPin(vaultPrefs))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _appLocked = MutableStateFlow(CryptoVault.hasAppLockPin(vaultPrefs))
    val appLocked: StateFlow<Boolean> = _appLocked.asStateFlow()

    private val _showOptionalAppLockPrompt = MutableStateFlow(false)
    val showOptionalAppLockPrompt: StateFlow<Boolean> = _showOptionalAppLockPrompt.asStateFlow()

    private var appUnlockedInSession = false
    private var pendingOptionalAppLockAfterLogin = false
    private var backupMonitorJob: Job? = null
    private val backupPrefs = application.getSharedPreferences("teledrive_backup_ids", Context.MODE_PRIVATE)
    private val _backupBatchTotal = MutableStateFlow(0)
    val backupBatchTotal: StateFlow<Int> = _backupBatchTotal.asStateFlow()
    private val _backupBatchDone = MutableStateFlow(0)
    val backupBatchDone: StateFlow<Int> = _backupBatchDone.asStateFlow()

    private var activeVaultPassword: String? = null
    private var vaultFailedAttempts: Int = 0
    private var vaultLockoutUntilMs: Long = 0L

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    private val _undoAction = MutableStateFlow<UndoAction?>(null)
    val undoAction: StateFlow<UndoAction?> = _undoAction.asStateFlow()
    private var undoCommitJob: Job? = null
    private var pendingUndoCommit: (() -> Unit)? = null
    private var filesLoadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var prefetchJob: Job? = null
    private var refreshJob: Job? = null
    private var cachedSpacePool: List<DriveFile> = emptyList()
    private val chatCursors = mutableMapOf<Long, Long>()
    private val chatHasMore = mutableMapOf<Long, Boolean>()

    init {
        val current = _settings.value
        repo.setDataSaver(current.dataSaver)
        repo.setMarkerTag(current.markerTag)
        repo.setDownloadTreeUri(current.downloadTreeUri)
        repo.init(current.customApiId, current.customApiHash)

        viewModelScope.launch {
            var wasReady = false
            var checkedUpdatesOnLaunch = false
            repo.authStep.collect { step ->
                if (step == AuthStep.READY) {
                    wasReady = true
                    if (!checkedUpdatesOnLaunch) {
                        checkedUpdatesOnLaunch = true
                        checkForUpdates(silent = true)
                    }
                    startBackupMonitorIfNeeded()
                    viewModelScope.launch {
                        val hasCloudLock = repo.syncCloudAppLock()
                        _appLockEnabled.value = hasCloudLock
                        if (hasCloudLock && !appUnlockedInSession) {
                            _appLocked.value = true
                        } else if (!hasCloudLock && pendingOptionalAppLockAfterLogin) {
                            pendingOptionalAppLockAfterLogin = false
                            _showOptionalAppLockPrompt.value = true
                        }
                    }
                } else if (wasReady) {
                    wasReady = false
                    filesLoadJob?.cancel()
                    loadMoreJob?.cancel()
                    prefetchJob?.cancel()
                    refreshJob?.cancel()
                    undoCommitJob?.cancel()
                    pendingUndoCommit = null
                    _undoAction.value = null
                    _files.value = emptyList()
                    _activeChatId.value = null
                    _isStarredView.value = false
                    lockVault()
                    _searchQuery.value = ""
                    cachedSpacePool = emptyList()
                    chatCursors.clear()
                    chatHasMore.clear()
                    _isLoading.value = false
                    _isLoadingMore.value = false
                }
            }
        }
        viewModelScope.launch {
            spaces.collect { list ->
                if (list.isNotEmpty() && _files.value.isEmpty() && _searchQuery.value.isBlank()) {
                    loadInitialFiles()
                }
            }
        }
        viewModelScope.launch {
            repo.downloadedFilePaths.collect { (fileId, path) ->
                _files.value = _files.value.map { item ->
                    if (item.fileId == fileId) {
                        item.copy(
                            localPath = path,
                            thumbPath = if (item.type == FileType.PHOTO && item.thumbPath.isNullOrBlank()) path else item.thumbPath
                        )
                    } else item
                }
            }
        }
        viewModelScope.launch {
            repo.deletedMessages.collect { (chatId, msgIds) ->
                val before = _files.value
                val after = before.filterNot { it.chatId == chatId && it.messageId in msgIds }
                val removedCount = before.size - after.size
                if (removedCount > 0) {
                    _files.value = after
                    adjustTotalCount(-removedCount)
                    cachedSpacePool = emptyList()
                }
            }
        }
        viewModelScope.launch {
            repo.completedBackupKeys.collect { key ->
                val done = backupPrefs.getStringSet("done_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
                if (done.add(key)) {
                    backupPrefs.edit().putStringSet("done_ids", done).apply()
                }
                _backupBatchDone.value += 1
            }
        }
        viewModelScope.launch {
            repo.refreshSignal.collect {
                cachedSpacePool = emptyList()
                refreshJob?.cancel()
                refreshJob = viewModelScope.launch {
                    delay(400L)
                    if (_searchQuery.value.isBlank()) {
                        loadInitialFiles(clearFirst = false, silent = true)
                    } else {
                        performFuzzySearch(_searchQuery.value.trim(), silent = true)
                    }
                }
            }
        }
    }

    fun toggleTheme() {
        val updated = _settings.value.copy(darkMode = !_settings.value.darkMode)
        _settings.value = updated
        settingsStore.save(updated)
    }

    fun updateSettings(updated: AppSettings) {
        val prev = _settings.value
        _settings.value = updated
        settingsStore.save(updated)
        repo.setDataSaver(updated.dataSaver)
        repo.setMarkerTag(updated.markerTag)
        repo.setDownloadTreeUri(updated.downloadTreeUri)
        cachedSpacePool = emptyList()
        if (prev.markerTag != updated.markerTag) {
            repo.refreshSpaces()
        }
        val onlyDownloadFolderChanged = prev.onlyApkUploads == updated.onlyApkUploads &&
            prev.markerTag == updated.markerTag &&
            prev.originalQuality == updated.originalQuality &&
            prev.dataSaver == updated.dataSaver &&
            prev.darkMode == updated.darkMode
        if (!onlyDownloadFolderChanged) {
            if (_searchQuery.value.isBlank()) {
                loadInitialFiles()
            } else {
                setSearchQuery(_searchQuery.value)
            }
        }
    }

    fun setLayout(mode: DriveLayout) {
        _layout.value = mode
    }

    fun setTab(type: FileType?) {
        _selectedTab.value = type
    }

    fun setSearchQuery(query: String) {
        val safeQuery = com.teledrive.app.data.CryptoVault.sanitizeInput(query, maxLen = 100)
        _searchQuery.value = safeQuery
        loadMoreJob?.cancel()
        filesLoadJob?.cancel()
        filesLoadJob = viewModelScope.launch {
            delay(200L)
            if (safeQuery.isBlank()) {
                loadInitialFilesInternal(clearFirst = true)
            } else {
                performFuzzySearch(safeQuery)
            }
        }
    }

    private suspend fun performFuzzySearch(query: String, silent: Boolean = false) {
        val targetChats = _activeChatId.value?.let { listOf(it) } ?: spaces.value.map { it.id }
        if (targetChats.isEmpty()) return

        val startMs = System.currentTimeMillis()
        if (!silent) {
            _files.value = emptyList()
            _isLoading.value = true
        }

        val s = _settings.value
        if (cachedSpacePool.isEmpty()) {
            val pool = mutableListOf<DriveFile>()
            for (cid in targetChats) {
                pool.addAll(
                    repo.fetchMessages(
                        chatId = cid,
                        fromMessageId = 0L,
                        limit = 80,
                        query = "",
                        onlyApkUploads = s.onlyApkUploads,
                        markerTag = s.markerTag
                    )
                )
            }
            cachedSpacePool = pool.distinctBy { it.chatId to it.messageId }
        }

        val serverHits = mutableListOf<DriveFile>()
        for (cid in targetChats) {
            serverHits.addAll(
                repo.fetchMessages(
                    chatId = cid,
                    fromMessageId = 0L,
                    limit = 20,
                    query = query,
                    onlyApkUploads = s.onlyApkUploads,
                    markerTag = s.markerTag
                )
            )
        }

        val combined = (cachedSpacePool + serverHits).distinctBy { it.chatId to it.messageId }
        val scored = combined.mapNotNull { file ->
            val score = fuzzyMatchScore(file, query)
            if (score > 0) file to score else null
        }.sortedWith(compareByDescending<Pair<DriveFile, Int>> { it.second }.thenByDescending { it.first.dateSeconds })
            .map { it.first }

        if (!silent) {
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed < 260L) delay(260L - elapsed)
        }

        _files.value = scored
        if (!silent) _isLoading.value = false
    }

    private fun fuzzyMatchScore(file: DriveFile, rawQuery: String): Int {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return 1
        val name = file.name.lowercase()
        val desc = file.description.lowercase()
        if (name.contains(q)) return 100
        if (desc.contains(q)) return 85

        val tokens = (name + " " + desc)
            .split(Regex("""[\s._\-/]+"""))
            .filter { it.isNotBlank() }

        // Subsequence check (characters in order)
        if (q.length >= 2 && isSubsequence(q, name)) return 65

        // Edit distance <= 2 against any token or prefix of token
        var bestDist = Int.MAX_VALUE
        for (tok in tokens) {
            val candidate = if (tok.length > q.length + 2) tok.take(q.length + 1) else tok
            val d = levenshtein(q, candidate)
            if (d < bestDist) bestDist = d
            if (tok.length > q.length) {
                val dPrefix = levenshtein(q, tok.take(q.length))
                if (dPrefix < bestDist) bestDist = dPrefix
            }
        }
        val maxAllowed = when {
            q.length <= 3 -> 1
            else -> 2
        }
        return if (bestDist <= maxAllowed) 50 - bestDist * 10 else 0
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var i = 0
        for (ch in haystack) {
            if (i < needle.length && ch == needle[i]) i++
        }
        return i == needle.length
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }

    fun selectSpace(chatId: Long?) {
        _isStarredView.value = false
        _activeChatId.value = chatId
        cachedSpacePool = emptyList()
        chatCursors.clear()
        chatHasMore.clear()
        if (_searchQuery.value.isBlank()) {
            loadInitialFiles(clearFirst = true)
        } else {
            setSearchQuery(_searchQuery.value)
        }
    }

    fun selectStarredView() {
        _isStarredView.value = true
        _activeChatId.value = null
        cachedSpacePool = emptyList()
        chatCursors.clear()
        chatHasMore.clear()
        if (_searchQuery.value.isBlank()) {
            loadInitialFiles(clearFirst = true)
        } else {
            setSearchQuery(_searchQuery.value)
        }
    }

    fun loadInitialFiles(clearFirst: Boolean = false, silent: Boolean = false) {
        loadMoreJob?.cancel()
        if (!silent) {
            prefetchJob?.cancel()
        }
        filesLoadJob?.cancel()
        filesLoadJob = viewModelScope.launch {
            loadInitialFilesInternal(clearFirst, silent)
        }
    }

    private suspend fun loadInitialFilesInternal(clearFirst: Boolean, silent: Boolean = false) {
        val targetChats = _activeChatId.value?.let { listOf(it) } ?: spaces.value.map { it.id }
        if (targetChats.isEmpty()) return

        val startMs = System.currentTimeMillis()
        if (clearFirst) {
            _files.value = emptyList()
            _totalFileCount.value = null
        }
        if (!silent) {
            _isLoading.value = true
        }
        val s = _settings.value
        val q = _searchQuery.value.trim()
        val allLoaded = mutableListOf<DriveFile>()
        val oldestFreshByChat = mutableMapOf<Long, Long>()
        val preserveCursors = silent && !clearFirst && _files.value.isNotEmpty()
        if (!preserveCursors) {
            chatCursors.clear()
            chatHasMore.clear()
        }
        val initialBatchLimit = if (preserveCursors) 50 else 500
        for (cid in targetChats) {
            val batch = repo.fetchMessages(
                chatId = cid,
                fromMessageId = 0L,
                limit = initialBatchLimit,
                query = q,
                onlyApkUploads = s.onlyApkUploads,
                markerTag = s.markerTag
            )
            if (batch.isNotEmpty()) {
                val oldest = batch.minOf { it.messageId }
                oldestFreshByChat[cid] = oldest
                if (!preserveCursors) {
                    chatCursors[cid] = oldest
                    chatHasMore[cid] = batch.size >= initialBatchLimit
                } else if (!chatCursors.containsKey(cid)) {
                    chatCursors[cid] = oldest
                    chatHasMore[cid] = batch.size >= initialBatchLimit
                }
            } else if (!preserveCursors) {
                chatHasMore[cid] = false
            }
            allLoaded.addAll(batch)
        }
        if (clearFirst) {
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed < 380L) delay(380L - elapsed)
        }
        val freshSorted = allLoaded
            .distinctBy { it.chatId to it.messageId }
            .sortedByDescending { it.dateSeconds }

        if (preserveCursors) {
            val existingOlder = _files.value.filter { old ->
                val cutoff = oldestFreshByChat[old.chatId]
                cutoff != null && old.messageId < cutoff
            }
            _files.value = (freshSorted + existingOlder)
                .distinctBy { it.chatId to it.messageId }
                .sortedByDescending { it.dateSeconds }
        } else {
            _files.value = freshSorted
        }
        if (!silent) {
            _isLoading.value = false
        }
        if (q.isBlank()) {
            var sum = 0
            var allKnown = true
            for (cid in targetChats) {
                val c = repo.fetchSpaceFileCount(cid, s.onlyApkUploads, s.markerTag)
                if (c != null) sum += c else allKnown = false
            }
            _totalFileCount.value = if (allKnown) maxOf(sum, _files.value.size) else null

            if (!silent && targetChats.any { chatHasMore[it] == true }) {
                prefetchJob?.cancel()
                prefetchJob = viewModelScope.launch {
                    prefetchRemainingPages(targetChats, s)
                }
            } else if (!targetChats.any { chatHasMore[it] == true }) {
                _totalFileCount.value = _files.value.size
            }
        } else {
            _totalFileCount.value = null
        }
    }

    private suspend fun prefetchRemainingPages(targetChats: List<Long>, s: AppSettings) {
        val maxPrefetchTotal = 2000
        while (_files.value.size < maxPrefetchTotal) {
            kotlinx.coroutines.yield()
            val chatsToFetch = targetChats.filter { chatHasMore[it] == true }
            if (chatsToFetch.isEmpty()) break

            val fetched = mutableListOf<DriveFile>()
            for (cid in chatsToFetch) {
                val cursor = chatCursors[cid] ?: continue
                val more = repo.fetchMessages(
                    chatId = cid,
                    fromMessageId = cursor,
                    limit = 100,
                    query = "",
                    onlyApkUploads = s.onlyApkUploads,
                    markerTag = s.markerTag
                )
                if (more.isNotEmpty()) {
                    val oldest = more.minOf { it.messageId }
                    if (oldest >= cursor) {
                        chatHasMore[cid] = false
                    } else {
                        chatCursors[cid] = oldest
                        chatHasMore[cid] = more.size >= 100
                        fetched.addAll(more)
                    }
                } else {
                    chatHasMore[cid] = false
                }
            }
            if (fetched.isNotEmpty()) {
                val latest = _files.value
                val existingKeys = latest.map { it.chatId to it.messageId }.toHashSet()
                val unique = fetched.filter { (it.chatId to it.messageId) !in existingKeys }
                if (unique.isNotEmpty()) {
                    _files.value = (latest + unique).sortedByDescending { it.dateSeconds }
                }
            } else {
                break
            }
            delay(50L)
        }
        if (targetChats.none { chatHasMore[it] == true }) {
            _totalFileCount.value = _files.value.size
        }
    }

    fun loadMoreFiles() {
        if (_isLoadingMore.value || _isLoading.value) return
        val current = _files.value
        if (current.isEmpty()) return

        val targetChats = _activeChatId.value?.let { listOf(it) } ?: spaces.value.map { it.id }
        val chatsToFetch = targetChats.filter { chatHasMore[it] != false }
        if (chatsToFetch.isEmpty()) return

        loadMoreJob = viewModelScope.launch {
            _isLoadingMore.value = true
            try {
                val s = _settings.value
                val q = _searchQuery.value.trim()
                val fetched = mutableListOf<DriveFile>()
                for (cid in chatsToFetch) {
                    val cursor = chatCursors[cid]
                        ?: current.filter { it.chatId == cid }.minOfOrNull { it.messageId }
                        ?: 0L
                    val more = repo.fetchMessages(
                        chatId = cid,
                        fromMessageId = cursor,
                        limit = 500,
                        query = q,
                        onlyApkUploads = s.onlyApkUploads,
                        markerTag = s.markerTag
                    )
                    if (more.isNotEmpty()) {
                        val oldest = more.minOf { it.messageId }
                        chatCursors[cid] = if (cursor == 0L) oldest else minOf(cursor, oldest)
                        chatHasMore[cid] = more.size >= 500
                        fetched.addAll(more)
                    } else {
                        chatHasMore[cid] = false
                    }
                }
                if (fetched.isNotEmpty()) {
                    val latest = _files.value
                    val existingKeys = latest.map { it.chatId to it.messageId }.toHashSet()
                    val unique = fetched.filter { (it.chatId to it.messageId) !in existingKeys }
                    if (unique.isNotEmpty()) {
                        _files.value = (latest + unique).sortedByDescending { it.dateSeconds }
                    }
                }
            } finally {
                _isLoadingMore.value = false
            }
        }
    }

    fun preparePendingUploads(uris: List<Uri>): List<PendingUpload> {
        return uris.map { repo.buildPendingUpload(it) }
    }

    fun startUploads(items: List<PendingUpload>, description: String) {
        _uploadError.value = null
        val targetChat = _activeChatId.value
            ?: spaces.value.firstOrNull { it.isSavedMessages }?.id
            ?: spaces.value.firstOrNull()?.id
            ?: return
        val s = _settings.value
        repo.enqueueUploads(
            items = items,
            chatId = targetChat,
            description = description,
            markerTag = s.markerTag,
            originalQuality = s.originalQuality,
            onValidationError = { err -> _uploadError.value = err }
        )
    }

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun downloadFile(file: DriveFile) = repo.downloadFile(file)

    fun pauseTransfer(item: TransferItem) = repo.pauseTransfer(item)

    fun resumeTransfer(item: TransferItem) = repo.resumeTransfer(item)

    fun pauseAllDownloads() = repo.pauseAllDownloads()

    fun resumeAllDownloads() = repo.resumeAllDownloads()

    fun cancelTransfer(item: TransferItem) = repo.cancelTransfer(item)

    fun cancelAllTransfers() = repo.cancelAllTransfers()

    fun batchDownload(files: List<DriveFile>) {
        files.forEach { repo.downloadFile(it) }
    }

    fun deleteFromDevice(files: List<DriveFile>) {
        if (files.isEmpty()) return
        val keys = files.map { it.chatId to it.messageId }.toHashSet()
        repo.deleteFromDevice(files)
        _files.value = _files.value.map { item ->
            if ((item.chatId to item.messageId) in keys) item.copy(localPath = null) else item
        }
    }

    fun toggleStar(file: DriveFile) {
        batchToggleStar(listOf(file), !file.isStarred)
    }

    fun batchToggleStar(files: List<DriveFile>, star: Boolean) {
        if (files.isEmpty()) return
        val keys = files.map { it.chatId to it.messageId }.toHashSet()
        _files.value = _files.value.map { item ->
            if ((item.chatId to item.messageId) in keys) item.copy(isStarred = star) else item
        }
        viewModelScope.launch {
            repo.toggleStarredAsync(files, star, _settings.value.markerTag)
        }
    }

    fun getTelegramLink(file: DriveFile, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val link = repo.fetchMessageLink(file)
            onResult(link)
        }
    }

    private fun adjustTotalCount(delta: Int) {
        val currentTotal = _totalFileCount.value ?: return
        _totalFileCount.value = maxOf(0, currentTotal + delta, _files.value.size)
    }

    private fun mergeRestoreFiles(items: List<DriveFile>) {
        if (items.isEmpty()) return
        val current = _files.value
        val existingKeys = current.map { it.chatId to it.messageId }.toHashSet()
        val toAdd = items.filter { (it.chatId to it.messageId) !in existingKeys }
        if (toAdd.isNotEmpty()) {
            _files.value = (current + toAdd).sortedByDescending { it.dateSeconds }
            adjustTotalCount(toAdd.size)
        }
    }

    fun batchDelete(files: List<DriveFile>) {
        if (files.isEmpty()) return
        val snapshot = files.toList()
        val keys = snapshot.map { it.chatId to it.messageId }.toHashSet()
        _files.value = _files.value.filterNot { (it.chatId to it.messageId) in keys }
        adjustTotalCount(-snapshot.size)
        cachedSpacePool = emptyList()
        scheduleUndo("Deleted ${snapshot.size} files", restore = { mergeRestoreFiles(snapshot) }) {
            viewModelScope.launch {
                val failed = repo.deleteFilesBatchAsync(snapshot)
                if (failed.isNotEmpty()) {
                    mergeRestoreFiles(failed)
                }
                cachedSpacePool = emptyList()
            }
        }
    }

    fun batchMove(files: List<DriveFile>, targetChatId: Long) {
        if (files.isEmpty()) return
        val snapshot = files.toList()
        val keys = snapshot.map { it.chatId to it.messageId }.toHashSet()
        val removedFromView = _activeChatId.value != null && _activeChatId.value != targetChatId
        if (removedFromView) {
            _files.value = _files.value.filterNot { (it.chatId to it.messageId) in keys }
            adjustTotalCount(-snapshot.size)
        }
        cachedSpacePool = emptyList()
        scheduleUndo("Moved ${snapshot.size} files", restore = {
            if (removedFromView) mergeRestoreFiles(snapshot)
        }) {
            viewModelScope.launch {
                snapshot.forEachIndexed { idx, f ->
                    if (idx > 0) delay(60L)
                    val ok = repo.copyOrMoveFileAsync(f, targetChatId, isMove = true)
                    if (!ok && removedFromView) {
                        mergeRestoreFiles(listOf(f))
                    }
                }
                cachedSpacePool = emptyList()
            }
        }
    }

    fun batchCopy(files: List<DriveFile>, targetChatId: Long) {
        if (files.isEmpty()) return
        val snapshot = files.toList()
        scheduleUndo("Copied ${snapshot.size} files", restore = {}) {
            viewModelScope.launch {
                snapshot.forEachIndexed { idx, f ->
                    if (idx > 0) delay(60L)
                    repo.copyOrMoveFileAsync(f, targetChatId, isMove = false)
                }
                cachedSpacePool = emptyList()
            }
        }
    }

    fun editFile(file: DriveFile, newName: String, newDesc: String) {
        val cleanName = newName.trim().ifBlank { file.name }
        val cleanDesc = newDesc.trim()
        _files.value = _files.value.map {
            if (it.messageId == file.messageId && it.chatId == file.chatId) {
                it.copy(name = cleanName, description = cleanDesc)
            } else it
        }
        cachedSpacePool = emptyList()
        repo.editFileCaption(file, cleanName, cleanDesc, _settings.value.markerTag)
    }

    fun copyOrMoveFile(file: DriveFile, targetChatId: Long, isMove: Boolean) {
        if (!isMove) {
            repo.copyOrMoveFile(file, targetChatId, false)
            return
        }
        _files.value = _files.value.filterNot { it.messageId == file.messageId && it.chatId == file.chatId }
        adjustTotalCount(-1)
        cachedSpacePool = emptyList()
        scheduleUndo("Moved ${file.name}", restore = { mergeRestoreFiles(listOf(file)) }) {
            viewModelScope.launch {
                if (!repo.copyOrMoveFileAsync(file, targetChatId, true)) {
                    mergeRestoreFiles(listOf(file))
                }
                cachedSpacePool = emptyList()
            }
        }
    }

    fun deleteFile(file: DriveFile) {
        _files.value = _files.value.filterNot { it.messageId == file.messageId && it.chatId == file.chatId }
        adjustTotalCount(-1)
        cachedSpacePool = emptyList()
        scheduleUndo("Deleted ${file.name}", restore = { mergeRestoreFiles(listOf(file)) }) {
            viewModelScope.launch {
                if (!repo.deleteFileAsync(file)) {
                    mergeRestoreFiles(listOf(file))
                }
                cachedSpacePool = emptyList()
            }
        }
    }

    private fun scheduleUndo(label: String, restore: () -> Unit, commit: () -> Unit) {
        undoCommitJob?.cancel()
        val prevCommit = pendingUndoCommit
        pendingUndoCommit = null
        prevCommit?.invoke()

        pendingUndoCommit = commit
        _undoAction.value = UndoAction(label) {
            undoCommitJob?.cancel()
            pendingUndoCommit = null
            _undoAction.value = null
            restore()
        }
        undoCommitJob = viewModelScope.launch {
            delay(3500L)
            val toCommit = pendingUndoCommit
            pendingUndoCommit = null
            _undoAction.value = null
            toCommit?.invoke()
        }
    }

    fun triggerUndo() {
        _undoAction.value?.restore?.invoke()
    }

    fun createChannel(title: String) {
        val clean = com.teledrive.app.data.CryptoVault.sanitizeInput(title, maxLen = 64)
        if (clean.isBlank()) return
        viewModelScope.launch {
            val created = repo.createPrivateChannel(clean, _settings.value.markerTag)
            if (created != null) {
                selectSpace(created.id)
            }
        }
    }

    fun renameFolder(chatId: Long, newTitle: String) {
        val clean = com.teledrive.app.data.CryptoVault.sanitizeInput(newTitle, maxLen = 64)
        if (clean.isBlank()) return
        repo.renameChannel(chatId, clean)
    }

    fun deleteFolder(chatId: Long) {
        repo.deleteChannel(chatId)
        if (_activeChatId.value == chatId) {
            selectSpace(null)
        }
    }

    fun clearCache() = repo.clearCache()

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _otaState.value = OtaState.Checking
            _otaState.value = otaUpdater.checkForUpdate(_settings.value.otaRepoOrUrl, silentIfCurrentOrError = silent)
        }
    }

    fun dismissOtaUpdate() {
        _otaState.value = OtaState.Idle
    }

    fun checkAppLockPin(pin: String): Boolean = CryptoVault.verifyAppLockPin(vaultPrefs, pin)

    fun completeAppUnlock() {
        appUnlockedInSession = true
        _appLocked.value = false
    }

    fun verifyAndUnlockApp(pin: String): Boolean {
        val ok = CryptoVault.verifyAppLockPin(vaultPrefs, pin)
        if (ok) {
            appUnlockedInSession = true
            _appLocked.value = false
        }
        return ok
    }

    fun lockAppNow() {
        if (_appLockEnabled.value) {
            appUnlockedInSession = false
            _appLocked.value = true
        }
    }

    fun setAppLockPin(pin: String) {
        CryptoVault.saveAppLockPin(vaultPrefs, pin)
        _appLockEnabled.value = true
        appUnlockedInSession = true
        _appLocked.value = false
        _showOptionalAppLockPrompt.value = false
        val payload = CryptoVault.exportAppLockPinHash(vaultPrefs)
        viewModelScope.launch {
            if (payload != null) repo.syncAppLockToCloud(payload)
        }
    }

    fun changeAppLockPin(oldPin: String, newPin: String): Boolean {
        if (!CryptoVault.verifyAppLockPin(vaultPrefs, oldPin)) return false
        setAppLockPin(newPin)
        return true
    }

    fun disableAppLock(oldPin: String): Boolean {
        if (!CryptoVault.verifyAppLockPin(vaultPrefs, oldPin)) return false
        CryptoVault.clearAppLockPin(vaultPrefs)
        _appLockEnabled.value = false
        _appLocked.value = false
        appUnlockedInSession = false
        viewModelScope.launch { repo.syncAppLockToCloud(null) }
        return true
    }

    fun forgotAppLockPinAndLogout() {
        CryptoVault.clearAppLockPin(vaultPrefs)
        _appLockEnabled.value = false
        _appLocked.value = false
        appUnlockedInSession = false
        pendingOptionalAppLockAfterLogin = true
        viewModelScope.launch {
            repo.syncAppLockToCloud(null)
            logOut()
        }
    }

    fun dismissOptionalAppLockPrompt() {
        _showOptionalAppLockPrompt.value = false
    }

    fun toggleAutoBackup(enabled: Boolean) {
        val cur = _settings.value
        val startedAt = if (enabled && cur.backupStartedAtSec == 0L) System.currentTimeMillis() / 1000L else cur.backupStartedAtSec
        updateSettings(cur.copy(backupEnabled = enabled, backupStartedAtSec = startedAt))
        if (!enabled) {
            repo.cancelBackupTransfers(null)
            _backupBatchTotal.value = 0
            _backupBatchDone.value = 0
        } else {
            startBackupMonitorIfNeeded()
        }
    }

    fun addBackupFolder(folderName: String) {
        val clean = folderName.trim()
        if (clean.isBlank()) return
        val cur = _settings.value
        updateSettings(
            cur.copy(
                backupAllFolders = cur.backupAllFolders + clean,
                backupFolders = cur.backupFolders + clean
            )
        )
        startBackupMonitorIfNeeded()
    }

    fun toggleBackupFolder(folderName: String) {
        val cur = _settings.value
        val turningOff = folderName in cur.backupFolders
        val next = if (turningOff) cur.backupFolders - folderName else cur.backupFolders + folderName
        updateSettings(cur.copy(backupAllFolders = cur.backupAllFolders + folderName, backupFolders = next))
        if (turningOff) {
            repo.cancelBackupTransfers(folderName)
        } else {
            startBackupMonitorIfNeeded()
        }
    }

    fun removeBackupFolder(folderName: String) {
        val cur = _settings.value
        updateSettings(
            cur.copy(
                backupAllFolders = cur.backupAllFolders - folderName,
                backupFolders = cur.backupFolders - folderName
            )
        )
        repo.cancelBackupTransfers(folderName)
    }

    fun setBackupDestination(chatId: Long) {
        val cur = _settings.value
        updateSettings(cur.copy(backupChatId = chatId))
    }

    fun setBackupNetworkMode(mode: String) {
        val cur = _settings.value
        updateSettings(cur.copy(backupNetworkMode = mode))
        if (!repo.isNetworkAllowedForBackup(mode)) {
            repo.cancelBackupTransfers(null)
            _backupBatchTotal.value = 0
            _backupBatchDone.value = 0
        } else {
            startBackupMonitorIfNeeded()
        }
    }

    private fun startBackupMonitorIfNeeded() {
        backupMonitorJob?.cancel()
        if (!_settings.value.backupEnabled || authStep.value != AuthStep.READY) return
        backupMonitorJob = viewModelScope.launch {
            while (true) {
                val cfg = _settings.value
                if (!cfg.backupEnabled || authStep.value != AuthStep.READY) break
                if (cfg.backupFolders.isNotEmpty() && repo.isNetworkAllowedForBackup(cfg.backupNetworkMode)) {
                    scanNewMediaForBackup(cfg)
                } else {
                    repo.cancelBackupTransfers(null)
                }
                delay(15_000L)
            }
        }
    }

    private suspend fun scanNewMediaForBackup(cfg: AppSettings) = withContext(Dispatchers.IO) {
        val targetChatId = cfg.backupChatId.takeIf { it != 0L }
            ?: spaces.value.firstOrNull { it.isSavedMessages }?.id
            ?: spaces.value.firstOrNull()?.id
            ?: return@withContext
        val watched = cfg.backupFolders.map { it.lowercase() }.toSet()
        val backedUp = backupPrefs.getStringSet("done_ids", emptySet()) ?: emptySet()
        val inFlightKeys = repo.transfers.value
            .filter { it.isUpload && it.id.startsWith("backup_up_") }
            .map { it.id.substringAfter("|", "") }
            .filter { it.isNotEmpty() }
            .toSet()
        val newItems = mutableListOf<PendingUpload>()

        val collections = listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI to FileType.PHOTO,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI to FileType.VIDEO
        )
        val resolver = getApplication<Application>().contentResolver
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME
        )

        for ((uri, fType) in collections) {
            runCatching {
                resolver.query(
                    uri,
                    projection,
                    null,
                    null,
                    "${MediaStore.MediaColumns.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                    val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val key = "${fType.name}_$id"
                        if (key in backedUp || key in inFlightKeys) continue
                        val bucket = cursor.getString(bucketCol)?.lowercase().orEmpty()
                        if (bucket !in watched) continue
                        val size = cursor.getLong(sizeCol)
                        if (size <= 0L) continue
                        val name = cursor.getString(nameCol) ?: "media_$id"
                        val itemUri = ContentUris.withAppendedId(uri, id)
                        val safeFolder = bucket.replace("|", "_")
                        newItems.add(PendingUpload(id = "backup_up_${safeFolder}|$key", uri = itemUri, name = name, sizeBytes = size, type = fType))
                    }
                }
            }
        }

        val remainingCount = inFlightKeys.size + newItems.size
        if (remainingCount == 0) {
            _backupBatchDone.value = 0
            _backupBatchTotal.value = 0
        } else {
            _backupBatchTotal.value = _backupBatchDone.value + remainingCount
        }

        if (newItems.isNotEmpty()) {
            repo.enqueueUploads(
                items = newItems,
                chatId = targetChatId,
                description = "",
                markerTag = cfg.markerTag,
                originalQuality = cfg.originalQuality,
                idPrefix = "backup_up_",
                onValidationError = {}
            )
        }
    }

    fun installOtaUpdate(apkUrl: String) {
        viewModelScope.launch {
            _otaState.value = OtaState.Downloading(0f)
            val res = otaUpdater.downloadAndInstall(apkUrl) { pct ->
                _otaState.value = OtaState.Downloading(pct)
            }
            if (res.isFailure) {
                _otaState.value = OtaState.Error(res.exceptionOrNull()?.message ?: "Install failed")
            } else {
                _otaState.value = OtaState.Idle
            }
        }
    }

    fun saveApiAndProceed(apiId: String, apiHash: String) {
        val updated = _settings.value.copy(customApiId = apiId.trim(), customApiHash = apiHash.trim())
        _settings.value = updated
        settingsStore.save(updated)
        repo.saveApiAndProceed(apiId, apiHash)
    }

    fun backToApiSetup() = repo.backToApiSetup()
    fun backToPhone() = repo.backToPhoneInput()
    fun getTdClient() = repo.getTdClient()
    fun sendPhone(phone: String) = repo.sendPhoneNumber(phone)
    fun verifyCode(code: String) = repo.verifyCode(code)
    fun verifyPassword(password: String) = repo.verifyPassword(password)
    fun logOut() = repo.logOut()
    fun refreshDownloadFolderIndex() = repo.refreshDownloadFolderIndex()

    fun hasVaultPassword(context: android.content.Context): Boolean {
        val prefs = context.getSharedPreferences("teledrive_vault", android.content.Context.MODE_PRIVATE)
        return com.teledrive.app.data.CryptoVault.hasVaultPassword(prefs)
    }

    fun vaultLockoutRemainingSeconds(): Int {
        val rem = vaultLockoutUntilMs - System.currentTimeMillis()
        return if (rem > 0L) ((rem + 999L) / 1000L).toInt() else 0
    }

    fun setupVaultPassword(context: android.content.Context, password: String) {
        val prefs = context.getSharedPreferences("teledrive_vault", android.content.Context.MODE_PRIVATE)
        com.teledrive.app.data.CryptoVault.saveVaultPassword(prefs, password)
        _vaultHasCloudPassword.value = true
        activeVaultPassword = password
        _vaultUnlocked.value = true
        val exported = com.teledrive.app.data.CryptoVault.exportVaultPasswordHash(prefs)
        if (!exported.isNullOrBlank()) {
            viewModelScope.launch {
                repo.syncVaultPasswordToCloud(exported)
            }
        }
        refreshVaultFiles()
    }

    fun prepareVaultOpen(context: android.content.Context) {
        if (_vaultUnlocked.value) return
        viewModelScope.launch {
            _vaultChecking.value = true
            val synced = repo.syncCloudVaultLock()
            _vaultHasCloudPassword.value = hasVaultPassword(context) || synced
            _vaultChecking.value = false
        }
    }

    fun changeVaultPassword(
        context: android.content.Context,
        currentPassword: String,
        newPassword: String,
        onResult: (Boolean) -> Unit
    ) {
        val prefs = context.getSharedPreferences("teledrive_vault", android.content.Context.MODE_PRIVATE)
        if (!com.teledrive.app.data.CryptoVault.verifyVaultPassword(prefs, currentPassword)) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            _vaultBusy.value = true
            com.teledrive.app.data.CryptoVault.saveVaultPassword(prefs, newPassword)
            activeVaultPassword = newPassword
            val exported = com.teledrive.app.data.CryptoVault.exportVaultPasswordHash(prefs)
            if (!exported.isNullOrBlank()) {
                kotlinx.coroutines.withTimeoutOrNull(4000L) {
                    repo.syncVaultPasswordToCloud(exported)
                }
            }
            onResult(true)
            repo.reencryptAllVaultFiles(currentPassword, newPassword)
            _vaultFiles.value = repo.fetchVaultFiles(newPassword)
            _vaultBusy.value = false
        }
    }

    fun unlockVault(context: android.content.Context, password: String): Boolean {
        if (System.currentTimeMillis() < vaultLockoutUntilMs) return false
        val prefs = context.getSharedPreferences("teledrive_vault", android.content.Context.MODE_PRIVATE)
        val ok = com.teledrive.app.data.CryptoVault.verifyVaultPassword(prefs, password)
        if (ok) {
            vaultFailedAttempts = 0
            vaultLockoutUntilMs = 0L
            activeVaultPassword = password
            _vaultUnlocked.value = true
            refreshVaultFiles()
            return true
        }
        vaultFailedAttempts++
        if (vaultFailedAttempts >= 5) {
            vaultLockoutUntilMs = System.currentTimeMillis() + 30_000L
            vaultFailedAttempts = 0
        }
        return false
    }

    fun lockVault() {
        activeVaultPassword = null
        _vaultUnlocked.value = false
        _vaultFiles.value = emptyList()
    }

    fun refreshVaultFiles() {
        val pw = activeVaultPassword ?: return
        viewModelScope.launch {
            _vaultLoading.value = true
            _vaultFiles.value = repo.fetchVaultFiles(pw)
            _vaultLoading.value = false
        }
    }

    fun uploadVaultFiles(uris: List<android.net.Uri>) {
        val pw = activeVaultPassword ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _vaultBusy.value = true
            repo.uploadVaultFiles(uris, pw)
            _vaultFiles.value = repo.fetchVaultFiles(pw)
            _vaultBusy.value = false
        }
    }

    fun decryptVaultFile(file: DriveFile, saveToDownloads: Boolean, onReady: (java.io.File?) -> Unit) {
        val pw = activeVaultPassword ?: run {
            onReady(null)
            return
        }
        viewModelScope.launch {
            _vaultBusy.value = true
            val out = repo.downloadAndDecryptVaultFile(file, pw, saveToDownloads)
            _vaultBusy.value = false
            onReady(out)
        }
    }

    fun deleteVaultFile(file: DriveFile) {
        _vaultFiles.value = _vaultFiles.value.filterNot { it.messageId == file.messageId && it.chatId == file.chatId }
        viewModelScope.launch {
            repo.deleteFileAsync(file)
        }
    }
}
