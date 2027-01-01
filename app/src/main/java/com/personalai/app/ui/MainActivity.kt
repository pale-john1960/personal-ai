package com.personalai.app.ui

import android.app.Application
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personalai.app.R
import com.personalai.app.data.AppContainer
import com.personalai.app.ui.components.ArtworkImage
import com.personalai.app.ui.components.BackgroundMode
import com.personalai.app.ui.components.backgroundScrim
import com.personalai.app.ui.components.StatusDot
import com.personalai.app.ui.screens.AboutScreen
import com.personalai.app.ui.screens.ChatScreen
import com.personalai.app.ui.screens.ChatsScreen
import com.personalai.app.ui.screens.ExploreScreen
import com.personalai.app.ui.screens.MemoryScreen
import com.personalai.app.ui.screens.ModelDownloadScreen
import com.personalai.app.ui.screens.ModelEditorScreen
import com.personalai.app.ui.screens.ModelsScreen
import com.personalai.app.ui.screens.PersonaEditorScreen
import com.personalai.app.ui.screens.ScenarioEditorScreen
import com.personalai.app.ui.screens.ScenarioMakerScreen
import com.personalai.app.ui.screens.SettingsScreen
import com.personalai.app.ui.screens.WelcomeScreen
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
    const val SCENARIO_MAKER = "scenarios"
    const val SCENARIO_EDIT = "scenario/{scenarioId}"

    fun chat(chatId: Long) = "chat/$chatId"
    fun personaNew(scenarioId: String? = null) =
        if (scenarioId == null) "persona/new" else "persona/new?scenarioId=$scenarioId"
    fun persona(personaId: Long) = "persona/$personaId"
    fun model(modelId: Long) = "model/$modelId"
    fun scenarioEdit(id: String) = "scenario/${android.net.Uri.encode(id)}"
}

class MainActivity : FragmentActivity() {
    private val vm: AppViewModel by viewModels { AppViewModel.factory((application as PersonalAiApplication).container) }

    private var locked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsState()
            val language = AppLanguage.byTag(settings.languageTag)
            val context = LocalContext.current
            val localized = remember(language, context) {
                Localization.localizedContext(context, language)
            }
            androidx.compose.runtime.CompositionLocalProvider(
                // The localized Context below is a configuration context, not an
                // Activity, so Compose can no longer discover the registry owner
                // through it. Provide the Activity explicitly: every screen uses
                // rememberLauncherForActivityResult (mic, image/file pickers).
                androidx.activity.compose.LocalActivityResultRegistryOwner provides this@MainActivity,
                androidx.compose.ui.platform.LocalContext provides localized,
                LocalLayoutDirection provides if (language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                LocalAppLanguage provides language,
            ) {
                PersonalAiTheme(themeId = settings.themeId) {
                    Box(Modifier.fillMaxSize()) {
                        AppRoot(vm)
                        if (locked) {
                            LockOverlay()
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (vm.settings.value.appLockEnabled) {
            locked = true
            authenticate()
        } else {
            locked = false
        }
    }

    /** Device credential (PIN/pattern/password) or biometrics — whatever the
     *  user has enrolled. Uses the platform prompt, no custom PIN UI. */
    private fun authenticate() {
        val manager = BiometricManager.from(this)
        val can = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        )
        if (can != BiometricManager.BIOMETRIC_SUCCESS) {
            // Nothing enrolled: the toggle in Settings explains it.
            locked = false
            return
        }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    locked = false
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    // Cancel/back stays locked; the user can tap to retry.
                    locked = true
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.lock_title))
            .setSubtitle(getString(R.string.lock_subtitle))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
            .build()
        runCatching { prompt.authenticate(info) }.onFailure { locked = false }
    }

    @Composable
    private fun LockOverlay() {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.lock_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(20.dp))
                TextButton(onClick = { authenticate() }) {
                    Text(stringResource(R.string.lock_unlock))
                }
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

    androidx.activity.compose.BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val settings by vm.settings.collectAsState()
    val settingsLoaded by vm.settingsLoaded.collectAsState()
    val spec = LocalThemeSpec.current

    // The start destination is fixed ONCE, after the persisted settings have
    // been read. Deriving it directly from `settings` meant NavHost rebuilt
    // its graph when the defaults flipped to the stored values a few frames
    // into every cold start (a source of inconsistent navigation states).
    val startDestination = remember { mutableStateOf<String?>(null) }
    if (settingsLoaded && startDestination.value == null) {
        startDestination.value = if (settings.welcomeSeen) Routes.CHATS else Routes.WELCOME
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                AppDrawerContent(vm, nav) { scope.launch { drawerState.close() } }
            }
        },
    ) {
        // Backdrop behind every screen (like the mockup). Screens own their
        // window insets, so this Scaffold consumes none. The user picks how
        // much artwork shows: full, soft, or none (Settings → Appearance).
        val backgroundMode = remember(settings.backgroundMode) {
            BackgroundMode.byId(settings.backgroundMode)
        }
        val flatBackdrop = if (spec.backgroundAsset == null && backgroundMode.drawsArtwork) {
            // Themes without artwork fall back to their hero gradient.
            androidx.compose.ui.graphics.Brush.verticalGradient(listOf(spec.gradientStart, spec.gradientEnd))
        } else {
            androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.background)
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(flatBackdrop),
        ) {
            if (backgroundMode.drawsArtwork && spec.backgroundAsset != null) {
                ArtworkImage(
                    asset = spec.backgroundAsset,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(backgroundMode.artworkAlpha),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .backgroundScrim(backgroundMode, MaterialTheme.colorScheme.background),
            )
            androidx.compose.material3.Scaffold(
                snackbarHost = { SnackbarHost(snackbar, Modifier.navigationBarsPadding()) },
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
            ) { padding ->
                // Nothing is composed until the start destination is known, so
                // the graph is built exactly once per session.
                val start = startDestination.value
                if (start != null) NavHost(
                    navController = nav,
                    startDestination = start,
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
                            onExplore = {
                                nav.navigate(Routes.EXPLORE) { launchSingleTop = true }
                            },
                            onMemory = { nav.navigate(Routes.MEMORY) { launchSingleTop = true } },
                            onSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                            onNewChat = {
                                nav.navigate(Routes.EXPLORE) { launchSingleTop = true }
                            },
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                        )
                    }
                    composable(Routes.EXPLORE) {
                        ExploreScreen(
                            vm = vm,
                            onOpenChat = { nav.navigate(Routes.chat(it)) },
                            onCreatePersona = { scenarioId -> nav.navigate(Routes.personaNew(scenarioId)) },
                            onEditPersona = { nav.navigate(Routes.persona(it)) },
                            onScenarioMaker = { nav.navigate(Routes.SCENARIO_MAKER) },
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
                    composable(Routes.SCENARIO_MAKER) {
                        ScenarioMakerScreen(
                            vm = vm,
                            onBack = { nav.popBackStack() },
                            onEdit = { nav.navigate(Routes.scenarioEdit(it)) },
                            onCreate = { nav.navigate(Routes.scenarioEdit("new")) },
                        )
                    }
                    composable(
                        Routes.SCENARIO_EDIT,
                        arguments = listOf(navArgument("scenarioId") { type = NavType.StringType }),
                    ) { entry ->
                        ScenarioEditorScreen(
                            vm = vm,
                            scenarioId = entry.arguments?.getString("scenarioId")?.let {
                                if (it == "new") null else android.net.Uri.decode(it)
                            },
                            onBack = { nav.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppDrawerContent(
    vm: AppViewModel,
    nav: NavHostController,
    close: () -> Unit,
) {
    val chats by vm.chats.collectAsState()
    val personas by vm.personas.collectAsState()

    val headerPersona = remember(chats, personas) {
        val latestChat = chats.firstOrNull()
        personas.firstOrNull { it.id == latestChat?.personaId }
            ?: personas.firstOrNull { it.isFavorite }
            ?: personas.firstOrNull()
    }

    Column(modifier = Modifier.padding(16.dp)) {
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
            StatusDot(text = stringResource(R.string.drawer_online))
        }
        androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    }

    val entries = listOf(
        DrawerEntry(stringResource(R.string.nav_new_chat), Icons.Rounded.Add, Routes.EXPLORE),
        DrawerEntry(stringResource(R.string.nav_companions), Icons.Rounded.Pets, Routes.EXPLORE),
        DrawerEntry(stringResource(R.string.nav_models), Icons.Rounded.Memory, Routes.MODELS),
        DrawerEntry(stringResource(R.string.nav_memory), Icons.Rounded.Psychology, Routes.MEMORY),
        DrawerEntry(stringResource(R.string.nav_scenarios), Icons.Rounded.Add, Routes.SCENARIO_MAKER),
        DrawerEntry(stringResource(R.string.nav_settings), Icons.Rounded.Settings, Routes.SETTINGS),
        DrawerEntry(stringResource(R.string.nav_about), Icons.Rounded.Info, Routes.ABOUT),
    )
    entries.forEach { entry ->
        NavigationDrawerItem(
            icon = { Icon(entry.icon, contentDescription = null) },
            label = { Text(entry.label) },
            selected = false,
            onClick = {
                close()
                nav.navigate(entry.route) { launchSingleTop = true }
            },
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
    TextButton(
        onClick = {
            close()
            vm.notify(R.string.nav_import_export_notice)
        },
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Icon(Icons.Rounded.IosShare, contentDescription = null)
        Text(
            stringResource(R.string.nav_import_export),
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}
