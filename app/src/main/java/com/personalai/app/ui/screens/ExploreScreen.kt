package com.personalai.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalai.app.R
import com.personalai.app.domain.Persona
import com.personalai.app.domain.Scenario
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.canAddCompanion
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.PersonaAvatar
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.theme.LocalThemeSpec

/** Explore — the scenario picker (built-ins + Scenario Maker entries), a
 *  "create your own AI" card, and the companions grid. */
@Composable
fun ExploreScreen(
    vm: AppViewModel,
    onOpenChat: (Long) -> Unit,
    onCreatePersona: (String?) -> Unit,
    onEditPersona: (Long) -> Unit,
    onScenarioMaker: () -> Unit,
    onBack: () -> Unit,
) {
    val personas by vm.personas.collectAsState()
    val scenarios by vm.scenarios.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Text(
                    text = stringResource(R.string.explore_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onScenarioMaker) {
                    Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.scenarios_title))
                }
            }
        }
        item { SectionHeader(stringResource(R.string.explore_start_scenario)) }
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                scenarios.forEach { scenario ->
                    ScenarioCard(
                        icon = scenarioIcon(scenario.id),
                        title = scenario.title,
                        tagline = scenario.tagline,
                        onClick = { onCreatePersona(scenario.id) },
                    )
                }
                ScenarioCard(
                    icon = Icons.Rounded.Add,
                    title = stringResource(R.string.explore_create_own),
                    tagline = stringResource(R.string.explore_create_own_tagline),
                    highlight = true,
                    onClick = {
                        if (canAddCompanion(personas.size)) onCreatePersona(null)
                        else vm.notify(R.string.paywall_feature_companions)
                    },
                )
                ScenarioCard(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.scenario_maker_title),
                    tagline = stringResource(R.string.scenario_maker_tagline),
                    onClick = onScenarioMaker,
                )
            }
        }
        item { SectionHeader(stringResource(R.string.explore_my_companions)) }
        if (personas.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.explore_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        } else {
            items(personas, key = { it.id }) { persona ->
                CompanionRow(
                    persona = persona,
                    onChat = { vm.openChatForPersona(persona, onOpenChat) },
                    onEdit = { onEditPersona(persona.id) },
                )
            }
        }
    }
}

private fun scenarioIcon(id: String): ImageVector = when (id) {
    Scenario.COMPANION_ID -> Icons.Rounded.Favorite
    Scenario.STORYTELLER_ID -> Icons.AutoMirrored.Rounded.MenuBook
    Scenario.GAME_MAKER_ID -> Icons.Rounded.Casino
    else -> Icons.Rounded.Pets
}

@Composable
private fun ScenarioCard(
    icon: ImageVector,
    title: String,
    tagline: String,
    onClick: () -> Unit,
    highlight: Boolean = false,
) {
    val spec = LocalThemeSpec.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (highlight) spec.gold.copy(alpha = 0.25f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (highlight) spec.gold else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun CompanionRow(
    persona: Persona,
    onChat: () -> Unit,
    onEdit: () -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PersonaAvatar(
                name = persona.name,
                avatarAsset = persona.avatarAsset,
                colorIndex = persona.name.hashCode(),
                size = 46.dp,
                borderWidth = 1.5.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = persona.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = persona.tagline.ifBlank { Scenario.byId(persona.scenarioId).title },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                onClick = onChat,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
            ) {
                Text(
                    text = stringResource(R.string.explore_chat),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.explore_edit),
                )
            }
        }
    }
}
