package com.personalai.app.ui

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personalai.app.data.AppContainer
import com.personalai.app.ui.screens.AboutScreen
import com.personalai.app.ui.screens.ChatScreen
import com.personalai.app.ui.screens.ChatsScreen
import com.personalai.app.ui.screens.ExploreScreen
import com.personalai.app.ui.screens.MemoryScreen
import com.personalai.app.ui.screens.ModelDownloadScreen
import com.personalai.app.ui.screens.ModelEditorScreen
import com.personalai.app.ui.screens.ModelsScreen
import com.personalai.app.ui.screens.PersonaEditorScreen
import com.personalai.app.ui.screens.SettingsScreen
import com.personalai.app.ui.screens.WelcomeScreen
import com.personalai.app.ui.components.ArtworkImage
import com.personalai.app.ui.i18n.t
import com.personalai.app.ui.theme.LocalThemeSpec
import com.personalai.app.ui.theme.PersonalAiTheme
import kotlinx.coroutines.launch

class PersonalAiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

object Routes {
    const val WELCOME = "welcome"
    const val CHATS = "chats"
    const val EXPLORE = "explore"
    const val CHAT = "chat/{chatId}"
    const val PERSONA_NEW = "persona/new?scenarioId={scenarioId}"
    const val PERSONA_EDIT = "persona/{personaId}"
    const val MODELS = "models"
    const val MODEL_ADD = "model/add"
    const val MODEL_DOWNLOAD = "models/download"
    const val MODEL_EDIT = "model/{modelId}"
    const val MEMORY = "memory"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun chat(chatId: Long) = "chat/$chatId"
    fun personaNew(scenarioId: String? = null) =
        if (scenarioId == null) "persona/new" else "persona/new?scenarioId=$scenarioId"
    fun persona(personaId: Long) = "persona/$personaId"
    fun model(modelId: Long) = "model/$modelId"
}

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels { AppViewModel.factory((application as PersonalAiApplication).container) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsState()
            PersonalAiTheme(
                themeId = settings.themeId,
                rtlLanguage = com.personalai.app.domain.Languages
                    .byTag(settings.languageTag).rtl,
            ) {
                AppRoot(vm)
            }
        }
    }
}

private data class DrawerEntry(val label: String, val icon: ImageVector, val route: String)

@Composable
private fun AppRoot(vm: AppViewModel) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vm.events.collect { message -> snackbar.showSnackbar(message) }
    }

    // System back closes the drawer when it is open (was missing).
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val settings by vm.settings.collectAsState()
    val spec = LocalThemeSpec.current

    // The selected language, provided to the whole tree once — every t()
    // call below reads it, so switching language in Settings recomposes the
    // entire interface immediately (was missing: t() always fell back to
    // English because this provider was never installed).
    androidx.compose.runtime.CompositionLocalProvider(
        com.personalai.app.ui.i18n.LocalAppLanguage provides
            com.personalai.app.domain.Languages.byTag(settings.languageTag),
    ) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                AppDrawerContent(vm, nav) { scope.launch { drawerState.close() } }
            }
        },
    ) {
        // Theme artwork backdrop behind every screen (like the mockup) —
        // screens own their window insets, so this Scaffold consumes none.
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
            ArtworkImage(
                asset = spec.backgroundAsset,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.85f),
            )
            // Adaptive scrim: artwork stays visible but every theme's text
            // (light or dark scheme) stays readable on top of it. Kept high
            // (0.95 at top/bottom, 0.88 mid) so labels never wash out.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                            )
                        )
                    ),
            )
            androidx.compose.material3.Scaffold(
                snackbarHost = { SnackbarHost(snackbar, Modifier.navigationBarsPadding()) },
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
            ) { padding ->
            NavHost(
                navController = nav,
                startDestination = if (settings.welcomeSeen) Routes.CHATS else Routes.WELCOME,
                modifier = Modifier.padding(padding),
            ) {
                composable(Routes.WELCOME) {
                    WelcomeScreen(
                        onGetStarted = {
                            vm.updateSettings { it.copy(welcomeSeen = true) }
                            nav.navigate(Routes.CHATS) {
                                popUpTo(Routes.WELCOME) { inclusive = true }
                            }
                        },
                        onSettings = { nav.navigate(Routes.SETTINGS) },
                    )
                }
                composable(Routes.CHATS) {
                    ChatsScreen(
                        vm = vm,
                        onOpenChat = { nav.navigate(Routes.chat(it)) },
                        onExplore = { nav.navigate(Routes.EXPLORE) },
                        onMemory = { nav.navigate(Routes.MEMORY) },
                        onSettings = { nav.navigate(Routes.SETTINGS) },
                        onNewChat = { nav.navigate(Routes.EXPLORE) },
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                    )
                }
                composable(Routes.EXPLORE) {
                    ExploreScreen(
                        vm = vm,
                        onOpenChat = { nav.navigate(Routes.chat(it)) },
                        onCreatePersona = { scenarioId -> nav.navigate(Routes.personaNew(scenarioId)) },
                        onEditPersona = { nav.navigate(Routes.persona(it)) },
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    Routes.CHAT,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                ) { entry ->
                    val chatId = entry.arguments?.getLong("chatId") ?: return@composable
                    ChatScreen(
                        vm = vm,
                        chatId = chatId,
                        onBack = { nav.popBackStack() },
                        onEditPersona = { nav.navigate(Routes.persona(it)) },
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenModels = { nav.navigate(Routes.MODELS) },
                    )
                }
                composable(
                    Routes.PERSONA_NEW,
                    arguments = listOf(
                        navArgument("scenarioId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                ) { entry ->
                    PersonaEditorScreen(
                        vm = vm,
                        personaId = null,
                        initialScenarioId = entry.arguments?.getString("scenarioId"),
                        onDone = { nav.popBackStack() },
                    )
                }
                composable(
                    Routes.PERSONA_EDIT,
                    arguments = listOf(navArgument("personaId") { type = NavType.LongType }),
                ) { entry ->
                    PersonaEditorScreen(
                        vm = vm,
                        personaId = entry.arguments?.getLong("personaId") ?: return@composable,
                        initialScenarioId = null,
                        onDone = { nav.popBackStack() },
                    )
                }
                composable(Routes.MODELS) {
                    ModelsScreen(
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onAddModel = { nav.navigate(Routes.MODEL_ADD) },
                        onEditModel = { nav.navigate(Routes.model(it)) },
                        onDownloadModel = { nav.navigate(Routes.MODEL_DOWNLOAD) },
                    )
                }
                composable(Routes.MODEL_DOWNLOAD) {
                    ModelDownloadScreen(vm = vm, onBack = { nav.popBackStack() })
                }
                composable(Routes.MODEL_ADD) {
                    ModelEditorScreen(
                        vm = vm,
                        modelId = null,
                        onDone = { nav.popBackStack() },
                    )
                }
                composable(
                    Routes.MODEL_EDIT,
                    arguments = listOf(navArgument("modelId") { type = NavType.LongType }),
                ) { entry ->
                    ModelEditorScreen(
                        vm = vm,
                        modelId = entry.arguments?.getLong("modelId") ?: return@composable,
                        onDone = { nav.popBackStack() },
                    )
                }
                composable(Routes.MEMORY) {
                    MemoryScreen(vm = vm, onBack = { nav.popBackStack() })
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(vm = vm, onBack = { nav.popBackStack() })
                }
                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { nav.popBackStack() })
                }
            }
            }
        }
    }
    } // CompositionLocalProvider(LocalAppLanguage …)
}

@Composable
private fun AppDrawerContent(
    vm: AppViewModel,
    nav: NavHostController,
    close: () -> Unit,
) {
    val chats by vm.chats.collectAsState()
    val personas by vm.personas.collectAsState()

    // Header: the most recent persona (or the favourite) with an "Online" dot,
    // mirroring the reference mockup's drawer.
    val headerPersona = remember(chats, personas) {
        val latestChat = chats.firstOrNull()
        personas.firstOrNull { it.id == latestChat?.personaId }
            ?: personas.firstOrNull { it.isFavorite }
            ?: personas.firstOrNull()
    }

    androidx.compose.foundation.layout.Column(modifier = Modifier.padding(16.dp)) {
        headerPersona?.let { persona ->
            com.personalai.app.ui.components.PersonaAvatar(
                name = persona.name,
                avatarAsset = persona.avatarAsset,
                colorIndex = persona.name.hashCode(),
                size = 56.dp,
            )
            Text(
                text = persona.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            com.personalai.app.ui.components.StatusDot(text = t("common.online"))
        }
        androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    }

    val entries = listOf(
        DrawerEntry(t("nav.newChat"), Icons.Rounded.Add, Routes.EXPLORE),
        DrawerEntry(t("nav.companions"), Icons.Rounded.Pets, Routes.EXPLORE),
        DrawerEntry(t("nav.modelManager"), Icons.Rounded.Memory, Routes.MODELS),
        DrawerEntry(t("nav.memory"), Icons.Rounded.Psychology, Routes.MEMORY),
        DrawerEntry(t("common.settings"), Icons.Rounded.Settings, Routes.SETTINGS),
        DrawerEntry(t("common.about"), Icons.Rounded.Info, Routes.ABOUT),
    )
    entries.forEach { entry ->
        NavigationDrawerItem(
            icon = { Icon(entry.icon, contentDescription = null) },
            label = { Text(entry.label) },
            selected = false,
            onClick = {
                close()
                nav.navigate(entry.route)
            },
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
    TextButton(
        onClick = {
            close()
            vm.notify(
                com.personalai.app.domain.L10n.t("nav.importExportHint")
            )
        },
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Icon(Icons.Rounded.IosShare, contentDescription = null)
        Text(t("nav.importExport"), modifier = Modifier.padding(start = 12.dp))
    }
}
