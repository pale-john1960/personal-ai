package com.personalai.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.personalai.app.domain.Chat
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.EmptyState
import com.personalai.app.ui.components.PersonaAvatar
import com.personalai.app.ui.theme.LocalThemeSpec
import com.personalai.app.util.formatChatTime
import com.personalai.app.R

/** Chats list — All/Favorites/Pinned tabs, search, bottom navigation with
 *  a centre "new" button, mirroring the reference mockup. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    vm: AppViewModel,
    onOpenChat: (Long) -> Unit,
    onExplore: () -> Unit,
    onMemory: () -> Unit,
    onSettings: () -> Unit,
    onNewChat: () -> Unit,
    onOpenDrawer: () -> Unit,
) {
    val chats by vm.chats.collectAsState()
    val personas by vm.personas.collectAsState()
    val settings by vm.settings.collectAsState()
    val spec = LocalThemeSpec.current

    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf(0) }

    val personasById = remember(personas) { personas.associateBy { it.id } }

    val filtered = remember(chats, query, tab, personasById) {
        val base = when (tab) {
            1 -> chats.filter { it.favorite }
            2 -> chats.filter { it.pinned }
            else -> chats
        }
        if (query.isBlank()) base
        else base.filter { chat ->
            chat.title.contains(query, ignoreCase = true) ||
                personasById[chat.personaId]?.name?.contains(query, ignoreCase = true) == true
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            Column(Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.chats_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.menu))
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search chats…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(positions[tab]),
                            color = spec.gold,
                        )
                    },
                    divider = {},
                ) {
                    listOf(
                        stringResource(R.string.filter_all),
                        stringResource(R.string.filter_favorites),
                        stringResource(R.string.filter_pinned),
                    ).forEachIndexed { index, label ->
                        Tab(
                            selected = tab == index,
                            onClick = { tab = index },
                            text = {
                                Text(
                                    label,
                                    color = if (tab == index) spec.gold
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (tab == index) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null) },
                    label = { Text(stringResource(R.string.chats_title)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = spec.gold,
                        selectedTextColor = spec.gold,
                    ),
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onExplore,
                    icon = { Icon(Icons.Rounded.Explore, contentDescription = null) },
                    label = { Text(stringResource(R.string.explore_title)) },
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onNewChat,
                    icon = {
                        FloatingActionButton(
                            onClick = onNewChat,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(52.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.nav_new_chat))
                        }
                    },
                    label = { Text("") },
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onMemory,
                    icon = { Icon(Icons.Rounded.Psychology, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_memory)) },
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onSettings,
                    icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_profile)) },
                )
            }
        },
    ) { padding ->
        if (chats.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    title = stringResource(R.string.chats_empty),
                    subtitle = "Pick a companion or a scenario from Explore to start chatting.",
                )
            }
        } else if (filtered.isEmpty()) {
            // A tab or search with no matches used to render a blank area.
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    icon = when (tab) {
                        1 -> Icons.Rounded.Favorite
                        2 -> Icons.Rounded.PushPin
                        else -> Icons.Rounded.Search
                    },
                    title = when {
                        query.isNotBlank() -> stringResource(R.string.chats_no_search_results)
                        tab == 1 -> stringResource(R.string.chats_no_favorites)
                        tab == 2 -> stringResource(R.string.chats_no_pinned)
                        else -> stringResource(R.string.chats_empty)
                    },
                    subtitle = stringResource(R.string.chats_filter_empty_hint),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { chat ->
                    ChatRow(
                        chat = chat,
                        personaName = personasById[chat.personaId]?.name ?: chat.title,
                        avatarAsset = personasById[chat.personaId]?.avatarAsset,
                        lastMessageAt = chat.lastMessageAt,
                        hidePreview = settings.privacyMode,
                        onClick = { onOpenChat(chat.id) },
                        onTogglePin = { vm.toggleChatPinned(chat) },
                        onToggleFavorite = { vm.toggleChatFavorite(chat) },
                        onDelete = { vm.deleteChat(chat.id) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRow(
    chat: Chat,
    personaName: String,
    avatarAsset: String?,
    lastMessageAt: Long,
    hidePreview: Boolean = false,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val spec = LocalThemeSpec.current
    var menu by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    Box {
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = { menu = true }),
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PersonaAvatar(
                name = personaName,
                avatarAsset = avatarAsset,
                colorIndex = personaName.hashCode(),
                size = 46.dp,
                borderWidth = 1.5.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = chat.title.ifBlank { personaName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat.pinned) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = stringResource(R.string.chats_pinned),
                            modifier = Modifier.size(12.dp),
                            tint = spec.gold,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (hidePreview) "••••••••••••"
                    else chat.lastMessagePreview.ifBlank { stringResource(R.string.chats_tap_continue) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatChatTime(lastMessageAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (chat.pinned) stringResource(R.string.chats_unpin) else stringResource(R.string.chats_pin)) },
                onClick = {
                    menu = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                text = { Text(if (chat.favorite) stringResource(R.string.chats_unfavorite) else stringResource(R.string.chats_favorite)) },
                onClick = {
                    menu = false
                    onToggleFavorite()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.chats_delete), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    menu = false
                    deleteConfirm = true
                },
            )
        }
        if (deleteConfirm) {
            AlertDialog(
                onDismissRequest = { deleteConfirm = false },
                title = { Text("Delete this chat?") },
                text = { Text("Its messages will be removed. This can't be undone.") },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        deleteConfirm = false
                        onDelete()
                    }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { deleteConfirm = false }) { Text(stringResource(R.string.cancel)) }
                },
            )
        }
    }
}
