package com.personalai.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalai.app.R
import com.personalai.app.domain.Scenario
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.EmptyState
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.SectionHeader

/**
 * Scenario Maker — create and edit the experiences a companion can be built
 * on. Built-in scenarios are listed (read-only); custom ones can be edited
 * or deleted.
 */
@Composable
fun ScenarioMakerScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onCreate: () -> Unit,
) {
    val custom by vm.scenarios.collectAsState()
    val customs = custom.filter { !it.builtin }
    var deleteTarget by remember { mutableStateOf<Scenario?>(null) }

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Text(
                    stringResource(R.string.scenarios_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onCreate) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.scenarios_new))
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item { SectionHeader(stringResource(R.string.scenarios_builtin_section)) }
                items(Scenario.ALL, key = { it.id }) { scenario ->
                    val copySuffix = stringResource(R.string.scenario_copy_suffix)
                    ScenarioCard(
                        title = scenario.title,
                        tagline = scenario.tagline,
                        badge = stringResource(R.string.scenario_builtin_badge),
                        onClick = null,
                        onEdit = null,
                        onDuplicate = {
                            // Built-ins are read-only; "edit" duplicates them
                            // into a custom scenario the owner can change.
                            val copyId = java.util.UUID.randomUUID().toString()
                            vm.saveScenario(
                                scenario.copy(
                                    id = copyId,
                                    title = scenario.title + " · " + copySuffix,
                                    builtin = false,
                                ),
                            ) { ok -> if (ok) onEdit(copyId) }
                        },
                        onDelete = null,
                    )
                }
                item { SectionHeader(stringResource(R.string.scenarios_custom_section)) }
                if (customs.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.scenarios_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
                items(customs, key = { it.id }) { scenario ->
                    ScenarioCard(
                        title = scenario.title,
                        tagline = scenario.tagline,
                        badge = stringResource(R.string.scenario_custom_badge),
                        onClick = { onEdit(scenario.id) },
                        onEdit = { onEdit(scenario.id) },
                        onDelete = { deleteTarget = scenario },
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }

            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomEnd,
            ) {
                FloatingActionButton(
                    onClick = onCreate,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.scenarios_new))
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.scenarios_delete_confirm_title)) },
            text = { Text(stringResource(R.string.scenarios_delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteScenario(target.id)
                    deleteTarget = null
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun ScenarioCard(
    title: String,
    tagline: String,
    badge: String,
    onClick: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onDuplicate: (() -> Unit)? = null,
    onDelete: (() -> Unit)?,
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            onEdit?.let {
                IconButton(onClick = it) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.explore_edit))
                }
            }
            onDuplicate?.let {
                IconButton(onClick = it) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.scenario_duplicate),
                    )
                }
            }
            onDelete?.let {
                IconButton(onClick = it) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
                }
            }
            if (onClick != null) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
