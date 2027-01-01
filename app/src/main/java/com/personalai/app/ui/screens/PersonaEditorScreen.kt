package com.personalai.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalai.app.R
import com.personalai.app.domain.AVATAR_OPTIONS
import com.personalai.app.domain.BACKGROUND_OPTIONS
import com.personalai.app.domain.Persona
import com.personalai.app.domain.ResponseLanguage
import com.personalai.app.domain.SUGGESTED_TRAITS
import com.personalai.app.domain.Scenario
import com.personalai.app.domain.TONES
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.ArtworkImage
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.PersonaAvatar
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.components.TraitChip

/**
 * The AI Profile / persona editor — ONE shared personality tweaker used in
 * both the creation flow and the AI Profile screen. Fields: avatar, name,
 * tagline, personality chips, description, tone, scenario, system prompt,
 * custom greeting, the **link to exactly one model**, the reply language,
 * and the exact scenario prompt this companion receives (view/edit/reset).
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
    val scenarios by vm.scenarios.collectAsState()
    val settings by vm.settings.collectAsState()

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
    var responseLanguage by remember { mutableStateOf(existing?.responseLanguage ?: ResponseLanguage.USER) }
    var scenarioPromptOverride by remember { mutableStateOf(existing?.scenarioPromptOverride) }
    var traitInput by remember { mutableStateOf("") }
    var avatarPicker by remember { mutableStateOf(false) }
    var bgPicker by remember { mutableStateOf(false) }
    var promptEditor by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var scenarioMenu by remember { mutableStateOf(false) }
    var languageMenu by remember { mutableStateOf(false) }
    var toneMenu by remember { mutableStateOf(false) }

    // Once Room emits the loaded persona (edit mode), hydrate the form.
    LaunchedEffect(existing?.id) {
        existing?.let {
            name = it.name; tagline = it.tagline; description = it.description
            traits = it.personalityTraits; tone = it.tone; scenarioId = it.scenarioId
            systemPrompt = it.systemPrompt; greeting = it.greeting ?: ""
            avatarAsset = it.avatarAsset; backgroundAsset = it.backgroundAsset; modelId = it.modelId
            responseLanguage = it.responseLanguage
            scenarioPromptOverride = it.scenarioPromptOverride
        }
    }

    val selectedScenario = scenarios.firstOrNull { it.id == scenarioId } ?: Scenario.byId(Scenario.GENERAL_ID)

    fun buildPersona() = Persona(
        id = personaId ?: 0,
        name = name.trim(),
        tagline = tagline.trim(),
        description = description.trim(),
        personalityTraits = traits,
        tone = tone,
        systemPrompt = systemPrompt.trim(),
        scenarioId = scenarioId,
        modelId = modelId,
        avatarAsset = avatarAsset,
        backgroundAsset = backgroundAsset,
        greeting = greeting.trim().ifBlank { null },
        scenarioPromptOverride = scenarioPromptOverride?.trim()?.ifBlank { null },
        responseLanguage = responseLanguage,
        isFavorite = existing?.isFavorite ?: false,
        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
    )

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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(
                text = stringResource(if (personaId == null) R.string.persona_editor_new else R.string.persona_editor_edit),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {
                vm.savePersona(buildPersona()) { result ->
                    if (result is com.personalai.app.domain.AppResult.Ok) onDone()
                }
            }) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.save),
                )
            }
        }

        // --- Identity ---------------------------------------------------------
        SectionHeader(stringResource(R.string.persona_section_identity))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                PersonaAvatar(
                    name = name.ifBlank { "AI" },
                    avatarAsset = avatarAsset,
                    colorIndex = name.hashCode(),
                    size = 72.dp,
                )
                Surface(
                    onClick = { avatarPicker = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(24.dp),
                ) {
                    Text(
                        stringResource(R.string.edit),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(3.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.persona_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it.take(90) },
                    label = { Text(stringResource(R.string.persona_tagline)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it.take(500) },
            label = { Text(stringResource(R.string.persona_description)) },
            supportingText = { Text("${description.length}/500") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            minLines = 3,
        )

        SectionHeader(stringResource(R.string.persona_section_personality))
        FlowChips(
            items = traits,
            onRemove = { traits = traits - it },
            suggested = SUGGESTED_TRAITS,
            onAdd = { if (it.isNotBlank() && it !in traits) traits = traits + it },
        )

        // --- Scenario + model + language ---------------------------------------
        SectionHeader(stringResource(R.string.persona_section_behaviour))
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                ExposedDropdown(
                    label = stringResource(R.string.persona_scenario),
                    value = selectedScenario.title,
                    expanded = scenarioMenu,
                    onExpanded = { scenarioMenu = it },
                    options = scenarios.map { it.id to it.title },
                    onSelect = { id ->
                        scenarioId = id
                        scenarioPromptOverride = null
                    },
                )
                ExposedDropdown(
                    label = stringResource(R.string.persona_tone),
                    value = tone,
                    expanded = toneMenu,
                    onExpanded = { toneMenu = it },
                    options = TONES.map { it to it },
                    onSelect = { tone = it },
                )
                ExposedDropdown(
                    label = stringResource(R.string.persona_reply_language),
                    value = languageLabel(responseLanguage),
                    expanded = languageMenu,
                    onExpanded = { languageMenu = it },
                    options = ResponseLanguage.entries.map { it.name to languageLabel(it) },
                    onSelect = { id ->
                        responseLanguage = runCatching { ResponseLanguage.valueOf(id) }
                            .getOrDefault(ResponseLanguage.USER)
                    },
                )

                // Model link: many personas can share one model.
                val linkedName = models.firstOrNull { it.id == modelId }?.name
                    ?: stringResource(R.string.persona_model_none)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.persona_model), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            linkedName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { modelId = null }) { Text(stringResource(R.string.persona_model_unlink)) }
                }
                // The built-in demo engine is always offered as the first
                // choice, so a companion can be switched back to it without
                // hunting for the "unlink" button.
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "demo") {
                        Surface(
                            onClick = { modelId = null },
                            shape = RoundedCornerShape(14.dp),
                            border = if (modelId == null) {
                                androidx.compose.foundation.BorderStroke(1.dp, com.personalai.app.ui.theme.LocalThemeSpec.current.gold)
                            } else {
                                null
                            },
                            color = if (modelId == null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.engine_demo),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                    items(models, key = { it.id }) { model ->
                        Surface(
                            onClick = { modelId = model.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (model.id == modelId) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                        ) {
                            Text(
                                text = model.name,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // The exact scenario prompt this companion receives.
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.persona_scenario_prompt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.persona_scenario_prompt_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    onClick = { promptEditor = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = effectivePrompt(vm, existing, selectedScenario, scenarioPromptOverride),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 4,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                TextButton(onClick = { promptEditor = true }) {
                    Text(stringResource(R.string.persona_scenario_prompt_edit))
                }
            }
        }

        SectionHeader(stringResource(R.string.persona_section_prompt))
        OutlinedTextField(
            value = systemPrompt,
            onValueChange = { systemPrompt = it },
            label = { Text(stringResource(R.string.persona_system_prompt)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            minLines = 4,
        )
        OutlinedTextField(
            value = greeting,
            onValueChange = { greeting = it },
            label = { Text(stringResource(R.string.persona_greeting)) },
            supportingText = { Text(stringResource(R.string.persona_greeting_help)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            minLines = 2,
        )

        if (existing != null) {
            Spacer(Modifier.height(16.dp))
            TextButton(
                onClick = { deleteConfirm = true },
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.persona_delete), color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(32.dp))
    }

    if (avatarPicker) {
        AlertDialog(
            onDismissRequest = { avatarPicker = false },
            title = { Text(stringResource(R.string.persona_pick_avatar)) },
            text = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AVATAR_OPTIONS, key = { it.file }) { option ->
                        PersonaAvatar(
                            name = option.label,
                            avatarAsset = option.file,
                            colorIndex = option.label.hashCode(),
                            size = 56.dp,
                            modifier = Modifier.clickable {
                                avatarAsset = option.file
                                avatarPicker = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    avatarAsset = null
                    avatarPicker = false
                }) { Text(stringResource(R.string.persona_avatar_default)) }
            },
            dismissButton = {
                TextButton(onClick = { avatarPicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (bgPicker) {
        AlertDialog(
            onDismissRequest = { bgPicker = false },
            title = { Text(stringResource(R.string.persona_pick_background)) },
            text = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(BACKGROUND_OPTIONS, key = { it }) { asset ->
                        ArtworkImage(
                            asset = asset,
                            contentDescription = null,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    backgroundAsset = asset
                                    bgPicker = false
                                },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    backgroundAsset = null
                    bgPicker = false
                }) { Text(stringResource(R.string.persona_background_theme)) }
            },
            dismissButton = {
                TextButton(onClick = { bgPicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (promptEditor) {
        ScenarioPromptDialog(
            title = selectedScenario.title,
            initial = scenarioPromptOverride ?: selectedScenario.framingPrompt,
            onDismiss = { promptEditor = false },
            onSave = { draft ->
                scenarioPromptOverride = draft.trim().ifBlank { null }
                promptEditor = false
                existing?.let { vm.updateScenarioPrompt(it.id, scenarioPromptOverride) }
            },
            onReset = {
                scenarioPromptOverride = null
                promptEditor = false
                existing?.let { vm.updateScenarioPrompt(it.id, null) }
            },
        )
    }

    if (deleteConfirm) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            title = { Text(stringResource(R.string.persona_delete_confirm_title)) },
            text = { Text(stringResource(R.string.persona_delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    deleteConfirm = false
                    existing?.let {
                        vm.deletePersona(it)
                        onDone()
                    }
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun effectivePrompt(
    vm: AppViewModel,
    existing: Persona?,
    scenario: Scenario,
    override: String?,
): String {
    val draft = Persona(
        name = "draft",
        tagline = "",
        description = "",
        tone = "warm",
        scenarioId = scenario.id,
        scenarioPromptOverride = override,
        responseLanguage = existing?.responseLanguage ?: ResponseLanguage.USER,
    )
    return vm.promptPreview(draft)
}

@Composable
private fun languageLabel(language: ResponseLanguage): String = when (language) {
    ResponseLanguage.APP -> stringResource(R.string.persona_language_app)
    ResponseLanguage.USER -> stringResource(R.string.persona_language_user)
    ResponseLanguage.ENGLISH -> stringResource(R.string.lang_en)
    ResponseLanguage.JAPANESE -> stringResource(R.string.lang_ja)
    ResponseLanguage.PERSIAN -> stringResource(R.string.lang_fa)
    ResponseLanguage.CHINESE_SIMPLIFIED -> stringResource(R.string.lang_zh_cn)
    ResponseLanguage.CHINESE_TRADITIONAL -> stringResource(R.string.lang_zh_tw)
}

@Composable
private fun FlowChips(
    items: List<String>,
    onRemove: (String) -> Unit,
    suggested: List<String>,
    onAdd: (String) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (items.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it }) { trait ->
                    TraitChip(text = trait, onRemove = { onRemove(trait) })
                }
            }
        }
        Text(
            stringResource(R.string.persona_traits_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 6.dp),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(suggested.filter { it !in items }, key = { it }) { trait ->
                TraitChip(text = "+ $trait", onClick = { onAdd(trait) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExposedDropdown(
    label: String,
    value: String,
    expanded: Boolean,
    onExpanded: (Boolean) -> Unit,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpanded,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpanded(false) },
        ) {
            options.forEach { (id, title) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        onSelect(id)
                        onExpanded(false)
                    },
                )
            }
        }
    }
}

@Composable
private fun ScenarioPromptDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onReset: () -> Unit,
) {
    var draft by remember(title) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.persona_scenario_prompt_editor, title)) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 8,
                maxLines = 14,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) { Text(stringResource(R.string.persona_scenario_prompt_reset)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}
