package com.personalai.app.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalai.app.domain.ChatDirection
import com.personalai.app.domain.L10n
import com.personalai.app.domain.Message
import com.personalai.app.domain.MessageKind
import com.personalai.app.domain.MessageRole
import com.personalai.app.domain.Persona
import com.personalai.app.domain.ResolvedDirection
import com.personalai.app.domain.TextDirectionDetector
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.ChatStreamState
import com.personalai.app.ui.components.ArtworkImage
import com.personalai.app.ui.components.FaintArtworkBackground
import com.personalai.app.ui.components.RichMessageText
import com.personalai.app.ui.components.TypingDots
import com.personalai.app.ui.components.MarkdownText
import com.personalai.app.ui.components.PersonaAvatar
import com.personalai.app.ui.components.StatusDot
import com.personalai.app.ui.i18n.t
import com.personalai.app.ui.theme.LocalThemeSpec
import com.personalai.app.util.formatMessageTime
import kotlinx.coroutines.launch

/** The chat screen — mirrors the reference mockup: persona header with
 *  engine status, glass bubbles over faint theme artwork, streaming replies,
 *  Game Maker choice chips, capability-gated composer (+ attach, dictation,
 *  image generation), per-message RTL/LTR auto-direction. */
@Composable
fun ChatScreen(
    vm: AppViewModel,
    chatId: Long,
    onBack: () -> Unit,
    onEditPersona: (Long) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenModels: () -> Unit,
) {
    val context = LocalContext.current
    val spec = LocalThemeSpec.current

    LaunchedEffect(chatId) { vm.openChat(chatId) }

    val messages by vm.messages.collectAsState()
    val personas by vm.personas.collectAsState()
    val chats by vm.chats.collectAsState()
    // Per-chat generation state: this chat's own stream (never another chat's).
    val chatStreams by vm.chatStreams.collectAsState()
    val stream = chatStreams[chatId] ?: ChatStreamState()
    val generating = stream.generating
    val streamingText = stream.text
    val streamingImage = stream.image
    val pendingChoices = stream.choices

    val settings by vm.settings.collectAsState()
    val chat = chats.firstOrNull { it.id == chatId }
    val persona = personas.firstOrNull { it.id == chat?.personaId }
    val capabilities = remember(persona) {
        persona?.let { vm.capabilitiesFor(it) } ?: com.personalai.app.domain.ModelCapabilities()
    }

    var input by remember { mutableStateOf("") }
    var attachMenu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var exportDialog by remember { mutableStateOf<String?>(null) }
    var pendingImage by remember { mutableStateOf<String?>(null) }
    var imageDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    // Live auto-scroll while the reply streams: snaps to the bottom on every
    // chunk, but pauses the moment the user scrolls up, and resumes when
    // they return to the bottom.
    val autoScroll = remember { mutableStateOf(true) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) {
            autoScroll.value = !listState.canScrollForward
        }
    }
    LaunchedEffect(messages.size, streamingText, generating) {
        if (autoScroll.value) {
            val last = listState.layoutInfo.totalItemsCount - 1
            if (last >= 0) listState.scrollToItem(last)
        }
    }

    // Dictation: runtime RECORD_AUDIO permission, then platform
    // SpeechRecognizer → plain text message (app code).
    var speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, t("chat.speakPrompt"))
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
                .onFailure { vm.notify(L10n.t("chat.dictationUnavailable")) }
        } else {
            vm.notify(L10n.t("chat.micPermissionNeeded"))
        }
    }

    fun startDictation() {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            runCatching { speechLauncher.launch(speechIntent) }
                .onFailure { vm.notify(L10n.t("chat.dictationUnavailable")) }
        } else {
            micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
        }
    }

    var pendingFile by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Ask Image: picked image is copied to cache (a real path the engine
    // can open) and sent with the next message to vision models.
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val copied = runCatching {
                val dest = java.io.File(context.cacheDir, "ask_image_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    java.io.FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                dest.absolutePath
            }.getOrNull()
            if (copied != null) {
                pendingImage = copied
                vm.notify(L10n.t("chat.imageAttached"))
            } else {
                vm.notify(L10n.t("chat.imageUnreadable"))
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
                vm.notify(L10n.t("chat.fileUnreadable"))
            } else {
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
                pendingFile = name to text
            }
        }
    }


    Box(Modifier.fillMaxSize()) {
        FaintArtworkBackground(asset = spec.backgroundAsset)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        ) {
            // --- Header: persona cover (reference mockup screen 2) ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                ArtworkImage(
                    asset = persona?.backgroundAsset ?: spec.backgroundAsset,
                    contentDescription = t("chat.coverArtwork"),
                    modifier = Modifier.fillMaxSize(),
                )
                // Scrim so controls stay readable on any artwork.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                0f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f),
                                0.45f to androidx.compose.ui.graphics.Color.Transparent,
                                1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.72f),
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(start = 6.dp, top = 4.dp)
                        .clip(CircleShape)
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = t("common.back"),
                        tint = androidx.compose.ui.graphics.Color.White,
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PersonaAvatar(
                        name = persona?.name ?: "AI",
                        avatarAsset = persona?.avatarAsset,
                        colorIndex = (persona?.name ?: "").hashCode(),
                        size = 54.dp,
                        borderWidth = 2.dp,
                        modifier = Modifier.clickable {
                            persona?.let { onEditPersona(it.id) }
                        },
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = persona?.name ?: t("chat.fallbackTitle"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = androidx.compose.ui.graphics.Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                persona?.let { onEditPersona(it.id) }
                            },
                        )
                        Text(
                            text = persona?.tagline?.ifBlank { null } ?: t("chat.alwaysHere"),
                            style = MaterialTheme.typography.labelMedium,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            color = spec.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenModels)
                                .padding(vertical = 2.dp),
                        ) {
                            if (generating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(10.dp),
                                    strokeWidth = 1.5.dp,
                                    color = spec.gold,
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            val liveLabel = if (generating) {
                                stream.engineStatus ?: vm.engineLabelFor(persona)
                            } else vm.engineLabelFor(persona)
                            StatusDot(text = liveLabel, active = vm.isEngineReady(persona))
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = t("chat.manageModels"),
                                modifier = Modifier.size(11.dp),
                                tint = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f),
                            )
                        }
                    }
                    IconButton(
                        onClick = { scope.launch { exportDialog = vm.exportTranscript(chatId) } },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            Icons.Rounded.IosShare,
                            contentDescription = t("chat.export"),
                            tint = androidx.compose.ui.graphics.Color.White,
                        )
                    }

                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            Icons.Rounded.Menu,
                            contentDescription = t("common.menu"),
                            tint = androidx.compose.ui.graphics.Color.White,
                        )
                    }
                    if (persona != null) {
                        IconButton(
                            onClick = { onEditPersona(persona.id) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = t("chat.profile"),
                                tint = androidx.compose.ui.graphics.Color.White,
                            )
                        }
                    }
                }
            }

            // Model loading / first-token wait indicator
            if (generating && streamingText.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text(
                            text = if (stream.onDevice) t("chat.loadingModel")
                            else t("chat.thinking"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            color = spec.gold,
                        )
                    }
                }
            }

            // --- Messages ---
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageBubble(
                        message = message,
                        persona = persona,
                        directionOverride = chat?.directionOverride ?: ChatDirection.AUTO,
                        onRetry = { vm.retryLast(chatId) },
                        onSpeak = { text -> vm.speak(text) },
                        speechOutput = capabilities.speechOutput,
                        onChoose = { vm.chooseOption(chatId, it) },
                        copyAsPlain = settings.copyFormat == "plain",
                        onCopied = { vm.notify(it) },
                    )
                }
                if (streamingText != null || generating) {
                    item(key = "streaming") {
                        StreamingBubble(
                            text = streamingText.orEmpty(),
                            image = streamingImage,
                            persona = persona,
                            visible = streamingText != null,
                        )
                    }
                }
            }

            // --- Choice chips (Game Maker) ---
            val choices = if (pendingChoices.isNotEmpty()) {
                pendingChoices
            } else {
                messages.lastOrNull()?.takeIf { it.choices.isNotEmpty() && !generating }?.choices
                    ?: emptyList()
            }
            if (choices.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    choices.take(3).forEach { choice ->
                        Surface(
                            onClick = { vm.chooseOption(chatId, choice) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                        ) {
                            Text(
                                text = choice,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // --- Pending attachment chips ---
            if (pendingFile != null || pendingImage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pendingFile?.let { (name, _) ->
                        AttachmentChip(label = t("chat.fileChip", name)) { pendingFile = null }
                    }
                    pendingImage?.let {
                        AttachmentChip(label = t("chat.imageChip")) { pendingImage = null }
                    }
                }
            }

            // --- Composer ---
            Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        IconButton(onClick = { attachMenu = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = t("chat.attach"))
                        }
                        DropdownMenu(expanded = attachMenu, onDismissRequest = { attachMenu = false }) {
                            if (capabilities.fileUpload) {
                                DropdownMenuItem(
                                    text = { Text(t("chat.attachTextFile")) },
                                    leadingIcon = { Icon(Icons.Rounded.Image, null) },
                                    onClick = {
                                        attachMenu = false
                                        fileLauncher.launch(arrayOf("text/*"))
                                    },
                                )
                            }
                            if (capabilities.imageGeneration) {
                                DropdownMenuItem(
                                    text = { Text(t("chat.generateImage")) },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null) },
                                    onClick = {
                                        attachMenu = false
                                        imageDialog = true
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(t("chat.askImage")) },
                                leadingIcon = { Icon(Icons.Rounded.CameraAlt, null) },
                                onClick = {
                                    attachMenu = false
                                    if (capabilities.visionInput) {
                                        imagePicker.launch("image/*")
                                    } else {
                                        vm.notify(L10n.t("chat.visionUnsupported"))
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(t("chat.webSearch")) },
                                leadingIcon = { Icon(Icons.Rounded.Language, null) },
                                onClick = {
                                    attachMenu = false
                                    vm.notify(L10n.t("chat.searchComingSoon"))
                                },
                            )
                        }
                    }
                    IconButton(onClick = { startDictation() }) {
                        Icon(Icons.Rounded.Mic, contentDescription = t("chat.dictate"))
                    }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                        modifier = Modifier.weight(1f),
                    ) {
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 5,
                            decorationBox = { inner ->
                                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    if (input.isEmpty()) {
                                        Text(
                                            t("chat.typeMessage"),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    if (generating) {
                        IconButton(onClick = { vm.stopGeneration(chatId) }) {
                            Icon(Icons.Rounded.Stop, contentDescription = t("chat.stop"), tint = spec.gold)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val composed = buildString {
                                    pendingFile?.let { (name, content) ->
                                        append("📎 $name\n\n")
                                        append(content.take(4000))
                                        append("\n\n")
                                    }
                                    append(input)
                                }
                                vm.sendMessage(
                                    chatId,
                                    composed,
                                    listOfNotNull(pendingImage),
                                )
                                input = ""
                                pendingFile = null
                                pendingImage = null
                            },
                            enabled = input.isNotBlank() || pendingImage != null,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = t("chat.send"),
                                tint = if (input.isNotBlank()) spec.gold
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // --- Export chat dialog ---
        exportDialog?.let { transcript ->
            AlertDialog(
                onDismissRequest = { exportDialog = null },
                title = { Text(t("chat.export")) },
                text = {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                    ) {
                        item {
                            Text(
                                transcript,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(transcript))
                        exportDialog = null
                        vm.notify(L10n.t("chat.copiedTranscript"))
                    }) { Text(t("chat.copyTranscript")) }
                },
                dismissButton = {
                    TextButton(onClick = { exportDialog = null }) { Text(t("common.close")) }
                },
            )
        }

        // --- Image generation dialog ---
        if (imageDialog) {
            var prompt by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { imageDialog = false },
                title = { Text(t("chat.generateImage")) },
                text = {
                    Column {
                        Text(
                            t("chat.imageDialogText"),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            placeholder = { Text(t("chat.imagePromptHint")) },
                            singleLine = false,
                            maxLines = 3,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            imageDialog = false
                            vm.requestImageGeneration(chatId, prompt)
                        },
                        enabled = prompt.isNotBlank(),
                    ) { Text(t("common.generate")) }
                },
                dismissButton = {
                    TextButton(onClick = { imageDialog = false }) { Text(t("common.cancel")) }
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Bubbles
// ---------------------------------------------------------------------------

@Composable
private fun MessageBubble(
    message: Message,
    persona: Persona?,
    directionOverride: ChatDirection,
    onRetry: () -> Unit,
    onSpeak: (String) -> Unit,
    speechOutput: Boolean,
    onChoose: (String) -> Unit,
    copyAsPlain: Boolean,
    onCopied: (String) -> Unit,
) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val direction = TextDirectionDetector.resolve(message.text, directionOverride)
    val isRtl = direction == ResolvedDirection.RTL

    fun copyMessage() {
        val payload = if (copyAsPlain) MarkdownText.toPlain(message.text) else message.text
        clipboard.setText(androidx.compose.ui.text.AnnotatedString(payload))
        onCopied(
            com.personalai.app.domain.L10n.t(
                if (copyAsPlain) "chat.copiedPlain" else "chat.copiedRaw"
            )
        )
    }

    when (message.kind) {
        MessageKind.NOTICE -> NoticeBubble(message.text)
        MessageKind.ERROR -> ErrorBubble(message.text, isRtl, onRetry)
        else -> {
            val isUser = message.role == MessageRole.USER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (isUser) 40.dp else 0.dp, end = if (isUser) 0.dp else 40.dp),
                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                verticalAlignment = Alignment.Bottom,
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
                Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 16.dp, topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp,
                        ),
                        color = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.96f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        ),
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            message.imageAsset?.let { asset ->
                                ArtworkImage(
                                    asset = asset,
                                    contentDescription = t("chat.illustration"),
                                    modifier = Modifier
                                        .widthIn(max = 260.dp)
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            RichMessageText(
                                text = message.text,
                                color = if (isUser) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.widthIn(max = 280.dp),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = formatMessageTime(message.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                                if (message.text.isNotBlank()) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = t("chat.copyMessage"),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                                indication = null,
                                            ) { copyMessage() },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!isUser && speechOutput && message.text.isNotBlank()) {
                                    Icon(
                                        Icons.Rounded.VolumeUp,
                                        contentDescription = t("chat.readAloud"),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                                indication = null,
                                            ) { onSpeak(message.text) },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    if (!isUser && message.choices.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            message.choices.take(3).forEach { choice ->
                                Surface(
                                    onClick = { onChoose(choice) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f),
                                ) {
                                    Text(
                                        text = choice,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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

@Composable
private fun StreamingBubble(text: String, image: String?, persona: Persona?, visible: Boolean) {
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
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
            ),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                image?.let {
                    ArtworkImage(
                        asset = it,
                        contentDescription = null,
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (visible && text.isNotBlank()) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.widthIn(max = 260.dp),
                    )
                } else {
                    TypingDots()
                }
            }
        }
    }
}

@Composable
private fun NoticeBubble(text: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ErrorBubble(text: String, isRtl: Boolean, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 40.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = if (isRtl) TextAlign.Right else TextAlign.Start,
                    modifier = Modifier.widthIn(max = 260.dp),
                )
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onRetry) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t("common.retry"))
                }
            }
        }
    }
}


@Composable
private fun AttachmentChip(label: String, onRemove: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Icon(
                Icons.Rounded.Close,
                contentDescription = t("chat.removeAttachment"),
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onRemove),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
