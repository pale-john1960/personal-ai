package com.personalai.app.ui.screens

import android.Manifest
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalai.app.R
import com.personalai.app.domain.Message
import com.personalai.app.domain.MessageKind
import com.personalai.app.domain.MessageRole
import com.personalai.app.domain.Scenario
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.ArtworkImage
import com.personalai.app.ui.components.BackgroundMode
import com.personalai.app.ui.components.FaintArtworkBackground
import com.personalai.app.ui.components.PersonaAvatar
import com.personalai.app.ui.components.RichMessageText
import com.personalai.app.ui.components.StatusDot
import kotlinx.coroutines.launch

/**
 * One conversation. Streams the live reply per chat (never into another
 * conversation), shows model-suggested choices under every Game Maker answer,
 * renders rich Markdown, and keeps images, copy buttons and a scroll-to-latest
 * button in reach.
 */
@Composable
fun ChatScreen(
    vm: AppViewModel,
    chatId: Long,
    onBack: () -> Unit,
    onEditPersona: (Long) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenModels: () -> Unit,
) {
    val messages by vm.messages.collectAsState()
    val personas by vm.personas.collectAsState()
    val chats by vm.chats.collectAsState()
    val generations by vm.generations.collectAsState()
    val settings by vm.settings.collectAsState()
    val engineStatus by vm.engineStatus.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val generation = generations[chatId]
    val generating = generation != null

    val chat = chats.firstOrNull { it.id == chatId }
    val persona = personas.firstOrNull { it.id == chat?.personaId }
    val capabilities = remember(persona) {
        persona?.let { vm.capabilitiesFor(it) } ?: com.personalai.app.domain.ModelCapabilities()
    }

    var input by remember { mutableStateOf("") }
    var attachMenu by remember { mutableStateOf(false) }
    var useSearch by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    var exportDialog by remember { mutableStateOf<String?>(null) }
    var imageDialog by remember { mutableStateOf(false) }
    var pendingImage by remember { mutableStateOf<String?>(null) }
    var pendingFile by remember { mutableStateOf<Pair<String, String>?>(null) }
    var imagePreview by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val atBottom by remember { derivedStateOf { !listState.canScrollForward } }

    // Tell the ViewModel which conversation is on screen so it starts
    // observing that chat's messages. Without this the chat opened empty
    // (the v0.4.1 "blank chat screen" report).
    LaunchedEffect(chatId) { vm.openChat(chatId) }

    fun scrollToLatest() {
        scope.launch {
            val last = messages.size - 1
            if (last >= 0) listState.animateScrollToItem(last)
        }
    }

    // Scroll when a reply STARTS and when it ENDS — not on every token, so
    // the user can scroll up to read while the model keeps typing.
    LaunchedEffect(generating) {
        if (settings.autoScrollEnabled) scrollToLatest()
    }
    LaunchedEffect(messages.size) {
        if (settings.autoScrollEnabled) scrollToLatest()
    }

    // Dictation: runtime RECORD_AUDIO permission, then platform
    // SpeechRecognizer → plain text message (app code).
    val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.chat_dictate))
    }
    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) input = spoken
    }
    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching { speechLauncher.launch(speechIntent) }
                .onFailure { vm.notify(R.string.chat_notice_dictation_unavailable) }
        } else {
            vm.notify(R.string.chat_notice_mic_needed)
        }
    }

    fun startDictation() {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            runCatching { speechLauncher.launch(speechIntent) }
                .onFailure { vm.notify(R.string.chat_notice_dictation_unavailable) }
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Ask Image: the picked photo is copied into app storage so it can be
    // shown again in the chat history (and cleaned up with the chat).
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            vm.importAttachment(uri, chatId) { path ->
                if (path != null) {
                    pendingImage = path
                    vm.notify(R.string.chat_notice_image_attached)
                } else {
                    vm.notify(R.string.chat_notice_image_unreadable)
                }
            }
        }
    }

    // Text file attach (SAF): shown as a chip; sent along with your message.
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()
                    ?.use { it.readText() }?.take(4000)
            }.getOrNull()
            if (text.isNullOrBlank()) {
                vm.notify(R.string.chat_notice_file_unreadable)
            } else {
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
                pendingFile = name to text
            }
        }
    }

    val backgroundMode = remember(settings.backgroundMode) { BackgroundMode.byId(settings.backgroundMode) }

    Box(Modifier.fillMaxSize()) {
        FaintArtworkBackground(asset = persona?.backgroundAsset, mode = backgroundMode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            ChatHeader(
                vm = vm,
                persona = persona,
                generating = generating,
                engineStatus = engineStatus,
                onBack = onBack,
                onEditPersona = onEditPersona,
                onShare = { exportDialog = "pending" },
                onOpenModels = onOpenModels,
            )

            Box(Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(messages.size, key = { messages[it].id }) { index ->
                        val message = messages[index]
                        MessageBubble(
                            message = message,
                            persona = persona,
                            onCopy = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(vm.textForCopy(message.text))) },
                            onSpeak = { vm.speak(message.text) },
                            speechOutput = capabilities.speechOutput,
                            onChoose = { vm.chooseOption(chatId, it) },
                            onImage = { imagePreview = it },
                            onRetry = { vm.retryLast(chatId) },
                        )
                    }

                    if (generating) {
                        item(key = "streaming") {
                            StreamingBubble(
                                text = generation.text,
                                queued = generation.queued,
                                persona = persona,
                                onDevice = vm.usesOnDeviceEngine(persona),
                            )
                        }
                    }
                }

                // Scroll to latest (only when the user has scrolled up).
                androidx.compose.animation.AnimatedVisibility(
                    visible = !atBottom,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                ) {
                    Surface(
                        onClick = { scrollToLatest() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    ) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.chat_scroll_to_bottom),
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }

            Composer(
                value = input,
                onValueChange = { input = it },
                capabilities = capabilities,
                webSearchEnabled = settings.webSearchEnabled,
                useSearch = useSearch,
                onToggleSearch = { useSearch = !useSearch },
                pendingImage = pendingImage,
                onClearImage = { pendingImage = null },
                pendingFile = pendingFile,
                onClearFile = { pendingFile = null },
                attachMenu = attachMenu,
                onAttachMenu = { attachMenu = it },
                onPickImage = { imagePicker.launch("image/*") },
                onPickFile = { fileLauncher.launch(arrayOf("text/*")) },
                onDictate = { startDictation() },
                generating = generating,
                onSend = {
                    val text = input
                    if (text.isBlank() && pendingImage == null && pendingFile == null) return@Composer
                    val composed = buildString {
                        pendingFile?.let { append("${it.first}:\n${it.second}\n\n") }
                        append(text)
                    }
                    vm.sendMessage(
                        chatId = chatId,
                        text = composed,
                        imagePaths = listOfNotNull(pendingImage),
                        useSearch = useSearch,
                    )
                    input = ""
                    pendingImage = null
                    pendingFile = null
                },
                onStop = { vm.stopGeneration(chatId) },
                onImageGen = { imageDialog = true },
            )
        }
    }

    if (imageDialog) {
        ImageGenerationDialog(
            onDismiss = { imageDialog = false },
            onGenerate = { prompt ->
                imageDialog = false
                vm.requestImageGeneration(chatId, prompt)
            },
        )
    }

    exportDialog?.let { pending ->
        var transcript by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(pending) { transcript = vm.exportTranscript(chatId) }
        AlertDialog(
            onDismissRequest = { exportDialog = null },
            title = { Text(stringResource(R.string.chat_export_title)) },
            text = {
                Text(
                    transcript ?: stringResource(R.string.loading),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 12,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    transcript?.let { clipboard.setText(androidx.compose.ui.text.AnnotatedString(it)) }
                    vm.notify(R.string.chat_export_copied)
                    exportDialog = null
                }) { Text(stringResource(R.string.chat_export_copy)) }
            },
            dismissButton = {
                TextButton(onClick = { exportDialog = null }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    imagePreview?.let { path ->
        AlertDialog(
            onDismissRequest = { imagePreview = null },
            text = {
                ArtworkImage(
                    asset = path,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            },
            confirmButton = {
                TextButton(onClick = { imagePreview = null }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}

@Composable
private fun ChatHeader(
    vm: AppViewModel,
    persona: com.personalai.app.domain.Persona?,
    generating: Boolean,
    engineStatus: String,
    onBack: () -> Unit,
    onEditPersona: (Long) -> Unit,
    onShare: () -> Unit,
    onOpenModels: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        persona?.let {
            PersonaAvatar(
                name = it.name,
                avatarAsset = it.avatarAsset,
                colorIndex = it.name.hashCode(),
                size = 40.dp,
                modifier = Modifier.clickable { onEditPersona(it.id) },
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = it.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onEditPersona(it.id) },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (generating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(10.dp),
                            strokeWidth = 1.5.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    val liveLabel = if (generating) engineStatus else vm.engineLabelFor(persona)
                    StatusDot(text = liveLabel, active = vm.isEngineReady(persona))
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.chat_manage_models),
                        modifier = Modifier
                            .size(11.dp)
                            .clickable { onOpenModels() },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } ?: run {
            Text(
                text = stringResource(R.string.chat_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
        }
        IconButton(onClick = onShare) {
            Icon(Icons.Rounded.IosShare, contentDescription = stringResource(R.string.chat_export_title))
        }
    }
}

@Composable
private fun MessageBubble(
    message: Message,
    persona: com.personalai.app.domain.Persona?,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    speechOutput: Boolean,
    onChoose: (String) -> Unit,
    onImage: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val isUser = message.role == MessageRole.USER
    val isNotice = message.kind == MessageKind.NOTICE
    if (isNotice) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        return
    }
    if (message.kind == MessageKind.ERROR) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        if (!isUser) {
            PersonaAvatar(
                name = persona?.name ?: "AI",
                avatarAsset = persona?.avatarAsset,
                colorIndex = (persona?.name ?: "").hashCode(),
                size = 30.dp,
            )
            Spacer(Modifier.width(8.dp))
        }
        Surface(
            shape = if (isUser) {
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
            } else {
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp)
            },
            color = if (isUser) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                // Attached photos stay visible in the history.
                if (message.imagePaths.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        message.imagePaths.take(3).forEach { path ->
                            ArtworkImage(
                                asset = path,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onImage(path) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                message.imageAsset?.let {
                    ArtworkImage(
                        asset = it,
                        contentDescription = null,
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.height(6.dp))
                }
                if (message.text.isNotBlank()) {
                    RichMessageText(
                        text = message.text,
                        modifier = Modifier.widthIn(max = 280.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 2.dp),
                ) {
                    if (!isUser && speechOutput && message.text.isNotBlank()) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.chat_speak),
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .clickable { onSpeak() },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    if (message.text.isNotBlank()) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.chat_copy_message),
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .clickable { onCopy() },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }

    // Model-suggested choices live directly under the answer.
    if (!isUser && message.choices.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Column(Modifier.padding(start = 38.dp)) {
            Text(
                text = stringResource(R.string.choices_suggested),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            message.choices.take(3).forEach { choice ->
                Surface(
                    onClick = { onChoose(choice) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(vertical = 2.dp),
                ) {
                    Text(
                        text = choice,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/** The live reply bubble: renders partial Markdown and animates three dots
 *  while the first token is still on its way. */
@Composable
private fun StreamingBubble(
    text: String,
    queued: Boolean,
    persona: com.personalai.app.domain.Persona?,
    onDevice: Boolean,
) {
    Row(verticalAlignment = Alignment.Bottom) {
        PersonaAvatar(
            name = persona?.name ?: "AI",
            avatarAsset = persona?.avatarAsset,
            colorIndex = (persona?.name ?: "").hashCode(),
            size = 30.dp,
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (text.isNotBlank()) {
                    RichMessageText(
                        text = text,
                        modifier = Modifier.widthIn(max = 280.dp),
                    )
                } else {
                    // Model loading / first-token wait indicator
                    Column {
                        Text(
                            text = when {
                                queued -> stringResource(R.string.chat_waiting_engine)
                                onDevice -> stringResource(R.string.chat_loading_model)
                                else -> stringResource(R.string.chat_thinking)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(
                            modifier = Modifier
                                .widthIn(min = 120.dp)
                                .padding(top = 6.dp),
                        )
                    }
                    TypingDots()
                }
            }
        }
    }
}

/** Three dots that breathe in sequence — never a frozen "…" while waiting. */
@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 8.dp)) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(450, delayMillis = index * 140),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$index",
            )
            Box(
                Modifier
                    .size(7.dp)
                    .alpha(alpha)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}

@Composable
private fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    capabilities: com.personalai.app.domain.ModelCapabilities,
    webSearchEnabled: Boolean,
    useSearch: Boolean,
    onToggleSearch: () -> Unit,
    pendingImage: String?,
    onClearImage: () -> Unit,
    pendingFile: Pair<String, String>?,
    onClearFile: () -> Unit,
    attachMenu: Boolean,
    onAttachMenu: (Boolean) -> Unit,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onDictate: () -> Unit,
    generating: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onImageGen: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            pendingImage?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ArtworkImage(
                        asset = it,
                        contentDescription = null,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.chat_image_attached),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClearImage) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.chat_remove_attachment))
                    }
                }
            }
            pendingFile?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        it.first,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClearFile) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.chat_remove_attachment))
                    }
                }
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Box {
                    IconButton(onClick = { onAttachMenu(true) }) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.chat_attach))
                    }
                    DropdownMenu(expanded = attachMenu, onDismissRequest = { onAttachMenu(false) }) {
                        if (capabilities.visionInput) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_image)) },
                                onClick = { onAttachMenu(false); onPickImage() },
                            )
                        }
                        if (capabilities.fileUpload) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_file)) },
                                onClick = { onAttachMenu(false); onPickFile() },
                            )
                        }
                        if (capabilities.imageGeneration) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_generate_image)) },
                                onClick = { onAttachMenu(false); onImageGen() },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { Text(stringResource(R.string.chat_hint)) },
                    modifier = Modifier.weight(1f),
                    maxLines = 6,
                    shape = RoundedCornerShape(22.dp),
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                )

                if (capabilities.speechInput) {
                    IconButton(onClick = onDictate) {
                        Icon(Icons.Rounded.Mic, contentDescription = stringResource(R.string.chat_dictate))
                    }
                }
                if (capabilities.webAccess && webSearchEnabled) {
                    IconButton(onClick = onToggleSearch) {
                        Icon(
                            Icons.Rounded.Public,
                            contentDescription = stringResource(R.string.chat_web_search),
                            tint = if (useSearch) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (generating) {
                    IconButton(onClick = onStop) {
                        Icon(Icons.Rounded.Stop, contentDescription = stringResource(R.string.chat_stop))
                    }
                } else {
                    IconButton(onClick = onSend, enabled = value.isNotBlank() || pendingImage != null || pendingFile != null) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.chat_send),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageGenerationDialog(onDismiss: () -> Unit, onGenerate: (String) -> Unit) {
    var prompt by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chat_image_dialog_title)) },
        text = {
            Column {
                Text(stringResource(R.string.chat_image_dialog_body))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onGenerate(prompt) }, enabled = prompt.isNotBlank()) {
                Text(stringResource(R.string.chat_generate_image))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
