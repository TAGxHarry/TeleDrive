package com.teledrive.app.ui

import com.teledrive.app.data.OtaState
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn as MediaOptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.teledrive.app.data.TdlibVideoDataSource
import com.teledrive.app.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.drinkless.tdlib.Client

@Composable
private fun StudyDialogContainer(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(28.dp).clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                content()
            }
        }
    }
}

@Composable
private fun StudyInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isPassword: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    showPaste: Boolean = false,
    onPaste: ((String) -> Unit)? = null
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp
                    ),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                if (showPaste) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Paste",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable {
                                val plain = clipboardManager.getText()?.text
                                if (!plain.isNullOrEmpty()) {
                                    (onPaste ?: onValueChange)(plain)
                                }
                            }
                    )
                }
                if (isPassword) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { passwordVisible = !passwordVisible }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyDialogButtons(
    confirmText: String,
    confirmColor: Color = MaterialTheme.colorScheme.primary,
    confirmEnabled: Boolean = true,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clickable(onClick = onCancel)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "Cancel",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (confirmEnabled) confirmColor else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clickable(enabled = confirmEnabled, onClick = onConfirm)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    confirmText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (confirmEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LoginScreen(vm: TeleDriveViewModel) {
    val authStep by vm.authStep.collectAsState()
    val authError by vm.authError.collectAsState()
    val settings by vm.settings.collectAsState()

    var apiId by remember(settings.customApiId) {
        mutableStateOf(settings.customApiId.filter { it.isDigit() }.take(12))
    }
    var apiHash by remember(settings.customApiHash) {
        mutableStateOf(settings.customApiHash.trim().take(32))
    }
    var phone by remember { mutableStateOf("+91 ") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(authStep) {
        isSubmitting = false
        if (authStep != AuthStep.OTP) code = ""
        if (authStep != AuthStep.PASSWORD) password = ""
    }

    LaunchedEffect(authError) {
        if (authError != null) isSubmitting = false
    }

    LaunchedEffect(submitCount) {
        if (submitCount > 0 && isSubmitting) {
            delay(2000L)
            isSubmitting = false
        }
    }

    BackHandler(enabled = authStep == AuthStep.PHONE || authStep == AuthStep.OTP || authStep == AuthStep.PASSWORD) {
        when (authStep) {
            AuthStep.PHONE -> vm.backToApiSetup()
            AuthStep.OTP, AuthStep.PASSWORD -> vm.backToPhone()
            else -> Unit
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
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
            val stepPx = 22.dp.toPx()
            var y = stepPx
            while (y < size.height * 0.65f) {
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Hero Section
            Box(
                modifier = Modifier
                    .fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TeleDriveLogo(modifier = Modifier.size(40.dp))
                        Column {
                            Text(
                                "TeleDrive",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                "Personal Telegram Cloud",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (authStep == AuthStep.API_SETUP) {
                        Spacer(Modifier.height(14.dp))
                        ApiSetupWalkthroughCard()
                    } else {
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LoginFeatureChip("2 GB Max File", highlighted = true)
                            LoginFeatureChip("Background Sync", highlighted = false)
                            LoginFeatureChip("Private & Secure", highlighted = false)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    val stepIndex = when (authStep) {
                        AuthStep.API_SETUP -> 1
                        AuthStep.PHONE -> 2
                        AuthStep.OTP, AuthStep.PASSWORD -> 3
                        else -> 1
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..3).forEach { i ->
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (i == stepIndex) 28.dp else 10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (i <= stepIndex) primaryColor else MaterialTheme.colorScheme.outline
                                    )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            "Step $stepIndex of 3",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Full-Width Bottom Form Surface
            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    authError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }

                    AnimatedContent(
                        targetState = authStep,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 5 })
                                .togetherWith(fadeOut(tween(160)) + slideOutHorizontally(tween(180)) { -it / 5 })
                        },
                        label = "login_step"
                    ) { step ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            when (step) {
                                AuthStep.LOADING -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Connecting...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                AuthStep.API_SETUP -> {
                                    Column {
                                        Text("Connect Telegram", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text("Get your keys from my.telegram.org", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StudyInputField(
                                        label = "API ID",
                                        value = apiId,
                                        onValueChange = { apiId = it.filter { ch -> ch.isDigit() }.take(12) },
                                        placeholder = "e.g. 12345678",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Next
                                        ),
                                        showPaste = true,
                                        onPaste = { pasted -> apiId = pasted.filter { ch -> ch.isDigit() }.take(12) }
                                    )
                                    StudyInputField(
                                        label = "API Hash",
                                        value = apiHash,
                                        onValueChange = { apiHash = it.trim().take(32) },
                                        placeholder = "Enter API hash",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Ascii,
                                            imeAction = ImeAction.Done
                                        ),
                                        showPaste = true,
                                        onPaste = { pasted -> apiHash = pasted.trim().take(32) }
                                    )
                                    LoginPrimaryButton(
                                        text = "Continue",
                                        loading = isSubmitting,
                                        onClick = {
                                            isSubmitting = true
                                            submitCount++
                                            vm.saveApiAndProceed(apiId, apiHash)
                                        }
                                    )
                                }

                                AuthStep.PHONE -> {
                                    Column {
                                        Text("Enter Phone Number", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text("Include country code for verification", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StudyInputField(
                                        label = "Phone Number",
                                        value = phone,
                                        onValueChange = { phone = it },
                                        placeholder = "+91 9876543210",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (!isSubmitting) {
                                                    isSubmitting = true
                                                    submitCount++
                                                    vm.sendPhone(phone)
                                                }
                                            }
                                        )
                                    )
                                    LoginPrimaryButton(
                                        text = "Send OTP",
                                        loading = isSubmitting,
                                        onClick = {
                                            isSubmitting = true
                                            submitCount++
                                            vm.sendPhone(phone)
                                        }
                                    )
                                    Text(
                                        "Edit API ID / Hash",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .clickable { vm.backToApiSetup() }
                                            .padding(vertical = 4.dp)
                                    )
                                }

                                AuthStep.OTP -> {
                                    Column {
                                        Text("Verification Code", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text("Sent to ${phone.trim()} on Telegram", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StudyInputField(
                                        label = "OTP Code",
                                        value = code,
                                        onValueChange = { code = it.filter { ch -> ch.isDigit() } },
                                        placeholder = "12345",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (!isSubmitting) {
                                                    isSubmitting = true
                                                    submitCount++
                                                    vm.verifyCode(code)
                                                }
                                            }
                                        )
                                    )
                                    LoginPrimaryButton(
                                        text = "Verify & Sign In",
                                        loading = isSubmitting,
                                        onClick = {
                                            isSubmitting = true
                                            submitCount++
                                            vm.verifyCode(code)
                                        }
                                    )
                                    Text(
                                        "Change Phone Number",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .clickable { vm.backToPhone() }
                                            .padding(vertical = 4.dp)
                                    )
                                }

                                AuthStep.PASSWORD -> {
                                    Column {
                                        Text("Two-Step Password", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text("Enter your Telegram cloud password", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StudyInputField(
                                        label = "Password",
                                        value = password,
                                        onValueChange = { password = it },
                                        placeholder = "Enter password",
                                        isPassword = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (!isSubmitting) {
                                                    isSubmitting = true
                                                    submitCount++
                                                    vm.verifyPassword(password)
                                                }
                                            }
                                        )
                                    )
                                    LoginPrimaryButton(
                                        text = "Unlock",
                                        loading = isSubmitting,
                                        onClick = {
                                            isSubmitting = true
                                            submitCount++
                                            vm.verifyPassword(password)
                                        }
                                    )
                                    Text(
                                        "Change Phone Number",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .clickable { vm.backToPhone() }
                                            .padding(vertical = 4.dp)
                                    )
                                }

                                AuthStep.READY -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiSetupWalkthroughCard() {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { 6 })
    val titles = listOf(
        "Step 1 of 6 · Open Website",
        "Step 2 of 6 · Enter Phone",
        "Step 3 of 6 · Telegram App Code",
        "Step 4 of 6 · API Tools",
        "Step 5 of 6 · Create App",
        "Step 6 of 6 · Copy Keys"
    )

    LaunchedEffect(pagerState) {
        while (true) {
            delay(3400L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % 6
                pagerState.animateScrollToPage(next, animationSpec = tween(420))
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("How to get API ID & Hash", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(titles[pagerState.currentPage], fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(6) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (active) 16.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                pageSpacing = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().height(136.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(11.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        when (page) {
                            0 -> {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("my.telegram.org", fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF2563EB),
                                            modifier = Modifier.clickable {
                                                try {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://my.telegram.org")))
                                                } catch (_: ActivityNotFoundException) {
                                                    Toast.makeText(context, "No browser app found", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text("Open", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = "Open Website",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    "Step 1: Open my.telegram.org in your browser to generate your personal keys.",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            1 -> {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("+91 98765 43210", fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
                                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF2563EB)) {
                                            Text("Next →", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                                Text(
                                    "Step 2: Enter your Telegram phone number with country code (e.g. +91...) and tap Next.",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            2 -> {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Code: xK9mP2qR", fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF2563EB)) {
                                            Text("Sign In", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                                Text(
                                    "Step 3: The code arrives in your Telegram app (not SMS). Copy it from the official Telegram chat and sign in.",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            3 -> {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF2563EB)) {
                                            Text("API development tools", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                        Text("Log out", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    "Step 4: Once signed in, tap on API development tools.",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            4 -> {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Title: TeleDrive  ·  Short: teledrive", fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                                        Text("Platform: Android  ·  URL: (blank)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    "Step 5: Enter TeleDrive as title & short name, select Android (leave URL blank), and tap Create.",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            else -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, Color(0xFF22C55E)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(7.dp)) {
                                            Text("api_id", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("24819302", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, Color(0xFF22C55E)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(7.dp)) {
                                            Text("api_hash", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("a8f3c2e9...", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                                Text(
                                    "Step 6: Copy both keys and paste them below—you only need to do this once!",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginFeatureChip(text: String, highlighted: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun LoginPrimaryButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(enabled = !loading, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Connecting...",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    vm: TeleDriveViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val settings by vm.settings.collectAsState()
    val otaState by vm.otaState.collectAsState()
    val spaces by vm.spaces.collectAsState()
    val files by vm.files.collectAsState()
    val appLockEnabled by vm.appLockEnabled.collectAsState()
    val cacheBytes by vm.cacheSizeBytes.collectAsState()
    val context = LocalContext.current
    var showEditTagDialog by remember { mutableStateOf(false) }
    var subScreen by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = subScreen != null) { subScreen = null }

    if (subScreen == "privacy") {
        PrivacySettingsScreen(
            appLockEnabled = appLockEnabled,
            onBack = { subScreen = null },
            onSetPin = { pin -> vm.setAppLockPin(pin) },
            onChangePin = { oldP, newP -> vm.changeAppLockPin(oldP, newP) },
            onDisablePin = { oldP -> vm.disableAppLock(oldP) }
        )
        return
    }
    if (subScreen == "storage") {
        StorageSettingsScreen(
            files = files,
            onBack = { subScreen = null }
        )
        return
    }
    if (subScreen == "backup") {
        BackupSettingsScreen(
            settings = settings,
            spaces = spaces,
            onBack = { subScreen = null },
            onToggleBackup = { vm.toggleAutoBackup(it) },
            onSelectDestination = { vm.setBackupDestination(it) },
            onSelectNetwork = { vm.setBackupNetworkMode(it) },
            onAddFolder = { vm.addBackupFolder(it) },
            onToggleFolder = { vm.toggleBackupFolder(it) },
            onRemoveFolder = { vm.removeBackupFolder(it) }
        )
        return
    }

    val downloadFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        treeUri?.let { uri ->
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: Throwable) {}
            val folderName = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri)?.name ?: "Custom Folder"
            vm.updateSettings(
                settings.copy(
                    downloadTreeUri = uri.toString(),
                    downloadFolderLabel = folderName
                )
            )
            Toast.makeText(context, "Downloads -> $folderName", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(40.dp).clickable(onClick = onBack)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column {
                        Text(
                            "Settings",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Preferences & Cloud",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { vm.updateSettings(settings.copy(darkMode = !settings.darkMode)) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (settings.darkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = "Theme",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Preferences & Cloud",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsActionRow(
                        icon = Icons.Rounded.CloudUpload,
                        title = "Backup",
                        subtitle = "Photos & videos auto backup",
                        actionText = "Open",
                        onClick = { subScreen = "backup" }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsActionRow(
                        icon = Icons.Rounded.PieChart,
                        title = "Storage",
                        subtitle = "Photos, videos, docs & usage breakdown",
                        actionText = "Open",
                        onClick = { subScreen = "storage" }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsActionRow(
                        icon = Icons.Rounded.Lock,
                        title = "Privacy",
                        subtitle = "App Lock & Security",
                        actionText = "Open",
                        onClick = { subScreen = "privacy" }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsToggleRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Hide Unrelated Messages",
                        subtitle = "Only ${settings.markerTag} uploads",
                        checked = settings.onlyApkUploads,
                        onCheckedChange = { vm.updateSettings(settings.copy(onlyApkUploads = it)) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsActionRow(
                        icon = Icons.Rounded.Tag,
                        title = "Marker Tag",
                        subtitle = settings.markerTag,
                        actionText = "Edit",
                        onClick = { showEditTagDialog = true }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsActionRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Download Folder",
                        subtitle = settings.downloadFolderLabel.ifBlank { "Downloads/TeleDrive" },
                        actionText = "Choose",
                        onClick = { downloadFolderPicker.launch(null) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsToggleRow(
                        icon = Icons.Rounded.HighQuality,
                        title = "Original Quality",
                        subtitle = "No compression",
                        checked = settings.originalQuality,
                        onCheckedChange = { vm.updateSettings(settings.copy(originalQuality = it)) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsToggleRow(
                        icon = Icons.Rounded.DataSaverOn,
                        title = "Data Saver",
                        subtitle = "Pause video auto-play & thumbs",
                        checked = settings.dataSaver,
                        onCheckedChange = { vm.updateSettings(settings.copy(dataSaver = it)) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    SettingsActionRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = "Local Cache",
                        subtitle = formatBytes(cacheBytes),
                        actionText = "Clear",
                        onClick = { vm.clearCache() }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    val updateSub = when (val st = otaState) {
                        is OtaState.Checking -> "Checking for updates..."
                        is OtaState.UpToDate -> "v${st.currentVersion} · Up to date"
                        is OtaState.UpdateAvailable -> "v${st.release.versionName} available"
                        is OtaState.Error -> st.message
                        else -> "Current: v${com.teledrive.app.BuildConfig.VERSION_NAME}"
                    }
                    SettingsActionRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "Check for Updates",
                        subtitle = updateSub,
                        actionText = if (otaState is OtaState.Checking) "..." else "Check",
                        onClick = { if (otaState !is OtaState.Checking) vm.checkForUpdates(silent = false) }
                    )
                }
            }
        }
    }

    if (showEditTagDialog) {
        var tagInput by remember { mutableStateOf(settings.markerTag) }
        StudyDialogContainer(title = "Edit Marker Tag", onDismiss = { showEditTagDialog = false }) {
            StudyInputField(
                label = "Marker Tag",
                value = tagInput,
                onValueChange = { tagInput = it },
                placeholder = "#TeleDrive"
            )
            StudyDialogButtons(
                confirmText = "Save",
                confirmEnabled = tagInput.trim().isNotEmpty(),
                onCancel = { showEditTagDialog = false },
                onConfirm = {
                    val clean = tagInput.trim().let { if (it.startsWith("#")) it else "#$it" }
                    vm.updateSettings(settings.copy(markerTag = clean))
                    showEditTagDialog = false
                }
            )
        }
    }
}

@Composable
private fun SettingsBadgeIcon(icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        modifier = Modifier.size(30.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SettingsBadgeIcon(icon)
            Column {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        CompactToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CompactToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 14.dp else 0.dp,
        animationSpec = tween(180),
        label = "toggle_thumb"
    )
    Box(
        modifier = Modifier
            .width(32.dp)
            .height(18.dp)
            .clip(CircleShape)
            .background(if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                1.dp,
                if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                CircleShape
            )
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(12.dp)
                .clip(CircleShape)
                .background(if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SettingsBadgeIcon(icon)
            Column {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                actionText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@MediaOptIn(UnstableApi::class)
@Composable
fun DirectPreviewDialog(
    file: DriveFile,
    dataSaver: Boolean = false,
    tdClient: Client? = null,
    activeTransfer: TransferItem? = null,
    downloadFolderUri: Uri? = null,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    val context = LocalContext.current
    var isFullscreen by remember { mutableStateOf(false) }

    StudyDialogContainer(title = file.name, onDismiss = onDismiss) {
        if (file.type == FileType.PHOTO) {
            val path = file.localPath ?: file.thumbPath
            if (path != null) {
                AsyncImage(
                    model = path,
                    contentDescription = file.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 420.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Text(
                    "Preview loading or download required",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (file.type == FileType.VIDEO) {
            val localPath = file.localPath
            if (localPath != null || tdClient != null) {
                val player = remember(file.fileId, localPath, tdClient) {
                    val loadControl = DefaultLoadControl.Builder()
                        .setBufferDurationsMs(15_000, 50_000, 500, 1_000)
                        .build()
                    ExoPlayer.Builder(context)
                        .setLoadControl(loadControl)
                        .build()
                        .apply {
                        if (localPath != null) {
                            setMediaItem(MediaItem.fromUri(localPath))
                        } else if (tdClient != null) {
                            val factory = TdlibVideoDataSource.Factory(tdClient, file.fileId, file.sizeBytes)
                            val mediaSource = ProgressiveMediaSource.Factory(factory)
                                .createMediaSource(MediaItem.fromUri(Uri.parse("tdlib://file/${file.fileId}")))
                            setMediaSource(mediaSource)
                        }
                        prepare()
                        playWhenReady = !dataSaver
                    }
                }
                var videoAspect by remember { mutableFloatStateOf(16f / 9f) }
                var isPlaying by remember { mutableStateOf(!dataSaver) }
                var posMs by remember { mutableLongStateOf(0L) }
                var durMs by remember { mutableLongStateOf(0L) }
                var bufMs by remember { mutableLongStateOf(0L) }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, player) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                            player.pause()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                DisposableEffect(player) {
                    val listener = object : Player.Listener {
                        override fun onVideoSizeChanged(videoSize: VideoSize) {
                            if (videoSize.width > 0 && videoSize.height > 0) {
                                videoAspect = (videoSize.width.toFloat() / videoSize.height.toFloat()).coerceIn(0.45f, 2.2f)
                            }
                        }
                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                        }
                    }
                    player.addListener(listener)
                    onDispose {
                        player.removeListener(listener)
                        player.release()
                    }
                }

                LaunchedEffect(player) {
                    while (true) {
                        posMs = player.currentPosition.coerceAtLeast(0L)
                        durMs = player.duration.coerceAtLeast(0L)
                        bufMs = player.bufferedPosition.coerceAtLeast(0L)
                        delay(350L)
                    }
                }

                if (!isFullscreen) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 420.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AdaptiveVideoBox(
                            player = player,
                            aspectRatio = videoAspect,
                            isPlaying = isPlaying,
                            posMs = posMs,
                            durMs = durMs,
                            bufMs = bufMs,
                            isFullscreen = false,
                            onToggleFullscreen = { isFullscreen = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .aspectRatio(videoAspect, matchHeightConstraintsFirst = videoAspect < 1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black)
                        )
                    }
                } else {
                    Dialog(
                        onDismissRequest = { isFullscreen = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        BackHandler { isFullscreen = false }
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            AdaptiveVideoBox(
                                player = player,
                                aspectRatio = videoAspect,
                                isPlaying = isPlaying,
                                posMs = posMs,
                                durMs = durMs,
                                bufMs = bufMs,
                                isFullscreen = true,
                                onToggleFullscreen = { isFullscreen = false },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            } else {
                Text(
                    "Tap Download to play this video",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val ext = file.name.substringAfterLast('.', "").uppercase().ifBlank { "FILE" }
            val badgeColor = when (ext) {
                "PDF" -> Color(0xFFEF4444)
                "APK" -> Color(0xFF10B981)
                "ZIP", "RAR", "7Z" -> Color(0xFFF59E0B)
                "MP3", "WAV", "AAC", "FLAC" -> Color(0xFF8B5CF6)
                else -> MaterialTheme.colorScheme.primary
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = badgeColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = ext.take(4),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = file.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${ext} · ${formatBytes(file.sizeBytes)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${formatBytes(file.sizeBytes)} · ${formatDate(file.dateSeconds)}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (downloadFolderUri != null) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.16f)
                ) {
                    Text(
                        "Downloaded",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (activeTransfer != null) {
            val pctFloat = if (activeTransfer.totalBytes > 0L) {
                (activeTransfer.transferredBytes.toFloat() / activeTransfer.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val animPct by animateFloatAsState(targetValue = pctFloat, animationSpec = tween(220), label = "dlBtnPct")
            val pctInt = (animPct * 100).toInt()
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animPct)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    )
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (activeTransfer.status == TransferStatus.PAUSED) "Paused $pctInt%" else "Downloading $pctInt%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        } else if (downloadFolderUri != null) {
            val isApk = file.name.endsWith(".apk", ignoreCase = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clickable { openDownloadedUri(context, downloadFolderUri, file.name) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            if (isApk) "Install" else "Open With",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .height(42.dp)
                        .clickable { shareDownloadedUris(context, listOf(downloadFolderUri to file.name)) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurface)
                        Text("Share", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(42.dp)
                        .clickable { onDownload() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Download, contentDescription = "Download", modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clickable {
                        onDownload()
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "Download",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

fun openDownloadedUri(context: android.content.Context, rawUri: Uri, fileName: String) {
    try {
        val shareableUri = if (rawUri.scheme == "file") {
            val f = java.io.File(rawUri.path ?: return)
            if (!f.exists()) {
                Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                return
            }
            androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
        } else {
            rawUri
        }
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val mime = when {
            ext == "apk" -> "application/vnd.android.package-archive"
            ext.isNotBlank() -> android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            else -> "*/*"
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(shareableUri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (ext == "apk") {
            context.startActivity(intent)
        } else {
            context.startActivity(Intent.createChooser(intent, "Open with").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
    } catch (_: Throwable) {
        Toast.makeText(context, "Unable to open file", Toast.LENGTH_SHORT).show()
    }
}

fun shareDownloadedUris(context: android.content.Context, pairs: List<Pair<Uri, String>>) {
    try {
        val uris = ArrayList<Uri>()
        val mimes = mutableSetOf<String>()
        for ((rawUri, fileName) in pairs) {
            val shareable = if (rawUri.scheme == "file") {
                val f = java.io.File(rawUri.path ?: continue)
                if (!f.exists()) continue
                androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            } else {
                rawUri
            }
            uris.add(shareable)
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val mime = if (ext.isNotBlank()) {
                android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            } else "*/*"
            mimes.add(mime)
        }
        if (uris.isEmpty()) {
            Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
            return
        }
        val commonMime = if (mimes.size == 1) mimes.first() else "*/*"
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = commonMime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = commonMime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Share").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Throwable) {
        Toast.makeText(context, "Unable to share", Toast.LENGTH_SHORT).show()
    }
}

fun openDownloadedFile(context: android.content.Context, localPath: String, fileName: String) {
    openDownloadedUri(context, Uri.fromFile(java.io.File(localPath)), fileName)
}

fun shareDownloadedFiles(context: android.content.Context, files: List<DriveFile>) {
    try {
        val uris = ArrayList<Uri>()
        val mimes = mutableSetOf<String>()
        for (item in files) {
            val lp = item.localPath ?: continue
            val f = java.io.File(lp)
            if (!f.exists()) continue
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                f
            )
            uris.add(uri)
            val ext = item.name.substringAfterLast('.', "").lowercase()
            val mime = if (ext.isNotBlank()) {
                android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            } else "*/*"
            mimes.add(mime)
        }
        if (uris.isEmpty()) {
            Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
            return
        }
        val commonMime = if (mimes.size == 1) mimes.first() else "*/*"
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = commonMime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = commonMime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Share").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Throwable) {
        Toast.makeText(context, "Unable to share", Toast.LENGTH_SHORT).show()
    }
}

@MediaOptIn(UnstableApi::class)
@Composable
private fun AdaptiveVideoBox(
    player: ExoPlayer,
    aspectRatio: Float,
    isPlaying: Boolean,
    posMs: Long,
    durMs: Long,
    bufMs: Long,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showControls by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    Box(
        modifier = modifier.clickable { showControls = !showControls },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                }
            },
            update = { pv -> if (pv.player !== player) pv.player = player },
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            ) {
                // Compact Center Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(30.dp).clickable {
                            player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(38.dp).clickable {
                            if (player.isPlaying) player.pause() else player.play()
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(30.dp).clickable {
                            val maxDur = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
                            player.seekTo((player.currentPosition + 10_000L).coerceAtMost(maxDur))
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                    }
                }

                // Bottom Buffered Seekbar + Timestamp + Fullscreen
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val safeDur = durMs.coerceAtLeast(1L).toFloat()
                    val playedPct = (posMs / safeDur).coerceIn(0f, 1f)
                    val bufPct = (bufMs / safeDur).coerceIn(0f, 1f)
                    var barSize by remember { mutableStateOf(IntSize.Zero) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .onSizeChanged { barSize = it }
                            .pointerInput(durMs) {
                                detectTapGestures { offset ->
                                    if (barSize.width > 0 && durMs > 0L) {
                                        val frac = (offset.x / barSize.width.toFloat()).coerceIn(0f, 1f)
                                        player.seekTo((durMs * frac).toLong())
                                    }
                                }
                            }
                            .pointerInput(durMs) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    if (barSize.width > 0 && durMs > 0L) {
                                        val frac = (change.position.x / barSize.width.toFloat()).coerceIn(0f, 1f)
                                        player.seekTo((durMs * frac).toLong())
                                    }
                                }
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(bufPct)
                                    .background(Color.White.copy(alpha = 0.48f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(playedPct)
                                    .background(Color.White)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(playedPct)
                                .wrapContentWidth(Alignment.End, unbounded = true)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "${formatPlayerTime(posMs)} / ${formatPlayerTime(durMs)}",
                                fontSize = 10.5.sp,
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(26.dp).clickable {
                                    isMuted = !isMuted
                                    player.volume = if (isMuted) 0f else 1f
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        tint = if (isMuted) Color(0xFFF87171) else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier.height(26.dp).clickable { showSpeedMenu = !showSpeedMenu }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                        Text("${playbackSpeed}x", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                                DropdownMenu(
                                    expanded = showSpeedMenu,
                                    onDismissRequest = { showSpeedMenu = false },
                                    containerColor = Color(0xFF171717)
                                ) {
                                    listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "${spd}x",
                                                    fontSize = 12.sp,
                                                    fontWeight = if (playbackSpeed == spd) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (playbackSpeed == spd) MaterialTheme.colorScheme.primary else Color.White
                                                )
                                            },
                                            onClick = {
                                                playbackSpeed = spd
                                                player.setPlaybackSpeed(spd)
                                                showSpeedMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(26.dp).clickable(onClick = onToggleFullscreen)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                        contentDescription = "Fullscreen",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatPlayerTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun ConfirmDeleteFileDialog(
    file: DriveFile,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    StudyDialogContainer(title = "Delete File?", onDismiss = onDismiss) {
        Text(
            "Are you sure you want to delete \"${file.name}\"?",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        StudyDialogButtons(
            confirmText = "Delete",
            confirmColor = MaterialTheme.colorScheme.error,
            onCancel = onDismiss,
            onConfirm = {
                onConfirm()
            }
        )
    }
}

@Composable
fun RenameAndDescDialog(
    file: DriveFile,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(file.name) }
    var desc by remember { mutableStateOf(file.description) }

    StudyDialogContainer(title = "Edit File", onDismiss = onDismiss) {
        StudyInputField(
            label = "File Name",
            value = name,
            onValueChange = { name = it },
            placeholder = "Enter file name"
        )
        StudyInputField(
            label = "Description",
            value = desc,
            onValueChange = { desc = it },
            placeholder = "Add a note or description...",
            singleLine = false,
            minLines = 3
        )
        StudyDialogButtons(
            confirmText = "Save",
            confirmEnabled = name.trim().isNotEmpty(),
            onCancel = onDismiss,
            onConfirm = {
                onSave(name.trim(), desc.trim())
            }
        )
    }
}

@Composable
fun FileDetailsDialog(
    file: DriveFile,
    spaceTitle: String,
    onDismiss: () -> Unit
) {
    StudyDialogContainer(title = "File Details", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailRow("Name", file.name)
            DetailRow("Folder", spaceTitle)
            DetailRow("Type", file.type.name)
            DetailRow("Size", formatBytes(file.sizeBytes))
            DetailRow("Uploaded", formatDate(file.dateSeconds))
            if (file.description.isNotBlank()) {
                DetailRow("Description", file.description)
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clickable(onClick = onDismiss)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "Close",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun CopyMoveDialog(
    isMove: Boolean,
    spaces: List<DriveSpace>,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    StudyDialogContainer(
        title = if (isMove) "Move to Folder" else "Copy to Folder",
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            spaces.forEach { space ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onConfirm(space.id)
                        }
                ) {
                    Text(
                        space.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NewChannelDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    StudyDialogContainer(title = "New Folder", onDismiss = onDismiss) {
        StudyInputField(
            label = "Folder Name",
            value = title,
            onValueChange = { title = it },
            placeholder = "e.g. Lectures, Documents"
        )
        StudyDialogButtons(
            confirmText = "Create",
            confirmEnabled = title.isNotBlank(),
            onCancel = onDismiss,
            onConfirm = {
                onCreate(title.trim())
            }
        )
    }
}

@Composable
fun RenameFolderDialog(
    currentTitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var title by remember { mutableStateOf(currentTitle) }
    StudyDialogContainer(title = "Rename Folder", onDismiss = onDismiss) {
        StudyInputField(
            label = "Folder Name",
            value = title,
            onValueChange = { title = it },
            placeholder = "Enter new folder name"
        )
        StudyDialogButtons(
            confirmText = "Save",
            confirmEnabled = title.isNotBlank(),
            onCancel = onDismiss,
            onConfirm = {
                onSave(title.trim())
            }
        )
    }
}

@Composable
fun ConfirmDeleteFolderDialog(
    folderName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var confirmText by remember { mutableStateOf("") }
    val isConfirmed = confirmText.trim() == "CONFIRM"

    StudyDialogContainer(title = "Delete Folder", onDismiss = onDismiss) {
        Text(
            "Delete \"$folderName\" and all its files? Type CONFIRM below to proceed.",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        StudyInputField(
            label = "Confirmation",
            value = confirmText,
            onValueChange = { confirmText = it },
            placeholder = "CONFIRM"
        )
        StudyDialogButtons(
            confirmText = "Delete",
            confirmColor = MaterialTheme.colorScheme.error,
            confirmEnabled = isConfirmed,
            onCancel = onDismiss,
            onConfirm = {
                onConfirm()
            }
        )
    }
}

private fun collectDocumentUris(root: DocumentFile?): List<Uri> {
    if (root == null) return emptyList()
    val out = mutableListOf<Uri>()
    val stack = ArrayDeque<DocumentFile>()
    stack.add(root)
    while (stack.isNotEmpty()) {
        val current = stack.removeFirst()
        for (child in current.listFiles()) {
            if (child.isDirectory) {
                stack.addLast(child)
            } else if (child.isFile) {
                out.add(child.uri)
            }
        }
    }
    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadSheet(
    vm: TeleDriveViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uploadError by vm.uploadError.collectAsState()
    var pendingItems by remember { mutableStateOf<List<PendingUpload>>(emptyList()) }
    var description by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                pendingItems = withContext(Dispatchers.IO) { vm.preparePendingUploads(uris) }
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        treeUri?.let { uri ->
            scope.launch {
                val items = withContext(Dispatchers.IO) {
                    val docTree = DocumentFile.fromTreeUri(context, uri)
                    val uris = collectDocumentUris(docTree)
                    if (uris.isNotEmpty()) vm.preparePendingUploads(uris) else emptyList()
                }
                if (items.isNotEmpty()) {
                    pendingItems = items
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Upload Files",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clickable { filePicker.launch(arrayOf("*/*")) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Select File", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clickable { folderPicker.launch(null) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Select Folder", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            if (pendingItems.isNotEmpty()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(max = 170.dp)
                ) {
                    itemsIndexed(pendingItems, key = { _, item -> item.id }) { idx, item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = item.name,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    formatBytes(item.sizeBytes),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(
                                    onClick = { pendingItems = pendingItems.filterNot { it.id == item.id } },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Remove",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                "Max upload size: 2 GB per file",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            StudyInputField(
                label = "Description (optional)",
                value = description,
                onValueChange = { description = it },
                placeholder = "Add note for these files..."
            )

            uploadError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (pendingItems.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clickable(enabled = pendingItems.isNotEmpty()) {
                        vm.startUploads(pendingItems, description)
                        onDismiss()
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "Start Upload",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pendingItems.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransfersSheet(
    transfers: List<TransferItem>,
    onPause: (TransferItem) -> Unit,
    onResume: (TransferItem) -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onCancel: (TransferItem) -> Unit,
    onCancelAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeDownloadsCount = transfers.count { !it.isUpload && it.status == TransferStatus.ACTIVE }
    val pausedDownloadsCount = transfers.count { !it.isUpload && it.status == TransferStatus.PAUSED }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val cancellingIds = remember { mutableStateMapOf<String, Boolean>() }
    var isCancellingAll by remember { mutableStateOf(false) }
    var showCancelAllConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        "Active Transfers",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Pause keeps progress · Cancel resets to 0",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeDownloadsCount > 0 || pausedDownloadsCount > 0) {
                        val showPauseAll = activeDownloadsCount > 0
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable {
                                if (showPauseAll) onPauseAll() else onResumeAll()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    if (showPauseAll) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    if (showPauseAll) "Pause All" else "Resume All",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (transfers.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEF4444).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f)),
                            modifier = Modifier.clickable(enabled = !isCancellingAll) {
                                showCancelAllConfirm = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = Color(0xFFEF4444)
                                )
                                Text(
                                    if (isCancellingAll) "Cancelling..." else "Cancel All",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFEF4444),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (transfers.isEmpty()) {
                Text(
                    "No active transfers",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    items(transfers, key = { it.id }) { t ->
                        val pct = if (t.totalBytes > 0) (t.transferredBytes.toFloat() / t.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                        val isCancelling = isCancellingAll || (cancellingIds[t.id] == true)
                        val rowAlpha by animateFloatAsState(
                            targetValue = if (isCancelling) 0.28f else 1f,
                            animationSpec = tween(320),
                            label = "cancelAlpha"
                        )
                        val rowScale by animateFloatAsState(
                            targetValue = if (isCancelling) 0.96f else 1f,
                            animationSpec = tween(320),
                            label = "cancelScale"
                        )
                        val rowBg by animateColorAsState(
                            targetValue = if (isCancelling) Color(0xFFEF4444).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                            animationSpec = tween(240),
                            label = "cancelBg"
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = rowBg,
                            border = BorderStroke(1.dp, if (isCancelling) Color(0xFFEF4444).copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .graphicsLayer {
                                    alpha = rowAlpha
                                    scaleX = rowScale
                                    scaleY = rowScale
                                }
                                .animateItem(
                                    fadeInSpec = tween(220),
                                    fadeOutSpec = tween(280),
                                    placementSpec = tween(260)
                                )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${if (t.isUpload) "↑" else "↓"} ${t.name}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isCancelling) {
                                            Text(
                                                "Cancelling...",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFEF4444)
                                            )
                                        } else {
                                            when (t.status) {
                                                TransferStatus.QUEUED -> {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            "QUEUED",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                TransferStatus.PAUSED -> {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.surface
                                                    ) {
                                                        Text(
                                                            "PAUSED",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                else -> {
                                                    Text(
                                                        formatSpeed(t.speedBytesPerSec),
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            val isBackup = t.id.startsWith("backup_up_")
                                            if (!isBackup && (t.status == TransferStatus.ACTIVE || t.status == TransferStatus.PAUSED)) {
                                                IconButton(
                                                    onClick = {
                                                        if (t.status == TransferStatus.ACTIVE) onPause(t) else onResume(t)
                                                    },
                                                    modifier = Modifier.size(22.dp)
                                                ) {
                                                    Icon(
                                                        if (t.status == TransferStatus.ACTIVE) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = if (t.status == TransferStatus.ACTIVE) "Pause" else "Resume",
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            if (!isBackup) {
                                                IconButton(
                                                    onClick = {
                                                        cancellingIds[t.id] = true
                                                        scope.launch {
                                                            kotlinx.coroutines.delay(340L)
                                                            onCancel(t)
                                                            cancellingIds.remove(t.id)
                                                        }
                                                    },
                                                    modifier = Modifier.size(22.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp))
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "${formatBytes(t.transferredBytes)} / ${formatBytes(t.totalBytes)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "${(pct * 100).toInt()}%",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showCancelAllConfirm) {
        StudyDialogContainer(title = "Cancel all transfers?", onDismiss = { showCancelAllConfirm = false }) {
            Text(
                "Are you sure you want to cancel all active transfers?",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f).height(40.dp).clickable { showCancelAllConfirm = false }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Keep", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFEF4444),
                    modifier = Modifier.weight(1f).height(40.dp).clickable {
                        showCancelAllConfirm = false
                        isCancellingAll = true
                        scope.launch {
                            kotlinx.coroutines.delay(360L)
                            onCancelAll()
                            isCancellingAll = false
                        }
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Cancel All", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSheetDialog(
    vm: TeleDriveViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vaultUnlocked by vm.vaultUnlocked.collectAsState()
    val vaultFiles by vm.vaultFiles.collectAsState()
    val vaultLoading by vm.vaultLoading.collectAsState()
    val vaultBusy by vm.vaultBusy.collectAsState()
    val vaultChecking by vm.vaultChecking.collectAsState()
    val vaultHasCloudPassword by vm.vaultHasCloudPassword.collectAsState()
    val transfers by vm.transfers.collectAsState()
    val hasPw = vaultHasCloudPassword || vm.hasVaultPassword(context)

    LaunchedEffect(Unit) {
        vm.prepareVaultOpen(context)
    }

    var pwInput by remember { mutableStateOf("") }
    var pwConfirm by remember { mutableStateOf("") }
    var pwError by remember { mutableStateOf<String?>(null) }
    var showChangePwDialog by remember { mutableStateOf(false) }

    val vaultPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            vm.uploadVaultFiles(uris)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text("Encrypted Vault", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(if (vaultUnlocked) "${vaultFiles.size} items" else "Locked", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (vaultUnlocked) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable(enabled = !vaultBusy) { vaultPicker.launch(arrayOf("*/*")) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
                                    Text("Upload", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.clickable(enabled = !vaultBusy) { showChangePwDialog = true }
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Key, contentDescription = "Change Password", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.clickable { vm.lockVault() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurface)
                                    Text("Lock", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                if (vaultChecking && !vaultUnlocked) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            Text("Checking Vault...", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else if (!vaultUnlocked) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                Text(
                                    if (hasPw) "Unlock Vault" else "Create Vault Password",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                StudyInputField(
                                    label = "Password",
                                    value = pwInput,
                                    onValueChange = {
                                        pwInput = it
                                        pwError = null
                                    },
                                    placeholder = "Minimum 6 characters",
                                    isPassword = true
                                )
                                if (!hasPw) {
                                    StudyInputField(
                                        label = "Confirm Password",
                                        value = pwConfirm,
                                        onValueChange = {
                                            pwConfirm = it
                                            pwError = null
                                        },
                                        placeholder = "Re-enter password",
                                        isPassword = true
                                    )
                                }
                                pwError?.let {
                                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .clickable {
                                            if (!hasPw) {
                                                if (pwInput.length < 6) {
                                                    pwError = "Use at least 6 characters"
                                                } else if (pwInput != pwConfirm) {
                                                    pwError = "Passwords do not match"
                                                } else {
                                                    vm.setupVaultPassword(context, pwInput)
                                                    pwInput = ""
                                                    pwConfirm = ""
                                                }
                                            } else {
                                                val lockRem = vm.vaultLockoutRemainingSeconds()
                                                if (lockRem > 0) {
                                                    pwError = "Try again in ${lockRem}s"
                                                } else if (!vm.unlockVault(context, pwInput)) {
                                                    val rem = vm.vaultLockoutRemainingSeconds()
                                                    pwError = if (rem > 0) "Too many attempts. Wait ${rem}s" else "Incorrect password"
                                                } else {
                                                    pwInput = ""
                                                }
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            if (hasPw) "Unlock" else "Save Password",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val vaultTransfers = transfers.filter { it.id.startsWith("vault_") }
                    if (vaultTransfers.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            vaultTransfers.forEach { vt ->
                                val pct = if (vt.totalBytes > 0L) (vt.transferredBytes.toFloat() / vt.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${if (vt.isUpload) "↑" else "↓"} ${vt.name}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (vt.status == TransferStatus.PAUSED) {
                                                    Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) {
                                                        Text("PAUSED", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                                    }
                                                } else {
                                                    Text(
                                                        text = "${(pct * 100).toInt()}% · ${formatSpeed(vt.speedBytesPerSec)}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                if (vt.status == TransferStatus.ACTIVE || vt.status == TransferStatus.PAUSED) {
                                                    IconButton(
                                                        onClick = {
                                                            if (vt.status == TransferStatus.ACTIVE) vm.pauseTransfer(vt) else vm.resumeTransfer(vt)
                                                        },
                                                        modifier = Modifier.size(22.dp)
                                                    ) {
                                                        Icon(
                                                            if (vt.status == TransferStatus.ACTIVE) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                            contentDescription = if (vt.status == TransferStatus.ACTIVE) "Pause" else "Resume",
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { vm.cancelTransfer(vt) },
                                                    modifier = Modifier.size(22.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                        LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp)))
                                    }
                                }
                            }
                        }
                    } else if (vaultBusy || vaultLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
                    }
                    if (!vaultLoading && vaultFiles.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No files in Vault", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(vaultFiles, key = { "${it.chatId}_${it.messageId}" }) { vf ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(vf.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${formatBytes(vf.sizeBytes)} · ${formatDate(vf.dateSeconds)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(
                                            onClick = {
                                                vm.decryptVaultFile(vf, saveToDownloads = false) { outFile ->
                                                    if (outFile != null) {
                                                        openDownloadedFile(context, outFile.absolutePath, outFile.name)
                                                    } else {
                                                        Toast.makeText(context, "Unable to open", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                vm.decryptVaultFile(vf, saveToDownloads = true) { outFile ->
                                                    Toast.makeText(context, if (outFile != null) "Saved" else "Failed", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = "Download", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { vm.deleteVaultFile(vf) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChangePwDialog) {
        var curPw by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        var confPw by remember { mutableStateOf("") }
        var changeErr by remember { mutableStateOf<String?>(null) }
        StudyDialogContainer(title = "Change Vault Password", onDismiss = { if (!vaultBusy) showChangePwDialog = false }) {
            StudyInputField(
                label = "Current Password",
                value = curPw,
                onValueChange = { curPw = it; changeErr = null },
                placeholder = "Enter current password",
                isPassword = true
            )
            StudyInputField(
                label = "New Password",
                value = newPw,
                onValueChange = { newPw = it; changeErr = null },
                placeholder = "Minimum 6 characters",
                isPassword = true
            )
            StudyInputField(
                label = "Confirm Password",
                value = confPw,
                onValueChange = { confPw = it; changeErr = null },
                placeholder = "Re-enter new password",
                isPassword = true
            )
            changeErr?.let {
                Text(it, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.error)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clickable(enabled = !vaultBusy) {
                        if (newPw.length < 6) {
                            changeErr = "Use at least 6 characters"
                        } else if (newPw != confPw) {
                            changeErr = "Passwords do not match"
                        } else {
                            vm.changeVaultPassword(context, curPw, newPw) { ok ->
                                if (ok) {
                                    showChangePwDialog = false
                                    Toast.makeText(context, "Password updated", Toast.LENGTH_SHORT).show()
                                } else {
                                    changeErr = "Incorrect current password"
                                }
                            }
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        if (vaultBusy) "Updating..." else "Update Password",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacySettingsScreen(
    appLockEnabled: Boolean,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onChangePin: (String, String) -> Boolean,
    onDisablePin: (String) -> Boolean
) {
    var subPage by remember { mutableStateOf("main") } // main | set | change | disable
    var pinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var errText by remember { mutableStateOf<String?>(null) }

    fun openSubPage(page: String) {
        pinInput = ""
        newPinInput = ""
        confirmPinInput = ""
        errText = null
        subPage = page
    }

    BackHandler(enabled = subPage != "main") {
        subPage = "main"
    }

    val headerTitle = when (subPage) {
        "set" -> "Set 6-Digit PIN"
        "change" -> "Change App Lock PIN"
        "disable" -> "Disable App Lock"
        else -> "Privacy"
    }
    val headerSubtitle = when (subPage) {
        "set" -> "Protect TeleDrive on launch"
        "change" -> "Requires old 6-digit PIN"
        "disable" -> "Enter current PIN to turn off"
        else -> "App Lock & Security"
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(40.dp).clickable {
                        if (subPage == "main") onBack() else subPage = "main"
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                    }
                }
                Column {
                    Text(headerTitle, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(headerSubtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            AnimatedContent(
                targetState = subPage,
                transitionSpec = {
                    if (targetState != "main") {
                        (slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(180)) { -it / 6 } + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(tween(220)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(160)))
                    }
                },
                label = "privacy_subpage"
            ) { page ->
            when (page) {
                "main" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.Lock,
                                title = "App Lock",
                                subtitle = "Ask 6-digit PIN every time TeleDrive opens",
                                checked = appLockEnabled,
                                onCheckedChange = { wantOn ->
                                    if (wantOn) openSubPage("set") else openSubPage("disable")
                                }
                            )
                            if (appLockEnabled) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                SettingsActionRow(
                                    icon = Icons.Rounded.Key,
                                    title = "Change App Lock PIN",
                                    subtitle = "Requires old 6-digit PIN",
                                    actionText = "Change",
                                    onClick = { openSubPage("change") }
                                )
                            }
                        }
                    }
                }

                "set" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudyInputField(
                                label = "6-digit PIN",
                                value = pinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pinInput = it; errText = null } },
                                placeholder = "Enter 6-digit PIN",
                                isPassword = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            StudyInputField(
                                label = "Confirm PIN",
                                value = confirmPinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPinInput = it; errText = null } },
                                placeholder = "Re-enter 6-digit PIN",
                                isPassword = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            errText?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp) }
                            Button(
                                onClick = {
                                    when {
                                        pinInput.length != 6 -> errText = "Enter 6 digits"
                                        pinInput != confirmPinInput -> errText = "PINs do not match"
                                        else -> {
                                            onSetPin(pinInput)
                                            subPage = "main"
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Save PIN", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                "change" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudyInputField(
                                label = "Old PIN",
                                value = pinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pinInput = it; errText = null } },
                                placeholder = "Enter old 6-digit PIN",
                                isPassword = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            StudyInputField(
                                label = "New PIN",
                                value = newPinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newPinInput = it; errText = null } },
                                placeholder = "Enter new 6-digit PIN",
                                isPassword = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            StudyInputField(
                                label = "Confirm New PIN",
                                value = confirmPinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPinInput = it; errText = null } },
                                placeholder = "Re-enter new 6-digit PIN",
                                isPassword = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            errText?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp) }
                            Button(
                                onClick = {
                                    when {
                                        pinInput.length != 6 -> errText = "Enter old 6-digit PIN"
                                        newPinInput.length != 6 -> errText = "Enter new 6-digit PIN"
                                        newPinInput != confirmPinInput -> errText = "New PINs do not match"
                                        !onChangePin(pinInput, newPinInput) -> errText = "Incorrect old PIN"
                                        else -> subPage = "main"
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Update PIN", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                "disable" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudyInputField(
                                label = "6-digit PIN",
                                value = pinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pinInput = it; errText = null } },
                                placeholder = "Enter 6-digit PIN",
                                isPassword = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            errText?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp) }
                            Button(
                                onClick = {
                                    if (!onDisablePin(pinInput)) errText = "Incorrect PIN" else subPage = "main"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Disable App Lock", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun StorageSettingsScreen(
    files: List<DriveFile>,
    onBack: () -> Unit
) {
    val docExts = remember {
        setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "rtf", "odt", "ods", "odp")
    }
    val audioExts = remember {
        setOf("mp3", "m4a", "wav", "ogg", "opus", "flac", "aac", "amr", "wma")
    }

    data class StorageBucket(
        val label: String,
        val countLabel: String,
        val bytes: Long,
        val pct: Float,
        val color: Color,
        val icon: ImageVector
    )

    var videoBytes = 0L; var videoCount = 0
    var photoBytes = 0L; var photoCount = 0
    var docBytes = 0L; var docCount = 0
    var audioBytes = 0L; var audioCount = 0
    var otherBytes = 0L; var otherCount = 0

    for (f in files) {
        val ext = f.name.substringAfterLast('.', "").lowercase()
        when {
            f.type == FileType.VIDEO || ext in setOf("mp4", "mkv", "mov", "avi", "webm", "flv", "3gp") -> {
                videoBytes += f.sizeBytes; videoCount++
            }
            f.type == FileType.PHOTO || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp") -> {
                photoBytes += f.sizeBytes; photoCount++
            }
            ext in audioExts -> {
                audioBytes += f.sizeBytes; audioCount++
            }
            ext in docExts -> {
                docBytes += f.sizeBytes; docCount++
            }
            else -> {
                otherBytes += f.sizeBytes; otherCount++
            }
        }
    }

    val totalBytes = (videoBytes + photoBytes + docBytes + audioBytes + otherBytes).coerceAtLeast(1L)
    val buckets = listOf(
        StorageBucket("Videos", "Total $videoCount Videos", videoBytes, (videoBytes * 100f / totalBytes), Color(0xFF5B9BD5), Icons.Rounded.PlayCircle),
        StorageBucket("Photos", "Total $photoCount Photos", photoBytes, (photoBytes * 100f / totalBytes), Color(0xFF52B788), Icons.Rounded.Image),
        StorageBucket("Documents", "Total $docCount Documents · PDF, Word, Excel, PPT", docBytes, (docBytes * 100f / totalBytes), Color(0xFFD4A373), Icons.Rounded.Description),
        StorageBucket("Audio", "Total $audioCount Audio files", audioBytes, (audioBytes * 100f / totalBytes), Color(0xFF9B89B3), Icons.Rounded.MusicNote),
        StorageBucket("Other", "Total $otherCount Other files · ZIP, APK & more", otherBytes, (otherBytes * 100f / totalBytes), Color(0xFF71717A), Icons.Rounded.Inventory2)
    )
    val actualTotal = videoBytes + photoBytes + docBytes + audioBytes + otherBytes

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(40.dp).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                    }
                }
                Column {
                    Text("Storage", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Breakdown out of 100%", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("Total TeleDrive Used", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatBytes(actualTotal), fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("${files.size} files · 100%", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        buckets.filter { it.bytes > 0L }.forEach { b ->
                            Box(
                                modifier = Modifier
                                    .weight((b.bytes.toFloat() / totalBytes.toFloat()).coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .background(b.color)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            buckets.take(3).forEach { b ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(b.color))
                                    Text("${b.label} ${"%.1f".format(b.pct)}%", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            buckets.drop(3).forEach { b ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(b.color))
                                    Text("${b.label} ${"%.1f".format(b.pct)}%", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    buckets.forEachIndexed { idx, b ->
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = b.color.copy(alpha = 0.14f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(b.icon, contentDescription = null, tint = b.color, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Column {
                                        Text(b.label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                        Text(b.countLabel, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatBytes(b.bytes), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${"%.1f".format(b.pct)}%", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = b.color)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((b.pct / 100f).coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(b.color)
                                )
                            }
                        }
                        if (idx < buckets.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupSettingsScreen(
    settings: AppSettings,
    spaces: List<DriveSpace>,
    onBack: () -> Unit,
    onToggleBackup: (Boolean) -> Unit,
    onSelectDestination: (Long) -> Unit,
    onSelectNetwork: (String) -> Unit,
    onAddFolder: (String) -> Unit,
    onToggleFolder: (String) -> Unit,
    onRemoveFolder: (String) -> Unit
) {
    val context = LocalContext.current
    val backupFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        treeUri?.let { uri ->
            val pickedName = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri)?.name
                ?.substringAfterLast('/')
                ?.trim()
                .orEmpty()
            if (pickedName.isNotBlank()) {
                onAddFolder(pickedName)
            }
        }
    }
    val mediaPerms = remember {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                android.Manifest.permission.READ_MEDIA_IMAGES,
                android.Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    val mediaPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) {
            onToggleBackup(true)
        } else {
            Toast.makeText(context, "Media permission required for Auto Backup", Toast.LENGTH_SHORT).show()
        }
    }
    fun ensureMediaPermissionAndEnableBackup() {
        val hasAll = mediaPerms.any {
            androidx.core.content.ContextCompat.checkSelfPermission(context, it) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } || (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED)
        if (hasAll) {
            onToggleBackup(true)
        } else {
            mediaPermLauncher.launch(mediaPerms)
        }
    }
    var showDestMenu by remember { mutableStateOf(false) }
    var showNetMenu by remember { mutableStateOf(false) }
    val destTitle = spaces.firstOrNull { it.id == settings.backupChatId }?.title
        ?: spaces.firstOrNull { it.isSavedMessages }?.title
        ?: "My Space"
    val netLabel = when (settings.backupNetworkMode) {
        "DATA" -> "Data only"
        "BOTH" -> "Wi-Fi + Data"
        "NONE" -> "None"
        else -> "Wi-Fi only"
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(40.dp).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                    }
                }
                Column {
                    Text("Backup", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Photos & Videos", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingsToggleRow(
                    icon = Icons.Rounded.CloudUpload,
                    title = "Auto Backup",
                    subtitle = "Automatically upload photos & videos once",
                    checked = settings.backupEnabled,
                    onCheckedChange = { wantOn ->
                        if (wantOn) ensureMediaPermissionAndEnableBackup() else onToggleBackup(false)
                    }
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BackupDropdownRow(
                        icon = Icons.Rounded.Folder,
                        title = "Backup Destination",
                        subtitle = "Where new media is saved",
                        selectedLabel = destTitle,
                        expanded = showDestMenu,
                        onExpand = { showDestMenu = true },
                        onDismiss = { showDestMenu = false }
                    ) {
                        spaces.forEach { sp ->
                            val isSel = sp.title == destTitle
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        sp.title,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onSelectDestination(sp.id)
                                    showDestMenu = false
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    BackupDropdownRow(
                        icon = Icons.Rounded.Wifi,
                        title = "Upload Over",
                        subtitle = "Choose network for auto upload",
                        selectedLabel = netLabel,
                        expanded = showNetMenu,
                        onExpand = { showNetMenu = true },
                        onDismiss = { showNetMenu = false }
                    ) {
                        listOf(
                            "WIFI" to "Wi-Fi only",
                            "DATA" to "Data only",
                            "BOTH" to "Wi-Fi + Data",
                            "NONE" to "None"
                        ).forEach { (code, label) ->
                            val isSel = code == settings.backupNetworkMode
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        label,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onSelectNetwork(code)
                                    showNetMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "DEVICE FOLDERS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { backupFolderPicker.launch(null) }) {
                    Text("+ Choose Folder", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val folders = settings.backupAllFolders.toList().sorted()
                    if (folders.isEmpty()) {
                        Text(
                            "No folders selected yet. Tap + Choose Folder to add.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        folders.forEachIndexed { idx, name ->
                            val enabled = name in settings.backupFolders
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleFolder(name) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    SettingsBadgeIcon(Icons.Rounded.Folder)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(if (enabled) "Auto backup on" else "Off", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = { onRemoveFolder(name) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove folder",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { onToggleFolder(name) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                            if (idx < folders.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun BackupDropdownRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selectedLabel: String,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    menuContent: @Composable ColumnScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.clickable(onClick = onExpand)
            ) {
                Text(
                    selectedLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismiss,
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                content = menuContent
            )
        }
    }
}
