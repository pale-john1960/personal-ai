package com.personalai.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalai.app.R
import com.personalai.app.domain.Scenario
import com.personalai.app.ui.AppViewModel

/** Create or edit a custom scenario (name, tagline, instructions, opening). */
@Composable
fun ScenarioEditorScreen(
    vm: AppViewModel,
    scenarioId: String?,
    onBack: () -> Unit,
) {
    val scenarios by vm.scenarios.collectAsState()
    val existing = scenarios.firstOrNull { it.id == scenarioId }

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var tagline by remember { mutableStateOf(existing?.tagline ?: "") }
    var prompt by remember { mutableStateOf(existing?.framingPrompt ?: "") }
    var opening by remember { mutableStateOf(existing?.openingLine ?: "") }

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
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(
                text = stringResource(
                    if (scenarioId == null) R.string.scenario_editor_new else R.string.scenario_editor_edit
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    vm.saveScenario(
                        Scenario(
                            id = existing?.id ?: "",
                            title = title,
                            tagline = tagline,
                            framingPrompt = prompt,
                            openingLine = opening.ifBlank { null },
                            builtin = false,
                        ),
                    ) { ok -> if (ok) onBack() }
                },
            ) {
                Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.save))
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(40) },
            label = { Text(stringResource(R.string.scenario_name)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        )
        OutlinedTextField(
            value = tagline,
            onValueChange = { tagline = it.take(90) },
            label = { Text(stringResource(R.string.scenario_tagline)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        )
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text(stringResource(R.string.scenario_prompt)) },
            supportingText = { Text(stringResource(R.string.scenario_prompt_help)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            minLines = 6,
        )
        OutlinedTextField(
            value = opening,
            onValueChange = { opening = it },
            label = { Text(stringResource(R.string.scenario_opening)) },
            supportingText = { Text(stringResource(R.string.scenario_opening_help)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            minLines = 3,
        )
        Spacer(Modifier.height(32.dp))
    }
}
