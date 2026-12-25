package com.personalai.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalai.app.domain.AVATAR_OPTIONS
import com.personalai.app.domain.BACKGROUND_OPTIONS
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.Persona
import com.personalai.app.domain.SUGGESTED_TRAITS
import com.personalai.app.domain.Scenario
import com.personalai.app.domain.TONES
import com.personalai.app.domain.i18n.BundledLabels
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.ArtworkImage
import com.personalai.app.ui.components.PersonaAvatar
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.components.TraitChip
import com.personalai.app.ui.i18n.t
import com.personalai.app.ui.theme.LocalThemeSpec

/**
 * The AI Profile / persona editor — ONE shared personality tweaker used in
 * both places the owner asked for: the creation flow and the AI Profile
 * screen for an existing persona. Fields: avatar, name, tagline,
 * personality chips, description (0/500), tone, scenario, system prompt,
 * custom greeting, and the **link to exactly one model** — many personas
 * can share a model; a persona can be re-pointed at any time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonaEditorScreen(
    vm: AppViewModel,
    personaId: Long?,
    initialScenarioId: String?,
    onDone: () -> Unit,
) {
    val models by vm.models.collectAsState()
    val personas by vm.personas.collectAsState()
    val spec = LocalThemeSpec.current

    val existing = personas.firstOrNull { it.id == personaId }

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var tagline by remember { mutableStateOf(existing?.tagline ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var traits by remember { mutableStateOf(existing?.personalityTraits ?: emptyList()) }
    var tone by remember { mutableStateOf(existing?.tone ?: TONES.first()) }
    var scenarioId by remember {
        mutableStateOf(existing?.scenarioId ?: initialScenarioId ?: Scenario.GENERAL_ID)
    }
    var systemPrompt by remember { mutableStateOf(existing?.systemPrompt ?: "") }
    var greeting by remember { mutableStateOf(existing?.greeting ?: "") }
    var avatarAsset by remember { mutableStateOf(existing?.avatarAsset) }
    var backgroundAsset by remember { mutableStateOf(existing?.backgroundAsset) }
    var modelId by remember { mutableStateOf(existing?.modelId) }
    var traitInput by remember { mutableStateOf("") }
    var avatarPicker by remember { mutableStateOf(false) }
    var bgPicker by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }

    // Once Room emits the loaded persona (edit mode), hydrate the form.
    LaunchedEffect(existing?.id) {
        existing?.let {
            name = it.name; tagline = it.tagline; description = it.description
            traits = it.personalityTraits; tone = it.tone; scenarioId = it.scenarioId
            systemPrompt = it.systemPrompt; greeting = it.greeting ?: ""
            avatarAsset = it.avatarAsset; backgroundAsset = it.backgroundAsset; modelId = it.modelId
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDone) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("common.back"))
            }
            Text(
                text = if (personaId == null) t("persona.newTitle") else t("persona.title"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    val persona = Persona(
                        id = personaId ?: 0,
                        name = name,
                        tagline = tagline,
                        description = description,
                        personalityTraits = traits,
                        tone = tone,
                        systemPrompt = systemPrompt,
                        scenarioId = scenarioId,
                        modelId = modelId,
                        avatarAsset = avatarAsset,
                        backgroundAsset = backgroundAsset,
                        greeting = greeting.ifBlank { null },
                        isFavorite = existing?.isFavorite ?: false,
                    )
                    vm.savePersona(persona) { result ->
                        if (result is com.personalai.app.domain.AppResult.Ok) onDone()
                    }
                },
                enabled = name.isNotBlank(),
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = t("common.save"),
                    tint = if (name.isNotBlank()) spec.gold
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // --- Avatar ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box {
                PersonaAvatar(
                    name = name.ifBlank { "AI" },
                    avatarAsset = avatarAsset,
                    colorIndex = name.hashCode(),
                    size = 108.dp,
                    borderWidth = 2.dp,
                )
                Surface(
                    onClick = { avatarPicker = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(32.dp),
                ) {
                    Icon(
                        Icons.Rounded.PhotoCamera,
                        contentDescription = t("persona.changeAvatar"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(7.dp),
                    )
                }
            }
        }
        Text(
            text = name.ifBlank { t("persona.yourNewAi") },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Text(
            text = t(
                "persona.modelLine",
                models.firstOrNull { it.id == modelId }?.name
                    ?: t("persona.demoEngine"),
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 2.dp, bottom = 12.dp),
        )

        // --- Identity (first, as it should be) ---
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                label = { Text(t("persona.name")) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = tagline,
                onValueChange = { if (it.length <= 60) tagline = it },
                label = { Text(t("persona.tagline")) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // --- Personality ---
        SectionHeader(t("persona.sectionPersonality"))
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                traits.forEach { trait ->
                    TraitChip(
                        BundledLabels.TRAIT_KEYS[trait]?.let { t(it) } ?: trait,
                        onRemove = { traits = traits - trait },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = traitInput,
                    onValueChange = { traitInput = it },
                    placeholder = { Text(t("persona.addTraitHint")) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        val t = traitInput.trim()
                        if (t.isNotEmpty() && traits.size < 8 && t !in traits) traits = traits + t
                        traitInput = ""
                    },
                    enabled = traitInput.isNotBlank(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = t("persona.addTrait"), tint = spec.gold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SUGGESTED_TRAITS.filter { it !in traits }.take(4).forEach { suggestion ->
                    val localizedSuggestion =
                        BundledLabels.TRAIT_KEYS[suggestion]?.let { t(it) } ?: suggestion
                    Surface(
                        onClick = { if (traits.size < 8) traits = traits + suggestion },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ) {
                        Text(
                            "+ $localizedSuggestion",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 500) description = it },
                label = { Text(t("persona.aboutAi")) },
                supportingText = { Text("${description.length}/500") },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Tone dropdown
            var toneExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = toneExpanded,
                onExpandedChange = { toneExpanded = it },
            ) {
                OutlinedTextField(
                    value = BundledLabels.TONE_KEYS[tone]?.let { t(it) } ?: tone,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(t("persona.tone")) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(toneExpanded) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                )
                ExposedDropdownMenu(
                    expanded = toneExpanded,
                    onDismissRequest = { toneExpanded = false },
                ) {
                    TONES.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(BundledLabels.TONE_KEYS[option]?.let { t(it) } ?: option) },
                            onClick = {
                                tone = option
                                toneExpanded = false
                            },
                        )
                    }
                }
            }

            // Scenario dropdown
            var scenarioExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = scenarioExpanded,
                onExpandedChange = { scenarioExpanded = it },
            ) {
                OutlinedTextField(
                    value = BundledLabels.SCENARIO_TITLE_KEYS[scenarioId]?.let { t(it) }
                        ?: Scenario.byId(scenarioId).title,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(t("persona.scenario")) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(scenarioExpanded) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                )
                ExposedDropdownMenu(
                    expanded = scenarioExpanded,
                    onDismissRequest = { scenarioExpanded = false },
                ) {
                    Scenario.ALL.forEach { option ->
                        val localizedTitle =
                            BundledLabels.SCENARIO_TITLE_KEYS[option.id]?.let { t(it) } ?: option.title
                        val localizedTagline =
                            BundledLabels.SCENARIO_TAGLINE_KEYS[option.id]?.let { t(it) } ?: option.tagline
                        DropdownMenuItem(
                            text = { Text("$localizedTitle — $localizedTagline") },
                            onClick = {
                                scenarioId = option.id
                                scenarioExpanded = false
                            },
                        )
                    }
                }
            }

            // Model link dropdown — the persona ↔ model binding
            var modelExpanded by remember { mutableStateOf(false) }
            val modelLabel = models.firstOrNull { it.id == modelId }?.name
                ?: t("persona.demoEngineShort")
            ExposedDropdownMenuBox(
                expanded = modelExpanded,
                onExpandedChange = { modelExpanded = it },
            ) {
                OutlinedTextField(
                    value = modelLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(t("persona.linkedModel")) },
                    supportingText = {
                        Text(t("persona.linkedModelHint"))
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(modelExpanded) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                )
                ExposedDropdownMenu(
                    expanded = modelExpanded,
                    onDismissRequest = { modelExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(t("persona.demoEngineShort")) },
                        onClick = {
                            modelId = null
                            modelExpanded = false
                        },
                    )
                    models.forEach { model: AiModel ->
                        DropdownMenuItem(
                            text = { Text(model.name) },
                            onClick = {
                                modelId = model.id
                                modelExpanded = false
                            },
                        )
                    }
                }
            }

            // Chat background picker entry
            Surface(
                onClick = { bgPicker = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtworkImage(
                        asset = backgroundAsset ?: (LocalThemeSpec.current.backgroundAsset ?: "welcome_sakura_night.webp"),
                        contentDescription = null,
                        modifier = Modifier
                            .size(width = 72.dp, height = 48.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t("persona.chatBackground"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            backgroundAsset?.removeSuffix(".webp")?.replace('_', ' ')
                                ?: t("persona.followsTheme"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { systemPrompt = it },
                label = { Text(t("persona.systemPrompt")) },
                supportingText = {
                    Text(t("persona.systemPromptHint"))
                },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = greeting,
                onValueChange = { greeting = it },
                label = { Text(t("persona.greeting")) },
                supportingText = { Text(t("persona.greetingHint")) },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (personaId != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { deleteConfirm = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t("persona.deleteButton"))
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    // --- Avatar picker dialog ---
    if (avatarPicker) {
        AlertDialog(
            onDismissRequest = { avatarPicker = false },
            title = { Text(t("persona.chooseAvatar")) },
            text = {
                Column {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(listOf<String?>(null) + AVATAR_OPTIONS.map { it.file }) { file ->
                            Surface(
                                onClick = {
                                    avatarAsset = file
                                    avatarPicker = false
                                },
                                shape = CircleShape,
                                border = if (avatarAsset == file) {
                                    androidx.compose.foundation.BorderStroke(
                                        2.dp, LocalThemeSpec.current.gold,
                                    )
                                } else null,
                            ) {
                                PersonaAvatar(
                                    name = name.ifBlank { "AI" },
                                    avatarAsset = file,
                                    colorIndex = name.hashCode(),
                                    size = 56.dp,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t("persona.avatarNote"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { avatarPicker = false }) { Text(t("common.done")) }
            },
        )
    }

    // --- Background picker (chat cover) ---
    if (bgPicker) {
        AlertDialog(
            onDismissRequest = { bgPicker = false },
            title = { Text(t("persona.chatBackground")) },
            text = {
                Column {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(listOf<String?>(null) + BACKGROUND_OPTIONS) { file ->
                            Surface(
                                onClick = {
                                    backgroundAsset = file
                                    bgPicker = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = if (backgroundAsset == file) {
                                    androidx.compose.foundation.BorderStroke(2.dp, LocalThemeSpec.current.gold)
                                } else null,
                            ) {
                                ArtworkImage(
                                    asset = file ?: "welcome_sakura_night.webp",
                                    contentDescription = if (file == null) t("persona.themeDefault") else null,
                                    modifier = Modifier
                                        .size(width = 92.dp, height = 64.dp)
                                        .clip(RoundedCornerShape(14.dp)),
                                    fallback = {
                                        Box(
                                            Modifier
                                                .size(width = 92.dp, height = 64.dp)
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        )
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t("persona.backgroundNote"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { bgPicker = false }) { Text(t("common.done")) }
            },
        )
    }

    if (deleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            title = { Text(t("persona.deleteTitle", existing.name)) },
            text = { Text(t("persona.deleteText")) },
            confirmButton = {
                TextButton(onClick = {
                    deleteConfirm = false
                    vm.deletePersona(existing)
                    onDone()
                }) { Text(t("common.delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = false }) { Text(t("common.cancel")) }
            },
        )
    }
}
