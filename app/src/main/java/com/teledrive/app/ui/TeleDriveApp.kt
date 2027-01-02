package com.teledrive.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.core.view.drawToBitmap
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import com.teledrive.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import com.teledrive.app.data.OtaReleaseInfo
import com.teledrive.app.data.OtaState
import com.teledrive.app.model.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

@Composable
fun TeleDriveLogo(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cloud = Path().apply {
            moveTo(w * 0.28f, h * 0.72f)
            lineTo(w * 0.72f, h * 0.72f)
            cubicTo(w * 0.88f, h * 0.72f, w * 0.90f, h * 0.44f, w * 0.73f, h * 0.42f)
            cubicTo(w * 0.70f, h * 0.22f, w * 0.38f, h * 0.20f, w * 0.33f, h * 0.38f)
            cubicTo(w * 0.14f, h * 0.38f, w * 0.12f, h * 0.72f, w * 0.28f, h * 0.72f)
            close()
        }
        drawPath(
            path = cloud,
            color = tint,
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(color = tint, start = Offset(w * 0.50f, h * 0.44f), end = Offset(w * 0.50f, h * 0.62f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.42f, h * 0.52f), end = Offset(w * 0.50f, h * 0.44f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.58f, h * 0.52f), end = Offset(w * 0.50f, h * 0.44f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
    }
}

@Composable
fun TeleDriveApp(vm: TeleDriveViewModel) {
    val authStep by vm.authStep.collectAsState()
    val isLoggingOut by vm.isLoggingOut.collectAsState()
    val appLocked by vm.appLocked.collectAsState()
    val showOptionalPinPrompt by vm.showOptionalAppLockPrompt.collectAsState()
    val settings by vm.settings.collectAsState()
    val otaState by vm.otaState.collectAsState()
    var showSettings by remember { mutableStateOf(false) }
    LaunchedEffect(appLocked, authStep) {
        if (appLocked || authStep != AuthStep.READY) showSettings = false
    }

    val rootView = LocalView.current
    val scope = rememberCoroutineScope()
    var revealSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var revealCenter by remember { mutableStateOf(Offset.Zero) }
    val revealRadius = remember { Animatable(0f) }
    var revealJob by remember { mutableStateOf<Job?>(null) }

    val triggerThemeReveal: (Offset) -> Unit = { center ->
        if (rootView.width > 0 && rootView.height > 0) {
            try {
                revealJob?.cancel()
                revealSnapshot = rootView.drawToBitmap().asImageBitmap()
                revealCenter = center
                vm.toggleTheme()
                revealJob = scope.launch {
                    revealRadius.snapTo(0f)
                    val maxR = hypot(rootView.width.toFloat(), rootView.height.toFloat())
                    revealRadius.animateTo(
                        targetValue = maxR,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                    revealSnapshot = null
                }
            } catch (_: Throwable) {
                revealSnapshot = null
                vm.toggleTheme()
            }
        } else {
            vm.toggleTheme()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = when {
                authStep != AuthStep.READY -> "login"
                appLocked -> "applock"
                showSettings -> "settings"
                else -> "home"
            },
            transitionSpec = {
                if (targetState == "settings") {
                    (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith fadeOut(tween(180))
                } else {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                }
            },
            label = "root_nav"
        ) { screen ->
            when (screen) {
                "login" -> LoginScreen(vm = vm)
                "applock" -> AppLockFullScreen(
                    darkMode = settings.darkMode,
                    onToggleThemeAt = triggerThemeReveal,
                    onCheckPin = { pin -> vm.checkAppLockPin(pin) },
                    onUnlockSuccess = { vm.completeAppUnlock() },
                    onForgotResetAndLogout = { vm.forgotAppLockPinAndLogout() }
                )
                "settings" -> SettingsScreen(vm = vm, onBack = { showSettings = false })
                else -> HomeScreen(
                    vm = vm,
                    onOpenSettings = { showSettings = true },
                    onToggleThemeAt = triggerThemeReveal
                )
            }
        }

        // Telegram-style Circular Reveal Overlay
        revealSnapshot?.let { snap ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fullRect = Path().apply {
                    addRect(Rect(0f, 0f, size.width, size.height))
                }
                val hole = Path().apply {
                    addOval(
                        Rect(
                            left = revealCenter.x - revealRadius.value,
                            top = revealCenter.y - revealRadius.value,
                            right = revealCenter.x + revealRadius.value,
                            bottom = revealCenter.y + revealRadius.value
                        )
                    )
                }
                val clipped = Path().apply {
                    op(fullRect, hole, PathOperation.Difference)
                }
                clipPath(clipped) {
                    drawImage(snap)
                }
            }
        }

        // Signing Out Full-Screen Animated Overlay
        AnimatedVisibility(
            visible = isLoggingOut,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TeleDriveLogo(modifier = Modifier.size(48.dp))
                    CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
                    Text("Signing out...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Optional Post-Reset App Lock Prompt (Not Compulsory)
        if (showOptionalPinPrompt && authStep == AuthStep.READY && !appLocked) {
            var settingNewPin by remember { mutableStateOf(false) }
            var newPin by remember { mutableStateOf("") }
            var confirmPin by remember { mutableStateOf("") }
            var pinErr by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { vm.dismissOptionalAppLockPrompt() },
                title = { Text("Set 6-Digit PIN?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                text = {
                    if (!settingNewPin) {
                        Text("Protect TeleDrive with a PIN.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newPin = it; pinErr = null } },
                                label = { Text("6-digit PIN") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            OutlinedTextField(
                                value = confirmPin,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; pinErr = null } },
                                label = { Text("Confirm PIN") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            pinErr?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (!settingNewPin) {
                            settingNewPin = true
                        } else when {
                            newPin.length != 6 -> pinErr = "Enter 6 digits"
                            newPin != confirmPin -> pinErr = "PINs do not match"
                            else -> vm.setAppLockPin(newPin)
                        }
                    }) { Text(if (!settingNewPin) "Set PIN" else "Save") }
                },
                dismissButton = {
                    TextButton(onClick = { vm.dismissOptionalAppLockPrompt() }) { Text("Skip") }
                }
            )
        }

        // GitHub version.json In-App Update Dialog (7-day limit enforced silently)
        when (val st = otaState) {
            is OtaState.UpdateAvailable -> {
                AppUpdateDialog(
                    release = st.release,
                    downloadProgress = null,
                    onLater = { vm.dismissOtaUpdate() },
                    onUpdateNow = { vm.installOtaUpdate(st.release.apkUrl) }
                )
            }
            is OtaState.Downloading -> {
                AppUpdateDialog(
                    release = OtaReleaseInfo(0, "Updating", "", "", emptyList(), isCompulsory = true),
                    downloadProgress = st.progress,
                    onLater = {},
                    onUpdateNow = {}
                )
            }
            else -> {}
        }
    }
}

@Composable
private fun AppUpdateDialog(
    release: OtaReleaseInfo,
    downloadProgress: Float?,
    onLater: () -> Unit,
    onUpdateNow: () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!release.isCompulsory && downloadProgress == null) onLater() },
        properties = DialogProperties(
            dismissOnBackPress = !release.isCompulsory && downloadProgress == null,
            dismissOnClickOutside = !release.isCompulsory && downloadProgress == null
        )
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            TeleDriveLogo(modifier = Modifier.size(26.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Text(
                                "NEW UPDATE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            if (downloadProgress != null) "Downloading Update..." else "TeleDrive v${release.versionName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (downloadProgress != null) {
                    LinearProgressIndicator(
                        progress = { downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        "${(downloadProgress * 100).toInt()}%",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (release.changelog.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("What's New", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                release.changelog.forEach { item ->
                                    Text("✓  $item", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!release.isCompulsory) {
                            OutlinedButton(
                                onClick = onLater,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Later")
                            }
                        }
                        Button(
                            onClick = onUpdateNow,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Update Now")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun HomeScreen(
    vm: TeleDriveViewModel,
    onOpenSettings: () -> Unit,
    onToggleThemeAt: (Offset) -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val settings by vm.settings.collectAsState()
    val profile by vm.userProfile.collectAsState()
    val spaces by vm.spaces.collectAsState()
    val activeChatId by vm.activeChatId.collectAsState()
    val isStarredView by vm.isStarredView.collectAsState()
    val layout by vm.layout.collectAsState()
    val selectedTab by vm.selectedTab.collectAsState()
    val searchQuery by vm.searchQuery.collectAsState()
    val allFiles by vm.files.collectAsState()
    val transfers by vm.transfers.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val isLoadingMore by vm.isLoadingMore.collectAsState()
    val totalFileCount by vm.totalFileCount.collectAsState()
    val downloadFolderFiles by vm.downloadFolderFiles.collectAsState()
    val undoAction by vm.undoAction.collectAsState()

    var showVaultDialog by remember { mutableStateOf(false) }

    var previewFile by remember { mutableStateOf<DriveFile?>(null) }
    var menuFileKey by remember { mutableStateOf<String?>(null) }
    var renameEditFile by remember { mutableStateOf<DriveFile?>(null) }
    var deleteConfirmFile by remember { mutableStateOf<DriveFile?>(null) }
    var detailsFile by remember { mutableStateOf<DriveFile?>(null) }
    var copyMovePair by remember { mutableStateOf<Pair<DriveFile, Boolean>?>(null) }
    var showUploadSheet by remember { mutableStateOf(false) }
    var showTransfersSheet by remember { mutableStateOf(false) }
    var showNewChannelDialog by remember { mutableStateOf(false) }
    var folderMenuSpace by remember { mutableStateOf<DriveSpace?>(null) }
    var renameFolderSpace by remember { mutableStateOf<DriveSpace?>(null) }
    var deleteFolderSpace by remember { mutableStateOf<DriveSpace?>(null) }
    var showSearchBox by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var batchCopyMoveState by remember { mutableStateOf<Pair<List<DriveFile>, Boolean>?>(null) }
    val haptic = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var nowSeconds by remember { mutableLongStateOf(System.currentTimeMillis() / 1000L) }

    LaunchedEffect(Unit) {
        vm.refreshDownloadFolderIndex()
        vm.actionError.collect { err ->
            android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                vm.refreshDownloadFolderIndex()
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                vm.lockVault()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(activeChatId, isStarredView, selectedTab) {
        selectedKeys = emptySet()
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowSeconds = System.currentTimeMillis() / 1000L
        }
    }

    // Phone Back button clears selection, closes search, closes drawer, or returns to Home
    BackHandler(enabled = selectedKeys.isNotEmpty() || showSearchBox || drawerState.isOpen || activeChatId != null || isStarredView) {
        if (selectedKeys.isNotEmpty()) {
            selectedKeys = emptySet()
        } else if (showSearchBox) {
            showSearchBox = false
            vm.setSearchQuery("")
        } else if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (activeChatId != null || isStarredView) {
            vm.selectSpace(null)
        }
    }

    val filteredFiles = remember(allFiles, selectedTab, isStarredView) {
        val base = if (isStarredView) allFiles.filter { it.isStarred } else allFiles
        if (selectedTab == null) base else base.filter { it.type == selectedTab }
    }

    val activeTitle = remember(activeChatId, isStarredView, spaces) {
        when {
            isStarredView -> "Starred"
            activeChatId == null -> "TeleDrive"
            else -> spaces.firstOrNull { it.id == activeChatId }?.title ?: "Folder"
        }
    }

    fun handleFileMenuAction(action: String, file: DriveFile) {
        menuFileKey = null
        val folderUri = downloadFolderFiles[com.teledrive.app.data.CryptoVault.sanitizeFileName(file.name)]
        when (action) {
            "dl" -> vm.downloadFile(file)
            "open_with" -> folderUri?.let { openDownloadedUri(context, it, file.name) }
            "share" -> folderUri?.let { shareDownloadedUris(context, listOf(it to file.name)) }
            "star" -> vm.toggleStar(file)
            "open_tg" -> vm.getTelegramLink(file) { link ->
                if (!link.isNullOrBlank()) {
                    try {
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link))
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                        android.widget.Toast.makeText(context, "Could not open Telegram", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
            "copy_link" -> vm.getTelegramLink(file) { link ->
                if (!link.isNullOrBlank()) {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("Telegram Link", link))
                    android.widget.Toast.makeText(context, "Chat link copied", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            "edit" -> renameEditFile = file
            "copy" -> copyMovePair = file to false
            "move" -> copyMovePair = file to true
            "details" -> detailsFile = file
            "del_device" -> vm.deleteFromDevice(listOf(file))
            "del" -> vm.deleteFile(file)
        }
    }

    val activeTransfers = transfers.filter { it.status == TransferStatus.ACTIVE || it.status == TransferStatus.QUEUED }
    val upCount = activeTransfers.count { it.isUpload }
    val downCount = activeTransfers.count { !it.isUpload }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(275.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Study-Tracker-style Drawer Top Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "TELEDRIVE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                onClick = { scope.launch { drawerState.close() } },
                                shape = RoundedCornerShape(9.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        // Profile Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = profile.fullName.take(2).uppercase(),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Column {
                                    Text(profile.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(profile.username.ifBlank { profile.phone }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        // Home link
                        DrawerIconRow(
                            icon = Icons.Rounded.Home,
                            label = "Home",
                            selected = activeChatId == null && !isStarredView,
                            onClick = {
                                vm.selectSpace(null)
                                scope.launch { drawerState.close() }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SPACES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    showNewChannelDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Text("+ New", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        // Spaces: NO folder icons; Saved Messages highlighted with no 3-dot; other folders have 3-dot
                        spaces.forEach { space ->
                            val isSelected = activeChatId == space.id
                            val bgColor = when {
                                space.isSavedMessages -> MaterialTheme.colorScheme.primaryContainer
                                isSelected -> MaterialTheme.colorScheme.surfaceVariant
                                else -> Color.Transparent
                            }
                            val txtColor = if (space.isSavedMessages) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .clickable {
                                        vm.selectSpace(space.id)
                                        scope.launch { drawerState.close() }
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = space.title,
                                    color = txtColor,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (space.isSavedMessages) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!space.isSavedMessages) {
                                    Box {
                                        IconButton(onClick = { folderMenuSpace = space }, modifier = Modifier.size(26.dp)) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "Folder Options", modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(
                                            expanded = folderMenuSpace?.id == space.id,
                                            onDismissRequest = { folderMenuSpace = null },
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Rename", style = MaterialTheme.typography.bodySmall) },
                                                onClick = {
                                                    renameFolderSpace = space
                                                    folderMenuSpace = null
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Delete", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) },
                                                onClick = {
                                                    deleteFolderSpace = space
                                                    folderMenuSpace = null
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        DrawerIconRow(
                            icon = Icons.Rounded.Lock,
                            label = "Vault",
                            selected = showVaultDialog,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showVaultDialog = true
                            }
                        )
                        DrawerIconRow(
                            icon = Icons.Rounded.Star,
                            label = "Starred",
                            selected = isStarredView,
                            onClick = {
                                vm.selectStarredView()
                                scope.launch { drawerState.close() }
                            }
                        )
                        DrawerIconRow(
                            icon = Icons.Rounded.Settings,
                            label = "Settings",
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenSettings()
                            }
                        )
                        DrawerIconRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            label = "Log Out",
                            selected = false,
                            isDanger = true,
                            onClick = {
                                scope.launch { drawerState.close() }
                                vm.logOut()
                            }
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            floatingActionButton = {
                SmallFloatingActionButton(
                    onClick = {
                        focusManager.clearFocus()
                        vm.clearUploadError()
                        showUploadSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = "Upload", modifier = Modifier.size(19.dp))
                }
            }
        ) { innerPadding ->
            var boxCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
            var searchBarBounds by remember { mutableStateOf<Rect?>(null) }
            var searchBtnBounds by remember { mutableStateOf<Rect?>(null) }
            val currentShowSearch by rememberUpdatedState(showSearchBox)
            val currentSearchQuery by rememberUpdatedState(searchQuery)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
                    .onGloballyPositioned { boxCoords = it }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                                if (down != null && currentShowSearch) {
                                    val winPos = boxCoords?.localToWindow(down.position)
                                    val inSearchBar = winPos != null && searchBarBounds?.contains(winPos) == true
                                    val inSearchBtn = winPos != null && searchBtnBounds?.contains(winPos) == true
                                    if (!inSearchBar && !inSearchBtn) {
                                        focusManager.clearFocus()
                                        if (currentSearchQuery.isBlank()) {
                                            showSearchBox = false
                                        }
                                    }
                                }
                            }
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Study-Tracker-style Card Header
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        onClick = {
                                            focusManager.clearFocus()
                                            scope.launch { drawerState.open() }
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Menu, contentDescription = "Menu", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    val backupDone by vm.backupBatchDone.collectAsState()
                                    val backupTotal by vm.backupBatchTotal.collectAsState()
                                    val activeUploads = transfers.filter { it.isUpload && (it.status == TransferStatus.ACTIVE || it.status == TransferStatus.QUEUED) }
                                    val manualUploads = activeUploads.filter { !it.id.startsWith("backup_up_") }
                                    val uploadPct = when {
                                        manualUploads.isNotEmpty() -> {
                                            val uploadTotal = manualUploads.sumOf { it.totalBytes }.coerceAtLeast(1L)
                                            val uploadDone = manualUploads.sumOf { it.transferredBytes }.coerceAtLeast(0L)
                                            ((uploadDone * 100L) / uploadTotal).toInt().coerceIn(0, 99)
                                        }
                                        activeUploads.isNotEmpty() && backupTotal > 0 -> {
                                            ((backupDone * 100L) / backupTotal.coerceAtLeast(1)).toInt().coerceIn(0, 99)
                                        }
                                        activeUploads.isNotEmpty() -> {
                                            val uploadTotal = activeUploads.sumOf { it.totalBytes }.coerceAtLeast(1L)
                                            val uploadDone = activeUploads.sumOf { it.transferredBytes }.coerceAtLeast(0L)
                                            ((uploadDone * 100L) / uploadTotal).toInt().coerceIn(0, 99)
                                        }
                                        else -> -1
                                    }

                                    if (uploadPct >= 0) {
                                        HeaderUploadRingLogo(progressPct = uploadPct)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(activeTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (uploadPct >= 0) "Uploading · $uploadPct%" else "Cloud Drive",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (uploadPct >= 0) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (uploadPct >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                var themeBtnCenter by remember { mutableStateOf(Offset.Zero) }
                                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            modifier = Modifier.onGloballyPositioned { searchBtnBounds = it.boundsInWindow() },
                                            onClick = {
                                                if (showSearchBox) {
                                                    vm.setSearchQuery("")
                                                    focusManager.clearFocus()
                                                }
                                                showSearchBox = !showSearchBox
                                            },
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (showSearchBox) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.Search,
                                                    contentDescription = "Search",
                                                    tint = if (showSearchBox) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { onToggleThemeAt(themeBtnCenter) },
                                            shape = RoundedCornerShape(9.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                themeBtnCenter = coords.boundsInRoot().center
                                            }
                                        ) {
                                            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                                Icon(
                                                    if (settings.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                    contentDescription = "Theme",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { showTransfersSheet = true },
                                            shape = RoundedCornerShape(9.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Row(
                                                modifier = Modifier.height(32.dp).padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                val icon = when {
                                                    upCount > 0 && downCount == 0 -> Icons.Rounded.ArrowUpward
                                                    downCount > 0 && upCount == 0 -> Icons.Rounded.ArrowDownward
                                                    else -> Icons.Rounded.SwapVert
                                                }
                                                Icon(icon, contentDescription = "Transfers", modifier = Modifier.size(15.dp))
                                                if (upCount + downCount > 0) {
                                                    Text("${upCount + downCount}", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Collapsible Search Bar (toggled by Search icon)
                            AnimatedVisibility(
                                visible = showSearchBox,
                                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .onGloballyPositioned { searchBarBounds = it.boundsInWindow() }
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text("Search files or descriptions...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { vm.setSearchQuery(it) },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            vm.setSearchQuery("")
                                            showSearchBox = false
                                            focusManager.clearFocus()
                                        },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close Search", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Inline Active Transfer Bar (Downloads only — uploads show on Header Logo Ring)
                    val currentActiveTransfer = activeTransfers
                        .filter { it.status == TransferStatus.ACTIVE && !it.isUpload }
                        .maxByOrNull { (if (it.speedBytesPerSec > 0) 1L else 0L) * 1_000_000_000L + it.transferredBytes }

                    var cancellingInlineId by remember { mutableStateOf<String?>(null) }
                    var cancellingAllInline by remember { mutableStateOf(false) }

                    AnimatedVisibility(
                        visible = currentActiveTransfer != null,
                        enter = expandVertically(tween(240)) + fadeIn(tween(220)),
                        exit = shrinkVertically(tween(300)) + fadeOut(tween(260))
                    ) {
                        currentActiveTransfer?.let { active ->
                            val pct = if (active.totalBytes > 0) (active.transferredBytes.toFloat() / active.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                            val isCancellingBar = cancellingAllInline || cancellingInlineId == active.id
                            val barAlpha by animateFloatAsState(
                                targetValue = if (isCancellingBar) 0.35f else 1f,
                                animationSpec = tween(320),
                                label = "inlineCancelAlpha"
                            )
                            val barBg by animateColorAsState(
                                targetValue = if (isCancellingBar) Color(0xFFEF4444).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                animationSpec = tween(240),
                                label = "inlineCancelBg"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                    .graphicsLayer { alpha = barAlpha }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(barBg)
                                    .padding(8.dp)
                                    .animateContentSize()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isCancellingBar) "Cancelling..." else "${if (active.isUpload) "↑" else "↓"} ${active.name}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCancellingBar) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (!isCancellingBar) {
                                            Text(
                                                text = "${formatSpeed(active.speedBytesPerSec)} · ${formatBytes(active.transferredBytes)}/${formatBytes(active.totalBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (activeTransfers.size > 1) {
                                                Surface(
                                                    onClick = {
                                                        cancellingAllInline = true
                                                        scope.launch {
                                                            delay(340L)
                                                            vm.cancelAllTransfers()
                                                            cancellingAllInline = false
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFFEF4444).copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "Cancel All (${activeTransfers.size})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFFEF4444),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    cancellingInlineId = active.id
                                                    scope.launch {
                                                        delay(340L)
                                                        vm.cancelTransfer(active)
                                                        cancellingInlineId = null
                                                    }
                                                },
                                                modifier = Modifier.size(20.dp)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = if (isCancellingBar) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }

                    // Spaces Strip (only on Home, not in Starred view)
                    if (activeChatId == null && !isStarredView && spaces.isNotEmpty()) {
                        Text(
                            "SPACES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(spaces) { space ->
                                Surface(
                                    onClick = {
                                        focusManager.clearFocus()
                                        vm.selectSpace(space.id)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.width(120.dp).padding(horizontal = 10.dp, vertical = 7.dp)) {
                                        Text(
                                            space.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (space.isSavedMessages) "Personal" else "Folder",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Breadcrumb (Home > FolderName or Starred)
                    if (activeChatId != null || isStarredView) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Home",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    focusManager.clearFocus()
                                    vm.selectSpace(null)
                                }
                            )
                            Text(">", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = activeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Multi-Select Batch Action Bar (below SPACES, above FILES header)
                    AnimatedVisibility(
                        visible = selectedKeys.isNotEmpty(),
                        enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    modifier = Modifier.size(16.dp).clickable { selectedKeys = emptySet() }
                                )
                                Text("${selectedKeys.size} selected", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            var showBatchMoreMenu by remember { mutableStateOf(false) }
                            var showBatchDeleteMenu by remember { mutableStateOf(false) }
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val selectedList = filteredFiles.filter { "${it.chatId}_${it.messageId}" in selectedKeys }
                                    val selectedWithUris = selectedList.mapNotNull { f ->
                                        downloadFolderFiles[com.teledrive.app.data.CryptoVault.sanitizeFileName(f.name)]?.let { it to f.name }
                                    }
                                    val allSelectedDownloaded = selectedList.isNotEmpty() && selectedWithUris.size == selectedList.size
                                    val allSelectedStarred = selectedList.isNotEmpty() && selectedList.all { it.isStarred }
                                    BatchIconAction(
                                        icon = Icons.Rounded.Download,
                                        tooltip = "Download",
                                        onClick = {
                                            vm.batchDownload(selectedList)
                                            selectedKeys = emptySet()
                                        }
                                    )
                                    Box {
                                        BatchIconAction(
                                            icon = Icons.Rounded.Delete,
                                            tooltip = "Delete",
                                            isDanger = true,
                                            onClick = {
                                                if (allSelectedDownloaded) {
                                                    showBatchDeleteMenu = true
                                                } else {
                                                    vm.batchDelete(selectedList)
                                                    selectedKeys = emptySet()
                                                }
                                            }
                                        )
                                        DropdownMenu(
                                            expanded = showBatchDeleteMenu,
                                            onDismissRequest = { showBatchDeleteMenu = false },
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ) {
                                            PopupMenuRow(Icons.Rounded.PhoneAndroid, "Delete from Device") {
                                                showBatchDeleteMenu = false
                                                vm.deleteFromDevice(selectedList)
                                                selectedKeys = emptySet()
                                            }
                                            PopupMenuRow(Icons.Rounded.CloudOff, "Delete from Cloud", isDanger = true) {
                                                showBatchDeleteMenu = false
                                                vm.batchDelete(selectedList)
                                                selectedKeys = emptySet()
                                            }
                                        }
                                    }
                                    Box {
                                        BatchIconAction(
                                            icon = Icons.Rounded.MoreVert,
                                            tooltip = "More",
                                            onClick = { showBatchMoreMenu = true }
                                        )
                                        DropdownMenu(
                                            expanded = showBatchMoreMenu,
                                            onDismissRequest = { showBatchMoreMenu = false },
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ) {
                                            if (allSelectedDownloaded) {
                                                PopupMenuRow(Icons.Rounded.Share, "Share") {
                                                    showBatchMoreMenu = false
                                                    shareDownloadedUris(context, selectedWithUris)
                                                    selectedKeys = emptySet()
                                                }
                                            }
                                            PopupMenuRow(Icons.Rounded.SelectAll, "Select All") {
                                                showBatchMoreMenu = false
                                                selectedKeys = filteredFiles.map { "${it.chatId}_${it.messageId}" }.toSet()
                                            }
                                            PopupMenuRow(Icons.Rounded.Star, if (allSelectedStarred) "Unstar" else "Star") {
                                                showBatchMoreMenu = false
                                                vm.batchToggleStar(selectedList, !allSelectedStarred)
                                                selectedKeys = emptySet()
                                            }
                                            PopupMenuRow(Icons.Rounded.ContentCopy, "Copy") {
                                                showBatchMoreMenu = false
                                                batchCopyMoveState = selectedList to false
                                            }
                                            PopupMenuRow(Icons.AutoMirrored.Rounded.DriveFileMove, "Move") {
                                                showBatchMoreMenu = false
                                                batchCopyMoveState = selectedList to true
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Files Header with compact Filter Dropdown + List / Grid pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("FILES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                val badgeCountText = when {
                                    isLoading && filteredFiles.isEmpty() -> "..."
                                    allFiles.isEmpty() && !isLoading -> "0"
                                    selectedTab == null && searchQuery.isBlank() && !isStarredView && totalFileCount != null ->
                                        "${maxOf(totalFileCount!!, filteredFiles.size)}"
                                    else -> "${filteredFiles.size}"
                                }
                                Text(
                                    text = badgeCountText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                val filterLabel = when (selectedTab) {
                                    null -> "All"
                                    FileType.PHOTO -> "Photos"
                                    FileType.VIDEO -> "Videos"
                                    FileType.DOC -> "Docs"
                                }
                                Surface(
                                    onClick = { showFilterMenu = true },
                                    shape = CircleShape,
                                    color = if (selectedTab != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.FilterList,
                                            contentDescription = "Filter",
                                            modifier = Modifier.size(13.dp),
                                            tint = if (selectedTab != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = filterLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selectedTab != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showFilterMenu,
                                    onDismissRequest = { showFilterMenu = false },
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    val options = listOf(null to "All", FileType.PHOTO to "Photos", FileType.VIDEO to "Videos", FileType.DOC to "Docs")
                                    options.forEach { (type, label) ->
                                        val isSelected = selectedTab == type
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
                                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            onClick = {
                                                vm.setTab(type)
                                                showFilterMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            listOf(DriveLayout.LIST to "List", DriveLayout.GRID to "Grid").forEach { (mode, label) ->
                                val selected = layout == mode
                                Surface(
                                    onClick = { vm.setLayout(mode) },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // File List / Grid with Pull-to-Refresh & Skeleton Shimmer Loader
                    PullToRefreshBox(
                        isRefreshing = isLoading && filteredFiles.isNotEmpty(),
                        onRefresh = { vm.loadInitialFiles() },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        if (isLoading && filteredFiles.isEmpty()) {
                            SkeletonFilesLoader(layout = layout)
                        } else if (filteredFiles.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No files yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else if (layout == DriveLayout.LIST) {
                            val listState = rememberLazyListState()
                            val currentListCount by rememberUpdatedState(filteredFiles.size)
                            val shouldLoadMore by remember {
                                derivedStateOf {
                                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                                    currentListCount > 0 && lastVisible >= currentListCount - 3
                                }
                            }
                            LaunchedEffect(shouldLoadMore, filteredFiles.size) {
                                if (shouldLoadMore) vm.loadMoreFiles()
                            }

                            var dragStartIdx by remember { mutableIntStateOf(-1) }
                            var dragPointerY by remember { mutableFloatStateOf(-1f) }
                            var justLongPressedAt by remember { mutableLongStateOf(0L) }
                            var preDragSelectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
                            val currentFiles by rememberUpdatedState(filteredFiles)

                            LaunchedEffect(dragStartIdx) {
                                while (dragStartIdx >= 0) {
                                    val filesNow = currentFiles
                                    val vpHeight = listState.layoutInfo.viewportSize.height.toFloat()
                                    if (vpHeight > 0f && dragPointerY >= 0f) {
                                        if (dragPointerY > vpHeight - 120f) {
                                            listState.scrollBy(22f)
                                            val lastIdx = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                                            if (lastIdx != null && lastIdx in filesNow.indices && dragStartIdx in filesNow.indices) {
                                                val lo = minOf(dragStartIdx, lastIdx)
                                                val hi = maxOf(dragStartIdx, lastIdx)
                                                selectedKeys = preDragSelectedKeys + (lo..hi).map { i ->
                                                    "${filesNow[i].chatId}_${filesNow[i].messageId}"
                                                }
                                            }
                                        } else if (dragPointerY in 0f..120f) {
                                            listState.scrollBy(-22f)
                                            val firstIdx = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.index
                                            if (firstIdx != null && firstIdx in filesNow.indices && dragStartIdx in filesNow.indices) {
                                                val lo = minOf(dragStartIdx, firstIdx)
                                                val hi = maxOf(dragStartIdx, firstIdx)
                                                selectedKeys = preDragSelectedKeys + (lo..hi).map { i ->
                                                    "${filesNow[i].chatId}_${filesNow[i].messageId}"
                                                }
                                            }
                                        }
                                    }
                                    delay(16L)
                                }
                            }

                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                modifier = Modifier.pointerInput(Unit) {
                                    try {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { offset ->
                                                dragPointerY = offset.y
                                                val filesNow = currentFiles
                                                val hit = listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                                    offset.y.toInt() in item.offset..(item.offset + item.size)
                                                }
                                                if (hit != null && hit.index in filesNow.indices) {
                                                    justLongPressedAt = System.currentTimeMillis()
                                                    preDragSelectedKeys = selectedKeys
                                                    dragStartIdx = hit.index
                                                    val f = filesNow[hit.index]
                                                    selectedKeys = preDragSelectedKeys + "${f.chatId}_${f.messageId}"
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            },
                                            onDragEnd = {
                                                dragStartIdx = -1
                                                dragPointerY = -1f
                                            },
                                            onDragCancel = {
                                                dragStartIdx = -1
                                                dragPointerY = -1f
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                dragPointerY = change.position.y
                                                val filesNow = currentFiles
                                                if (dragStartIdx in filesNow.indices) {
                                                    val hit = listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                                        change.position.y.toInt() in item.offset..(item.offset + item.size)
                                                    }
                                                    if (hit != null && hit.index in filesNow.indices) {
                                                        val lo = minOf(dragStartIdx, hit.index)
                                                        val hi = maxOf(dragStartIdx, hit.index)
                                                        val rangeKeys = (lo..hi).map { i ->
                                                            val f = filesNow[i]
                                                            "${f.chatId}_${f.messageId}"
                                                        }
                                                        selectedKeys = preDragSelectedKeys + rangeKeys
                                                    }
                                                }
                                            }
                                        )
                                    } finally {
                                        dragStartIdx = -1
                                        dragPointerY = -1f
                                    }
                                }
                            ) {
                                items(filteredFiles, key = { "${it.chatId}_${it.messageId}" }) { file ->
                                    val fKey = "${file.chatId}_${file.messageId}"
                                    val currentFile by rememberUpdatedState(file)
                                    val dismissState = rememberSwipeToDismissBoxState(
                                        positionalThreshold = { totalDistance -> totalDistance * 0.42f },
                                        confirmValueChange = { value ->
                                            when (value) {
                                                SwipeToDismissBoxValue.StartToEnd -> {
                                                    deleteConfirmFile = currentFile
                                                    false
                                                }
                                                SwipeToDismissBoxValue.EndToStart -> {
                                                    renameEditFile = currentFile
                                                    false
                                                }
                                                else -> false
                                            }
                                        }
                                    )
                                    LaunchedEffect(dismissState.currentValue) {
                                        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                                            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                                        }
                                    }
                                    SwipeToDismissBox(
                                        state = dismissState,
                                        enableDismissFromStartToEnd = selectedKeys.isEmpty(),
                                        enableDismissFromEndToStart = selectedKeys.isEmpty(),
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = tween(220),
                                            fadeOutSpec = tween(260),
                                            placementSpec = tween(260)
                                        ),
                                        backgroundContent = {
                                            val isSwiping = dismissState.targetValue != SwipeToDismissBoxValue.Settled ||
                                                (dismissState.progress > 0.04f && dismissState.progress < 0.99f)
                                            val dir = if (isSwiping) dismissState.dismissDirection else SwipeToDismissBoxValue.Settled
                                            val bgColor = when (dir) {
                                                SwipeToDismissBoxValue.StartToEnd -> Color(0xFFEF4444).copy(alpha = 0.22f)
                                                SwipeToDismissBoxValue.EndToStart -> Color(0xFFF59E0B).copy(alpha = 0.22f)
                                                else -> Color.Transparent
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(vertical = 3.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(bgColor)
                                                    .padding(horizontal = 16.dp),
                                                contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                                            ) {
                                                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                                        Text("Delete", color = Color(0xFFEF4444), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                                                        Text("Edit", color = Color(0xFFF59E0B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        FileListRow(
                                            file = file,
                                            folderName = spaces.firstOrNull { it.id == file.chatId }?.title ?: "My Space",
                                            isDownloaded = downloadFolderFiles[com.teledrive.app.data.CryptoVault.sanitizeFileName(file.name)] != null,
                                            isJustNow = (nowSeconds - file.dateSeconds) in 0L..240L,
                                            selectionMode = selectedKeys.isNotEmpty(),
                                            isSelected = fKey in selectedKeys,
                                            menuExpanded = menuFileKey == fKey,
                                            onClick = {
                                                if (System.currentTimeMillis() - justLongPressedAt < 350L) return@FileListRow
                                                focusManager.clearFocus()
                                                if (selectedKeys.isNotEmpty()) {
                                                    selectedKeys = if (fKey in selectedKeys) selectedKeys - fKey else selectedKeys + fKey
                                                } else {
                                                    previewFile = file
                                                }
                                            },
                                            onLongClick = {
                                                focusManager.clearFocus()
                                                selectedKeys = if (fKey in selectedKeys) selectedKeys - fKey else selectedKeys + fKey
                                            },
                                            onMoreClick = {
                                                focusManager.clearFocus()
                                                menuFileKey = fKey
                                            },
                                            onDismissMenu = { menuFileKey = null },
                                            onAction = { action -> handleFileMenuAction(action, file) }
                                        )
                                    }
                                }
                                if (isLoadingMore) {
                                    item {
                                        Box(Modifier.fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        }
                                    }
                                }
                            }
                        } else {
                            val gridState = rememberLazyGridState()
                            val currentGridCount by rememberUpdatedState(filteredFiles.size)
                            val shouldLoadMore by remember {
                                derivedStateOf {
                                    val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                                    currentGridCount > 0 && lastVisible >= currentGridCount - 4
                                }
                            }
                            LaunchedEffect(shouldLoadMore, filteredFiles.size) {
                                if (shouldLoadMore) vm.loadMoreFiles()
                            }

                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(filteredFiles, key = { "${it.chatId}_${it.messageId}" }) { file ->
                                    val fKey = "${file.chatId}_${file.messageId}"
                                    FileGridCard(
                                        file = file,
                                        isDownloaded = downloadFolderFiles[com.teledrive.app.data.CryptoVault.sanitizeFileName(file.name)] != null,
                                        isJustNow = (nowSeconds - file.dateSeconds) in 0L..240L,
                                        isSelected = fKey in selectedKeys,
                                        menuExpanded = menuFileKey == fKey,
                                        onClick = {
                                            focusManager.clearFocus()
                                            if (selectedKeys.isNotEmpty()) {
                                                selectedKeys = if (fKey in selectedKeys) selectedKeys - fKey else selectedKeys + fKey
                                            } else {
                                                previewFile = file
                                            }
                                        },
                                        onLongClick = {
                                            focusManager.clearFocus()
                                            selectedKeys = if (fKey in selectedKeys) selectedKeys - fKey else selectedKeys + fKey
                                        },
                                        onMoreClick = {
                                            focusManager.clearFocus()
                                            menuFileKey = fKey
                                        },
                                        onDismissMenu = { menuFileKey = null },
                                        onAction = { action -> handleFileMenuAction(action, file) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact 3.5s Undo Bar (positioned above Upload FAB)
                AnimatedVisibility(
                    visible = undoAction != null,
                    enter = slideInVertically(tween(220)) { it } + fadeIn(tween(200)),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = 78.dp)
                ) {
                    undoAction?.let { act ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(act.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                TextButton(
                                    onClick = { vm.triggerUndo() },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("UNDO", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Sheets
    previewFile?.let { pf ->
        val liveFile = allFiles.firstOrNull { it.chatId == pf.chatId && it.messageId == pf.messageId } ?: pf
        val activeDl = transfers.firstOrNull {
            !it.isUpload && it.fileId == liveFile.fileId &&
                (it.status == TransferStatus.ACTIVE || it.status == TransferStatus.PAUSED || it.status == TransferStatus.QUEUED)
        }
        val folderUri = downloadFolderFiles[com.teledrive.app.data.CryptoVault.sanitizeFileName(liveFile.name)]
        DirectPreviewDialog(
            file = liveFile,
            dataSaver = settings.dataSaver,
            tdClient = vm.getTdClient(),
            activeTransfer = activeDl,
            downloadFolderUri = folderUri,
            onDismiss = { previewFile = null },
            onDownload = {
                vm.downloadFile(liveFile)
            }
        )
    }

    if (showVaultDialog) {
        VaultSheetDialog(
            vm = vm,
            onDismiss = {
                vm.lockVault()
                showVaultDialog = false
            }
        )
    }

    renameEditFile?.let { file ->
        RenameAndDescDialog(
            file = file,
            onDismiss = { renameEditFile = null },
            onSave = { newName, newDesc ->
                vm.editFile(file, newName, newDesc)
                renameEditFile = null
            }
        )
    }

    deleteConfirmFile?.let { file ->
        ConfirmDeleteFileDialog(
            file = file,
            onDismiss = { deleteConfirmFile = null },
            onConfirm = {
                vm.deleteFile(file)
                deleteConfirmFile = null
            }
        )
    }

    detailsFile?.let { file ->
        val spaceTitle = spaces.firstOrNull { it.id == file.chatId }?.title ?: "Space"
        FileDetailsDialog(file = file, spaceTitle = spaceTitle, onDismiss = { detailsFile = null })
    }

    copyMovePair?.let { (file, isMove) ->
        CopyMoveDialog(
            isMove = isMove,
            spaces = spaces.filter { it.id != file.chatId },
            onDismiss = { copyMovePair = null },
            onConfirm = { targetId ->
                vm.copyOrMoveFile(file, targetId, isMove)
                copyMovePair = null
            }
        )
    }

    if (showUploadSheet) {
        UploadSheet(vm = vm, onDismiss = { showUploadSheet = false })
    }

    batchCopyMoveState?.let { (snapshotList, isMove) ->
        val excludedChatIds = if (activeChatId != null) setOf(activeChatId!!)
            else snapshotList.map { it.chatId }.distinct().takeIf { it.size == 1 }?.toSet().orEmpty()
        CopyMoveDialog(
            isMove = isMove,
            spaces = spaces.filter { it.id !in excludedChatIds },
            onDismiss = { batchCopyMoveState = null },
            onConfirm = { targetId ->
                if (isMove) vm.batchMove(snapshotList, targetId) else vm.batchCopy(snapshotList, targetId)
                selectedKeys = emptySet()
                batchCopyMoveState = null
            }
        )
    }

    if (showTransfersSheet) {
        TransfersSheet(
            transfers = transfers,
            onPause = { vm.pauseTransfer(it) },
            onResume = { vm.resumeTransfer(it) },
            onPauseAll = { vm.pauseAllDownloads() },
            onResumeAll = { vm.resumeAllDownloads() },
            onCancel = { vm.cancelTransfer(it) },
            onCancelAll = { vm.cancelAllTransfers() },
            onDismiss = { showTransfersSheet = false }
        )
    }

    if (showNewChannelDialog) {
        NewChannelDialog(
            onDismiss = { showNewChannelDialog = false },
            onCreate = { title ->
                vm.createChannel(title)
                showNewChannelDialog = false
            }
        )
    }

    renameFolderSpace?.let { space ->
        RenameFolderDialog(
            currentTitle = space.title,
            onDismiss = { renameFolderSpace = null },
            onSave = { newTitle ->
                vm.renameFolder(space.id, newTitle)
                renameFolderSpace = null
            }
        )
    }

    deleteFolderSpace?.let { space ->
        ConfirmDeleteFolderDialog(
            folderName = space.title,
            onDismiss = { deleteFolderSpace = null },
            onConfirm = {
                vm.deleteFolder(space.id)
                deleteFolderSpace = null
            }
        )
    }
}

@Composable
private fun DrawerIconRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isDanger) MaterialTheme.colorScheme.error.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CompactFilePopupMenu(
    expanded: Boolean,
    isStarred: Boolean,
    canOpenWith: Boolean,
    isApk: Boolean,
    onDismiss: () -> Unit,
    onAction: (String) -> Unit
) {
    var subMenu by remember(expanded) { mutableStateOf<String?>(null) }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(14.dp),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 8.dp,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f))
    ) {
        when (subMenu) {
            "organize" -> {
                PopupMenuRow(Icons.Rounded.ArrowBack, "Organize") { subMenu = null }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                PopupMenuRow(Icons.Rounded.Edit, "Rename / Edit") { onAction("edit") }
                PopupMenuRow(Icons.Rounded.ContentCopy, "Copy") { onAction("copy") }
                PopupMenuRow(Icons.AutoMirrored.Rounded.DriveFileMove, "Move") { onAction("move") }
            }
            "telegram" -> {
                PopupMenuRow(Icons.Rounded.ArrowBack, "Telegram") { subMenu = null }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                PopupMenuRow(Icons.AutoMirrored.Rounded.OpenInNew, "Open in Telegram") { onAction("open_tg") }
                PopupMenuRow(Icons.Rounded.Link, "Copy Chat Link") { onAction("copy_link") }
            }
            "delete" -> {
                PopupMenuRow(Icons.Rounded.ArrowBack, "Delete") { subMenu = null }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                PopupMenuRow(Icons.Rounded.PhoneAndroid, "Delete from Device") { onAction("del_device") }
                PopupMenuRow(Icons.Rounded.CloudOff, "Delete from Cloud", isDanger = true) { onAction("del") }
            }
            else -> {
                if (canOpenWith) {
                    PopupMenuRow(Icons.AutoMirrored.Rounded.OpenInNew, if (isApk) "Install" else "Open With") { onAction("open_with") }
                    PopupMenuRow(Icons.Rounded.Share, "Share") { onAction("share") }
                }
                PopupMenuRow(Icons.Rounded.Download, "Download") { onAction("dl") }
                PopupMenuRow(Icons.Rounded.Star, if (isStarred) "Unstar" else "Star") { onAction("star") }
                PopupMenuRow(Icons.Rounded.FolderOpen, "Organize  \u25B8") { subMenu = "organize" }
                PopupMenuRow(Icons.Rounded.Send, "Telegram  \u25B8") { subMenu = "telegram" }
                PopupMenuRow(Icons.Rounded.Info, "Details") { onAction("details") }
                if (canOpenWith) {
                    PopupMenuRow(Icons.Rounded.Delete, "Delete  \u25B8", isDanger = true) { subMenu = "delete" }
                } else {
                    PopupMenuRow(Icons.Rounded.Delete, "Delete", isDanger = true) { onAction("del") }
                }
            }
        }
    }
}

@Composable
private fun PopupMenuRow(
    icon: ImageVector,
    label: String,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (isDanger) MaterialTheme.colorScheme.error.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
        },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
        modifier = Modifier.height(36.dp)
    )
}

@Composable
private fun SkeletonFilesLoader(layout: DriveLayout) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse"
    )
    if (layout == DriveLayout.LIST) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(5) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().alpha(pulse)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth(0.42f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(9) {
                Box(
                    Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .alpha(pulse)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchIconAction(
    icon: ImageVector,
    tooltip: String,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState()
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            color = if (isDanger) MaterialTheme.colorScheme.error.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (isDanger) MaterialTheme.colorScheme.error.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline)
        ) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = tooltip,
                    tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
    file: DriveFile,
    folderName: String,
    isDownloaded: Boolean,
    isJustNow: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    menuExpanded: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit,
    onDismissMenu: () -> Unit,
    onAction: (String) -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200),
        label = "row_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(200),
        label = "row_border"
    )
    val rowScale by animateFloatAsState(
        targetValue = if (isSelected) 0.985f else 1f,
        animationSpec = tween(200),
        label = "row_scale"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .padding(vertical = 3.dp)
            .graphicsLayer { scaleX = rowScale; scaleY = rowScale }
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = selectionMode,
                enter = expandHorizontally(tween(180)) + fadeIn(tween(160)),
                exit = shrinkHorizontally(tween(160)) + fadeOut(tween(140))
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .border(1.5.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!file.thumbPath.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = file.thumbPath,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = { ThumbnailShimmerBox() }
                    )
                } else {
                    Icon(
                        when (file.type) {
                            FileType.PHOTO -> Icons.Rounded.Image
                            FileType.VIDEO -> Icons.Rounded.PlayArrow
                            FileType.DOC -> Icons.Rounded.Description
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (file.isStarred) {
                        Icon(Icons.Rounded.Star, contentDescription = "Starred", tint = Color(0xFFF59E0B), modifier = Modifier.size(13.dp))
                    }
                }
                if (file.description.isNotBlank()) {
                    Text(file.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                folderName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        "${formatBytes(file.sizeBytes)} · ${formatDate(file.dateSeconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isDownloaded) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.16f)
                        ) {
                            Text(
                                "Downloaded",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    } else if (isJustNow) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.16f)
                        ) {
                            Text(
                                "Just now",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(onClick = onMoreClick, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                }
                CompactFilePopupMenu(
                expanded = menuExpanded,
                isStarred = file.isStarred,
                canOpenWith = isDownloaded,
                isApk = file.name.endsWith(".apk", ignoreCase = true),
                onDismiss = onDismissMenu,
                onAction = onAction
            )
            }
        }
    }
}

@Composable
private fun ThumbnailShimmerBox() {
    val transition = rememberInfiniteTransition(label = "thumb_shimmer")
    val pulse by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "thumb_pulse"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .alpha(pulse)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridCard(
    file: DriveFile,
    isDownloaded: Boolean,
    isJustNow: Boolean,
    isSelected: Boolean,
    menuExpanded: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit,
    onDismissMenu: () -> Unit,
    onAction: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            if (!file.thumbPath.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = file.thumbPath,
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ThumbnailShimmerBox() }
                )
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        when (file.type) {
                            FileType.PHOTO -> Icons.Rounded.Image
                            FileType.VIDEO -> Icons.Rounded.PlayArrow
                            FileType.DOC -> Icons.Rounded.Description
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        file.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (file.type == FileType.VIDEO) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.Center).size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Video",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (isJustNow) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                ) {
                    Text(
                        "Just now",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Box(modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.size(22.dp)
                ) {
                    IconButton(onClick = onMoreClick, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                CompactFilePopupMenu(
                expanded = menuExpanded,
                isStarred = file.isStarred,
                canOpenWith = isDownloaded,
                isApk = file.name.endsWith(".apk", ignoreCase = true),
                onDismiss = onDismissMenu,
                onAction = onAction
            )
            }
        }
    }
}

@Composable
private fun HeaderUploadRingLogo(progressPct: Int) {
    val infinite = rememberInfiniteTransition(label = "upload_ring")
    val spinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4500, easing = androidx.compose.animation.core.LinearEasing)),
        label = "spin"
    )
    val stretchPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = androidx.compose.animation.core.LinearEasing)),
        label = "stretch"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val totalSegs = 12
            val doneSegs = ((progressPct / 100f) * totalSegs).toInt().coerceIn(1, totalSegs)
            val strokePx = 2.6.dp.toPx()
            val pad = strokePx / 2f + 1.dp.toPx()
            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
            val topLeft = Offset(pad, pad)
            val sweepStatic = (360f / totalSegs) - 10f

            // Static gray track segments
            for (i in 0 until totalSegs) {
                val start = -90f + i * (360f / totalSegs) + 5f
                drawArc(
                    color = trackColor,
                    startAngle = start,
                    sweepAngle = sweepStatic,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Rotating & arc-stretching active segments (fixed outer size)
            val gapDeg = 6.5f + sin(stretchPhase) * 3.5f
            val sweepActive = (360f / totalSegs) - gapDeg * 2f
            rotate(spinDeg) {
                for (i in 0 until doneSegs) {
                    val start = -90f + i * (360f / totalSegs) + gapDeg
                    drawArc(
                        color = primaryColor,
                        startAngle = start,
                        sweepAngle = sweepActive,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }
        TeleDriveLogo(modifier = Modifier.size(20.dp), tint = primaryColor)
    }
}

@Composable
private fun AppLockFullScreen(
    darkMode: Boolean,
    onToggleThemeAt: (Offset) -> Unit,
    onCheckPin: (String) -> Boolean,
    onUnlockSuccess: () -> Unit,
    onForgotResetAndLogout: () -> Unit
) {
    val digits = remember { mutableStateListOf("", "", "", "", "", "") }
    val focusRequesters = remember { List(6) { FocusRequester() } }
    var showPin by remember { mutableStateOf(false) }
    var pinState by remember { mutableStateOf("idle") } // idle | error | success
    var showForgotDialog by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var errorResetJob by remember { mutableStateOf<Job?>(null) }
    var themeBtnCenter by remember { mutableStateOf(Offset.Zero) }

    var isCheckingPin by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { focusRequesters[0].requestFocus() }
    }

    fun triggerPinCheck() {
        if (isCheckingPin) return
        val code = digits.joinToString("")
        if (code.length != 6) return
        isCheckingPin = true
        scope.launch {
            val ok = withContext(Dispatchers.Default) { onCheckPin(code) }
            isCheckingPin = false
            if (ok) {
                errorResetJob?.cancel()
                pinState = "success"
                delay(500L)
                onUnlockSuccess()
            } else {
                pinState = "error"
                for (idx in 0 until 6) digits[idx] = ""
                runCatching { focusRequesters[0].requestFocus() }
                launch {
                    listOf(-12f, 12f, -8f, 8f, 0f).forEach { target ->
                        shakeOffset.animateTo(target, tween(55))
                    }
                }
                errorResetJob?.cancel()
                errorResetJob = launch {
                    delay(2000L)
                    if (pinState == "error") pinState = "idle"
                }
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.15f),
                    radius = size.width * 0.85f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.35f),
                    radius = size.width * 0.7f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.88f),
                    radius = size.width * 0.8f
                )
            )
            val stepPx = 22.dp.toPx()
            var y = stepPx
            while (y < size.height) {
                var x = stepPx
                while (x < size.width) {
                    drawCircle(color = dotColor, radius = 1.1.dp.toPx(), center = Offset(x, y))
                    x += stepPx
                }
                y += stepPx
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TeleDrive", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                    Text("Personal Telegram Cloud", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    onClick = { onToggleThemeAt(themeBtnCenter) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val b = coords.boundsInRoot()
                        themeBtnCenter = Offset(b.center.x, b.center.y)
                    }
                ) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Theme",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.teledrive_app_icon),
                    contentDescription = "TeleDrive",
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp))
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Enter PIN",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (pinState == "error") {
                        Text(
                            "Incorrect 6-digit PIN",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFEF4444)
                        )
                    } else {
                        Text("Unlock TeleDrive to continue", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer { translationX = shakeOffset.value }
                ) {
                    for (i in 0 until 6) {
                        val borderColor by animateColorAsState(
                            targetValue = when (pinState) {
                                "error" -> Color(0xFFEF4444)
                                "success" -> Color(0xFF10B981)
                                else -> if (digits[i].isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            },
                            animationSpec = tween(220),
                            label = "pin_border_$i"
                        )
                        val boxBg by animateColorAsState(
                            targetValue = when (pinState) {
                                "error" -> Color(0xFFEF4444).copy(alpha = 0.12f)
                                "success" -> Color(0xFF10B981).copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            animationSpec = tween(220),
                            label = "pin_bg_$i"
                        )
                        val boxScale by animateFloatAsState(
                            targetValue = if (digits[i].isNotEmpty() || pinState == "success") 1.04f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "pin_scale_$i"
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = boxBg,
                            border = BorderStroke(2.dp, borderColor),
                            modifier = Modifier
                                .size(width = 44.dp, height = 50.dp)
                                .graphicsLayer {
                                    scaleX = boxScale
                                    scaleY = boxScale
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BasicTextField(
                                    value = if (showPin) digits[i] else if (digits[i].isNotEmpty()) "\u25CF" else "",
                                    onValueChange = { raw ->
                                        val clean = raw.filter(Char::isDigit)
                                        pinState = "idle"
                                        if (clean.isEmpty()) {
                                            digits[i] = ""
                                        } else {
                                            digits[i] = clean.last().toString()
                                            if (i < 5) {
                                                runCatching { focusRequesters[i + 1].requestFocus() }
                                            } else if (digits.all { it.length == 1 }) {
                                                triggerPinCheck()
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    textStyle = TextStyle(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    decorationBox = { innerTextField ->
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            innerTextField()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .focusRequester(focusRequesters[i])
                                        .onPreviewKeyEvent { ev ->
                                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.Backspace) {
                                                pinState = "idle"
                                                if (digits[i].isNotEmpty()) {
                                                    digits[i] = ""
                                                } else if (i > 0) {
                                                    digits[i - 1] = ""
                                                    runCatching { focusRequesters[i - 1].requestFocus() }
                                                }
                                                true
                                            } else false
                                        }
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (showPin) "Hide PIN" else "Show PIN",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .width(68.dp)
                            .clickable { showPin = !showPin }
                            .padding(vertical = 6.dp)
                    )
                    Text("·", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                    Text(
                        "Forgot PIN?",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .width(80.dp)
                            .clickable { showForgotDialog = true }
                            .padding(vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Reset PIN?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = { Text("Sign out and log in again to reset your PIN.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                Button(onClick = {
                    showForgotDialog = false
                    onForgotResetAndLogout()
                }) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text("Cancel") }
            }
        )
    }
}
