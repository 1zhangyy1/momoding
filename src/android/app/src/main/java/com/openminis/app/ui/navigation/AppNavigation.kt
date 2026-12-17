package com.openminis.app.ui.navigation

import kotlinx.coroutines.launch // momoding
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.openminis.app.deeplink.DeepLinkAction
import com.openminis.app.deeplink.DeepLinkCoordinator
import com.openminis.app.ui.settings.KEY_LAUNCH_SESSION
import com.openminis.app.ui.settings.getAppearancePrefs
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Code
import com.openminis.app.data.repository.ChatRepository
import com.openminis.app.data.repository.ProviderRepository
import com.openminis.app.ui.chat.ChatScreen
import com.openminis.app.ui.sessions.SessionListScreen
import com.openminis.app.ui.settings.AboutScreen
import com.openminis.app.ui.settings.AddAgentLoopGroupsScreen
import com.openminis.app.ui.settings.AddAgentLoopModelsScreen
import com.openminis.app.ui.settings.AddCustomModelScreen
import com.openminis.app.ui.settings.BackgroundSettingsScreen
import com.openminis.app.ui.settings.AddModelsToGroupScreen
import com.openminis.app.ui.settings.ShadowVoiceDetailScreen
import com.openminis.app.ui.settings.AddProviderScreen
import com.openminis.app.ui.settings.ModelEntryDetailScreen
import com.openminis.app.ui.settings.ModelGroupDetailScreen
import com.openminis.app.ui.settings.ModelGroupsScreen
import com.openminis.app.ui.settings.ProviderDetailScreen
import com.openminis.app.ui.settings.ProviderListScreen
import com.openminis.app.ui.sandbox.FileBrowserScreen
import com.openminis.app.ui.sandbox.FileBrowserViewModel
import com.openminis.app.ui.sandbox.FileItem
import com.openminis.app.ui.sandbox.FilePreviewScreen
import com.openminis.app.ui.sandbox.RootfsManagementScreen
import com.openminis.app.ui.settings.EnvironmentVariablesScreen
import com.openminis.app.ui.settings.AppearanceScreen
import com.openminis.app.ui.settings.SettingsScreen
import com.openminis.app.ui.settings.SystemPermissionsScreen
import com.openminis.app.ui.settings.SessionStorageDetailScreen
import com.openminis.app.ui.settings.SkillDetailScreen
import com.openminis.app.ui.settings.StorageManagementScreen
import com.openminis.app.ui.settings.SkillFileViewerScreen
import com.openminis.app.ui.settings.UsageStatsScreen
import com.openminis.app.ui.settings.MinisSkillsBrowserScreen
import com.openminis.app.ui.settings.MountDetailScreen
import com.openminis.app.ui.settings.MountedFoldersScreen
import com.openminis.app.ui.settings.SharedFolderDetailScreen
import com.openminis.app.ui.settings.SharedFoldersScreen
import com.openminis.app.ui.settings.SkillsManagementScreen
import com.openminis.app.data.repository.EnvVarRepository
import com.openminis.app.data.repository.MemoryRepository
import com.openminis.app.data.repository.SkillRepository
import com.openminis.app.ui.settings.LogDetailScreen
import com.openminis.app.ui.settings.LogManagementScreen
import com.openminis.app.ui.settings.OffloadPermissionScreen
import com.openminis.app.sandbox.RootfsManager
import com.openminis.app.sandbox.TerminalSession
import com.openminis.app.ui.terminal.TerminalScreen
import com.openminis.app.ui.onboarding.OnboardingModelSelectionScreen

// T342: Material 3 motion easing curves. Compose-Material3 (1.3.x) ships
// `MotionScheme` only in 1.4-alpha; mirror the spec values directly so we
// don't take a dependency-bump tax just for two CubicBezierEasing instances.
// Source: m3.material.io/styles/motion/easing-and-duration/tokens-specs
private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

object Routes {
    const val SESSION_LIST = "sessions"
    const val CHAT = "chat/{sessionId}"
    const val SETTINGS = "settings"
    const val PROVIDER_LIST = "providers"
    const val ADD_PROVIDER = "add_provider"
    const val PROVIDER_DETAIL = "provider/{instanceId}"
    /** [T-android-provider-voice] Read-only shadow Voice Service detail. */
    const val SHADOW_VOICE_DETAIL = "voice_service/{instanceId}"
    const val MODEL_GROUPS = "model_groups"
    const val MODEL_GROUP_DETAIL = "model_group/{groupId}"
    const val ADD_MODELS_TO_GROUP = "add_models_to_group/{groupId}"
    /** T185: picker that adds model *entries* to the agent-loop set. */
    const val ADD_MODELS_TO_AGENT_LOOP = "add_models_to_agent_loop"
    /** T185: picker that adds model *groups* to the agent-loop set. */
    const val ADD_GROUPS_TO_AGENT_LOOP = "add_groups_to_agent_loop"
    /** T171→T182: AGENT_LOOP_MODELS deprecated (the screen lived inside
     *  Settings, now the picker is a section inside ModelGroupsScreen).
     *  Route declared so any back-compat deep-link string from preview
     *  builds pops back instead of crashing. */
    const val AGENT_LOOP_MODELS = "agent_loop_models"
    const val MODEL_ENTRY_DETAIL = "model_entry/{instanceId}/{entryId}"
    const val ADD_CUSTOM_MODEL = "add_custom_model/{instanceId}"
    const val STORAGE = "storage"
    const val BACKUP = "backup"
    /**
     * [T-onboarding-restore-link] One-shot key the caller sets on its own
     * savedStateHandle before navigating to [BACKUP] to open on a given tab.
     * A handle value rather than a route argument: the BACKUP route string is
     * matched verbatim by getBackStackEntry / pop-to-BACKUP in the restore
     * browse flow, and an optional argument would change its pattern.
     */
    const val BACKUP_INITIAL_TAB_KEY = "backup_initial_tab"
    const val BACKUP_DESTINATIONS = "backup_destinations"
    const val BACKUP_HISTORY_DETAIL = "backup_history_detail"
    const val BACKUP_DESTINATION_BROWSE = "backup_destination_browse"
    const val RESTORE_BROWSE = "restore_browse"
    // [T-android-restore-server-list] The servers you can restore FROM, plus
    // an Add Server entry. Separate from BACKUP_DESTINATIONS, which is the
    // editable management screen for the same servers.
    const val RESTORE_SERVERS = "restore_servers"
    const val SESSION_STORAGE_DETAIL = "session_storage/{sessionId}"
    const val ROOTFS_MANAGEMENT = "rootfs_management"
    const val MIRROR_CATEGORY_DETAIL = "mirror_category/{categoryKey}"
    fun mirrorCategoryDetail(categoryKey: String) = "mirror_category/$categoryKey"
    const val FILE_BROWSER = "file_browser"
    const val FILE_PREVIEW = "file_preview"
    const val ENV_VARS = "env_vars"
    const val SKILLS = "skills"
    const val SKILL_DETAIL = "skill/{skillId}"
    const val SKILL_FILE = "skill_file/{skillId}/{relativePath}"
    const val MINIS_SKILLS_BROWSER = "minis_skills_browser"

    fun skillDetail(skillId: String) = "skill/$skillId"
    fun skillFile(skillId: String, relativePath: String = "SKILL.md"): String {
        // Path may contain `/`, which the nav library treats as a route
        // separator. URL-encode so subdirectory paths survive a round-trip.
        val encoded = java.net.URLEncoder.encode(relativePath, "UTF-8").replace("+", "%20")
        return "skill_file/$skillId/$encoded"
    }
    const val TERMINAL = "terminal?initCommand={initCommand}&sessionId={sessionId}"
    fun terminal(initCommand: String? = null, sessionId: String? = null): String {
        // URLEncoder follows application/x-www-form-urlencoded — spaces become `+`.
        // Nav library only %-decodes the route, so `+` would reach the screen literally.
        // Replace `+` with `%20` so Nav decodes it back to a space.
        fun enc(v: String) = java.net.URLEncoder.encode(v, "UTF-8").replace("+", "%20")
        val params = buildList {
            if (initCommand != null) add("initCommand=${enc(initCommand)}")
            if (sessionId != null) add("sessionId=${enc(sessionId)}")
        }
        return if (params.isEmpty()) "terminal" else "terminal?${params.joinToString("&")}"
    }
    /** Chat-files browser: opens FileBrowser rooted at /var/minis for the session. */
    const val CHAT_FILES = "chat_files/{sessionId}?path={path}"
    /** [path]: optional Linux folder to open at (a tapped minis:// folder link). */
    fun chatFiles(sessionId: String, path: String? = null) =
        if (path == null) "chat_files/$sessionId" else "chat_files/$sessionId?path=${android.net.Uri.encode(path)}"
    const val MEMORY = "memory"
    /** The old Settings › Agents link; opens the tools page. */
    const val AGENTS = "agents"
    /** [T-tools-granular-switches] Settings > Agent Runtime > Tools. */
    const val AGENT_TOOLS = "agent_tools"
    /** [T-mcp-integration-android] MCP Integrations management screen. */
    const val MCP = "mcp"
    /** [T-soul-md] SOUL.md editor. */
    const val SOUL = "soul"
    const val PERMISSIONS = "permissions"
    /**
     * T322 / [T-android-privileged-backend]: Shizuku-protocol manager
     * walkthrough — handles both Shizuku and AXManager (they share the same
     * binder protocol + client SDK).
     */
    const val SHIZUKU = "shizuku"
    /** T323: System Permissions (Accessibility service status, etc.). */
    const val SYSTEM_PERMISSIONS = "system_permissions"
    const val USAGE_STATS = "usage_stats"
    const val LOGS = "logs"
    const val LOG_DETAIL = "log_detail/{fileName}"
    const val APPEARANCE = "appearance"
    const val BACKGROUND = "background"
    const val ABOUT = "about"
    const val ONBOARDING_MODELS = "onboarding_models"
    /** T219-2: Mount external folders settings + detail. */
    const val MOUNTED_FOLDERS = "mounted_folders"
    const val MOUNTED_FOLDERS_DETAIL = "mounted_folders_detail/{mountId}"
    fun mountedFoldersDetail(mountId: String) = "mounted_folders_detail/$mountId"
    /** T235: Shared folders (Shared / Skills / Memory) — fixed list. */
    const val SHARED_FOLDERS = "shared_folders"
    const val SHARED_FOLDERS_DETAIL = "shared_folders_detail/{folderId}"
    fun sharedFoldersDetail(folderId: String) = "shared_folders_detail/$folderId"
    /** [T-android-scheduled-tasks-design] Scheduled tasks list + editor. */
    const val SCHEDULED_TASKS = "scheduled_tasks"
    const val SCHEDULED_TASK_EDIT = "scheduled_tasks/edit?taskId={taskId}"
    fun scheduledTaskEdit(taskId: String? = null): String =
        if (taskId == null) "scheduled_tasks/edit" else "scheduled_tasks/edit?taskId=$taskId"
    // [T-android-scheduled-tasks-run-records] per-task execution log.
    const val SCHEDULED_TASK_RUNS = "scheduled_tasks/runs/{taskId}"
    fun scheduledTaskRuns(taskId: String): String = "scheduled_tasks/runs/$taskId"

    fun logDetail(fileName: String) = "log_detail/$fileName"
    fun sessionStorageDetail(sessionId: String) = "session_storage/$sessionId"
    fun chat(sessionId: String) = "chat/$sessionId"
    fun providerDetail(instanceId: String) = "provider/$instanceId"
    fun shadowVoiceDetail(instanceId: String) = "voice_service/$instanceId"
    fun modelGroupDetail(groupId: String) = "model_group/$groupId"
    fun addModelsToGroup(groupId: String) = "add_models_to_group/$groupId"
    // [T-android-model-entry-route-slash-crash] entryId is a composite key
    // "<instanceId>/<modelId>" (compositeEntryKey) — it CONTAINS a '/'. Left
    // raw, that slash splits the route into an extra path segment, so the
    // built route no longer matches the registered MODEL_ENTRY_DETAIL pattern
    // (model_entry/{instanceId}/{entryId}) and navigate() throws
    // IllegalArgumentException "destination … cannot be found" — a guaranteed
    // crash on tapping any model whose id carries a '/'. URL-encode it so the
    // slash becomes %2F (one segment); the receiver decodes it back.
    fun modelEntryDetail(instanceId: String, entryId: String) =
        "model_entry/${android.net.Uri.encode(instanceId)}/${android.net.Uri.encode(entryId)}"
    fun addCustomModel(instanceId: String) = "add_custom_model/$instanceId"
}

/** Holder for file preview navigation state (not serializable via nav args). */
internal object FilePreviewHolder {
    var currentItem: FileItem? = null
    var fileBrowserViewModel: FileBrowserViewModel? = null
}

@Composable
fun AppNavigation(
    chatRepository: ChatRepository,
    providerRepository: ProviderRepository,
    envVarRepository: EnvVarRepository? = null,
    skillRepository: SkillRepository? = null,
    mcpRepository: com.openminis.app.data.repository.MCPRepository? = null,
    memoryRepository: MemoryRepository? = null,
    navController: NavHostController = rememberNavController(),
    initialDeepLink: DeepLinkAction? = null,
) {
    val context = LocalContext.current

    // T219-5: use the application-scoped singleton from MinisApp so UI
    // add/remove shares state with PRootKernel and the lifecycle re-probe
    // path. Pre-T219-5 this `remember { MountedFoldersStore(...) }` created
    // a SECOND independent instance — UI list updated but PRoot never
    // saw the change because PRootKernel.mountedFoldersStore pointed at
    // the application-scoped singleton in MinisApp.
    val mountedFoldersStore = remember {
        (context.applicationContext as com.openminis.app.MinisApp).mountedFoldersStore
    }

    // Handle initial deep link after composition
    LaunchedEffect(initialDeepLink) {
        when (initialDeepLink) {
            is DeepLinkAction.OpenTerminal -> {
                navController.safeNavigate(Routes.terminal(initialDeepLink.initCommand))
            }
            is DeepLinkAction.OpenSession -> {
                // T-double-chat-fix: on process-death recreation NavController
                // auto-restores [SESSION_LIST, chat/<id>] AND MainActivity
                // synthesizes an OpenSession deep-link from saved state. A
                // bare navigate() pushed a SECOND chat entry, forcing the
                // user to press back twice. launchSingleTop collapses the
                // duplicate; popUpTo(SESSION_LIST, saveState=true) +
                // restoreState=true preserves chat-screen state across the
                // hop. When the synthesized deep-link is a no-op (chat
                // already on top) launchSingleTop short-circuits.
                // momoding: a plain navigate, as the launch dispatcher does (T314): at a cold start the
                // list is not RESUMED yet and safeNavigate dropped this, leaving the person on the list
                navController.navigate(Routes.chat(initialDeepLink.sessionId)) {
                    popUpTo(Routes.SESSION_LIST) { inclusive = false }
                    launchSingleTop = true
                }
            }
            is DeepLinkAction.CreateEnvironmentVariable -> {
                DeepLinkCoordinator.setPendingEnvVarCreate(
                    initialDeepLink.key,
                    initialDeepLink.value,
                    initialDeepLink.note,
                )
                navController.safeNavigate(Routes.ENV_VARS)
            }
            // T183: any settings screen reachable by route string. The
            // parser already resolved the path → route mapping so we
            // just navigate.
            is DeepLinkAction.OpenSettingsScreen -> {
                // momoding: on a cold start safeNavigate dropped this (the start destination is not
                // RESUMED yet — the T314 trap) and left upstream's session list showing. The main chat
                // goes underneath, so Back from the page returns to the conversation.
                navController.navigate(Routes.chat(app.momoding.home.MainChat.resolve(context, chatRepository))) {
                    popUpTo(Routes.SESSION_LIST) { inclusive = false }
                }
                navController.navigate(initialDeepLink.route)
            }
            is DeepLinkAction.OpenPermissionSettings -> {
                navController.safeNavigate(Routes.PERMISSIONS)
            }
            // OpenHtmlPreview is handled by setting startDestination
            // (see below) so the NavHost mounts directly into the right
            // chat — no safeNavigate dance, no sessions-list flash.
            is DeepLinkAction.OpenHtmlPreview -> {}
            // App-icon quick actions: all three open a fresh draft chat.
            // Voice/camera additionally seed DeepLinkCoordinator.pendingChatAction
            // (done up-front in startDestination block below so the seed
            // lands before ChatScreen's first compose).
            is DeepLinkAction.NewChat,
            is DeepLinkAction.NewVoiceChat,
            is DeepLinkAction.NewCameraChat -> {
                // Navigation handled by startDestination = chat/<__new__…>
                // when the launch intent carries one of these actions.
                // Nothing to do here — see startDestination block below.
            }
            else -> {}
        }
    }

    // Resolve launch session preference once into a deferred navigation target.
    // T314: this LaunchedEffect fires the same frame the NavHost mounts, so
    // the SESSION_LIST start-destination's NavBackStackEntry is still in
    // STARTED state when we'd otherwise call navigate(). safeNavigate() —
    // designed to defang the back-then-tap race — early-returns whenever
    // the current entry isn't RESUMED, which silently dropped every
    // launch-session navigation and left the user on the home screen
    // regardless of mode 1 / 2 / 0. Wait for the start destination to
    // settle into RESUMED before navigating; for mode 3 (Home) we don't
    // need to navigate at all so we can skip the wait entirely.
    remember { app.momoding.home.LaunchGate.reset() } // momoding: a new Activity, a new launch decision
    LaunchedEffect(Unit) {
        try {
        val hasDeepLink = initialDeepLink != null && initialDeepLink !is DeepLinkAction.Unknown
        if (hasDeepLink) return@LaunchedEffect
        val hasPendingShare =
            com.openminis.app.share.ShareCoordinator.bufferVersion.value > 0
        val rawMode = getAppearancePrefs(context).getInt(KEY_LAUNCH_SESSION, 0)
        // Hang-detector circuit breaker: if the previous launches racked up
        // ≥3 main-thread hangs, force mode = 3 (home) so we don't reopen
        // the session/chat that was hanging. The user clears this either
        // by completing a chat session quietly (HangDetector.markHealthyTick
        // on ChatScreen) or by tapping the manual reset in Settings.
        //
        // Crash-frequency circuit breaker: same effect, different trigger.
        // When CrashFrequencyDetector tripped on the previous boot it set
        // a 1-hour force-home grace window — within that window every
        // launch lands on Home regardless of the user's Launch Session
        // preference, even after they dismissed the share dialog. Avoids
        // re-entering the session that may have been the crash trigger.
        //
        // [T-android-larky-longsession-followup] Beacon-driven restart-count
        // gate: the previous cycle ended in crash_or_stall AND the rolling
        // count of consecutive crashed launches exceeds the threshold
        // (default 3). Catches the "process repeatedly killed re-entering
        // the same monster session" pattern that the existing
        // HangDetector breaker misses when hangs short-circuit before the
        // SharedPreferences counter increments. Resets automatically the
        // moment the user has ANY non-crash_or_stall cycle (clean_exit /
        // silent_kill / first_launch) — see LaunchCycleBeacon.lastRestartCount.
        val mode = if (
            com.openminis.app.diagnostics.HangDetector.shouldForceHomeOnLaunch(context) ||
            com.openminis.app.crash.CrashFrequencyDetector.shouldForceHomeOnLaunch(context) ||
            com.openminis.app.diagnostics.LaunchCycleBeacon.shouldForceHomeOnLaunch()
        ) 3 else rawMode
        // [T-android-first-launch-lands-home] Read once, before the mode
        // branches: "is this device set up at all?" is the question that
        // outranks the launch preference.
        val hasAnySession = chatRepository.dao.listSessions().isNotEmpty()
        // [T-android-hang-false-positive] Wait for the provider config to load
        // by SUSPENDING, bounded, instead of blocking the main thread: the
        // getter used to take configLock and waited up to 21 s behind a
        // saveConfig. If the load never completes (unreadable store), fall
        // through after the bound and read what is published, as before.
        kotlinx.coroutines.withTimeoutOrNull(2_000) { providerRepository.awaitConfigLoaded() }
        val hasAnyProvider = providerRepository.instances.isNotEmpty()
        // [XSessionDiag] Hypothesis 1 context: which launch mode actually applied.
        // rawMode is the user's preference (0 = auto, the default); mode is what
        // survived the force-home circuit breakers. Without this line a log that
        // lacks the "launch/auto" entry below is ambiguous — it could mean the
        // auto branch was not taken, or that this whole resolver never ran.
        com.openminis.app.logging.AppLogger.info(
            "XSessionDiag",
            "[XSessionDiag] launch/mode: rawMode=$rawMode effectiveMode=$mode " +
                "hasPendingShare=$hasPendingShare hasAnySession=$hasAnySession " +
                "hasAnyProvider=$hasAnyProvider",
        )
        // momoding: one Bot, one conversation. The app always opens the main chat, except on a
        // device with nothing set up yet (Home shows the onboarding steps) and after a crash or
        // hang loop (upstream's safety landing on Home, mode 3, is kept for those).
        val crashSafeHome = mode == 3 && rawMode != 3
        val target: String? = when {
            // momoding: a fresh install gets Momoding's three-page first run instead of the setup list
            app.momoding.onboarding.FirstRun.needed(context, hasAnyProvider) -> app.momoding.onboarding.ROUTE_FIRST_RUN
            !hasAnySession && !hasAnyProvider -> null
            crashSafeHome -> app.momoding.home.ROUTE_RECOVER // momoding: its own safety landing, not upstream's list
            else -> Routes.chat(app.momoding.home.MainChat.resolve(context, chatRepository))
        }
        if (target != null) {
            // T314: navigate directly without the safeNavigate guard.
            // safeNavigate exists to defang back-then-tap-settings races
            // where a popped destination is mid-tear-down — it requires
            // RESUMED to be safe. But this LaunchedEffect fires on the
            // first composition pass, when the start destination is
            // STARTED but not yet RESUMED. There's no race here: we're
            // the deterministic startup dispatcher, the start destination
            // hasn't even rendered, and we want to navigate to it BEFORE
            // it shows. Calling navigate() unconditionally produces the
            // intended cold-start dispatch (mode 1 → last session, mode 2
            // → new chat, mode 0 → auto). Pre-T314 the safeNavigate guard
            // silently dropped this navigation and stranded the user on
            // the SESSION_LIST start destination regardless of mode.
            navController.navigate(target) {
                popUpTo(Routes.SESSION_LIST) { inclusive = false }
            }
            // momoding: keep the list blank until the transition to the chat has covered it
            kotlinx.coroutines.delay(900)
        }
        } finally { app.momoding.home.LaunchGate.decide() } // momoding
    }

    // T185: warm-share fallback — if a share lands while the user is sitting
    // on the session list (cold-start with mode 3 that raced past the launch
    // resolver, or onNewIntent re-fires processPendingShare), route into a
    // fresh chat so ChatScreen's existing LaunchedEffect(shareBufferVersion)
    // can drain it. The drain itself is idempotent: consumeBuffer is one-shot,
    // so a ChatScreen already in the backstack won't double-inject.
    val shareBufferVersion by com.openminis.app.share.ShareCoordinator.bufferVersion.collectAsState()
    LaunchedEffect(shareBufferVersion) {
        if (shareBufferVersion == 0) return@LaunchedEffect
        val current = navController.currentDestination?.route ?: return@LaunchedEffect
        if (current == Routes.SESSION_LIST) {
            navController.safeNavigate(Routes.chat("__new__${java.util.UUID.randomUUID()}")) {
                popUpTo(Routes.SESSION_LIST) { inclusive = false }
            }
        }
    }

    // Pinned-shortcut cold start: when launched via
     // `minis://session/<id>/<resource-path>`, set the pending HTML
     // preview synchronously and start NavHost directly at the matching
     // chat so ChatScreen's LaunchedEffect consumes the pending state on
     // first composition — no sessions-list flash, no launch-session
     // preference detour.
    val htmlShortcut = initialDeepLink as? DeepLinkAction.OpenHtmlPreview
    // App-icon quick action cold start: mount NavHost directly at a fresh
    // draft chat, seeding the pending action so ChatScreen consumes it on
    // its first LaunchedEffect tick. Mirrors the htmlShortcut path —
    // avoids a sessions-list flash and a duplicate back-stack entry.
    val quickActionStart: String? = when (initialDeepLink) {
        is DeepLinkAction.NewVoiceChat -> {
            DeepLinkCoordinator.setPendingChatAction(
                DeepLinkCoordinator.ChatAction.START_VOICE,
            )
            Routes.chat("__new__${java.util.UUID.randomUUID()}")
        }
        is DeepLinkAction.NewCameraChat -> {
            DeepLinkCoordinator.setPendingChatAction(
                DeepLinkCoordinator.ChatAction.OPEN_CAMERA,
            )
            Routes.chat("__new__${java.util.UUID.randomUUID()}")
        }
        is DeepLinkAction.NewChat -> Routes.chat("__new__${java.util.UUID.randomUUID()}")
        else -> null
    }
    val startDestination = when {
        htmlShortcut != null -> {
            // Seed coordinator before NavHost composition so ChatScreen sees
            // the pending state on its very first LaunchedEffect tick.
            DeepLinkCoordinator.setPendingHtmlPreview(
                htmlShortcut.sessionId,
                htmlShortcut.resourcePath,
                htmlShortcut.title,
            )
            Routes.chat(htmlShortcut.sessionId)
        }
        quickActionStart != null -> quickActionStart
        else -> Routes.SESSION_LIST
    }
    app.momoding.update.UpdateOffer() // momoding: a new version is offered when the app opens, on whatever page
    NavHost(
        navController = navController,
        startDestination = startDestination,
        // T153: paint the in-app theme color underneath every transition
        // frame. Without this the NavHost's transition surface is
        // transparent and the window background bleeds through during
        // enter/exit animations — on dark mode the base Light window
        // background flashes white between screens. Tying the host to
        // the active Material colorScheme also keeps the first frame
        // correct on cold start.
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        // T342: Material 3 motion — shared-axis X transition.
        // Spec (m3.material.io/styles/motion/transitions):
        //   - enter uses EmphasizedDecelerate (cubic-bezier 0.05, 0.7, 0.1, 1.0)
        //     so the new destination eases in confidently
        //   - exit uses EmphasizedAccelerate (cubic-bezier 0.3, 0.0, 0.8, 0.15)
        //     so the leaving destination clears out fast
        //   - both legs together feel like a single 300ms motion (200ms
        //     exit overlapping 300ms enter), short enough that a rapid second
        //     tap still lands on the next destination once safeNavigate's
        //     RESUMED guard releases
        //   - the small slide distance (~SlideDirection default ≈ container
        //     width ÷ N — Compose's slideIntoContainer already picks a
        //     subtle distance) plus fade reads as a single coordinated
        //     motion rather than a hard cut, matching Settings/Files in
        //     Material You system apps.
        // RESUMED guard via safeNavigate + the colorScheme.background
        // modifier above (T333) still defend against rapid-tap white
        // flashes; the slightly longer enter spec (300ms vs 220ms) is
        // covered by the same guard.
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300, easing = EmphasizedDecelerate),
            ) + fadeIn(animationSpec = tween(300, easing = EmphasizedDecelerate))
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(200, easing = EmphasizedAccelerate),
            ) + fadeOut(animationSpec = tween(200, easing = EmphasizedAccelerate))
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300, easing = EmphasizedDecelerate),
            ) + fadeIn(animationSpec = tween(300, easing = EmphasizedDecelerate))
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(200, easing = EmphasizedAccelerate),
            ) + fadeOut(animationSpec = tween(200, easing = EmphasizedAccelerate))
        },
    ) {
        // [T-android-tablet-split] SESSION_LIST and CHAT both render the same
        // ChatSplitScaffold; they differ only in which session it opens with.
        //
        // Keeping BOTH routes (rather than collapsing to one) is deliberate:
        // `Routes.chat(id)` is navigated to from many places — deep links,
        // share handoff, Move-to, the widget, notifications — and every one of
        // them keeps working unchanged. On a phone the scaffold resolves to a
        // single pane, so those pushes look and behave exactly as before.
        composable(Routes.SESSION_LIST) {
            // momoding: blank until the launch dispatcher has chosen; it nearly always leaves for the
            // main chat, and upstream's list or its "add a provider" landing must not flash first
            val launchDecided by app.momoding.home.LaunchGate.decided.collectAsState()
            if (!launchDecided) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                return@composable
            }
            // momoding: upstream's list is never a page here. Whenever it is what's showing (a link that
            // didn't land, a Back that uncovered it), Momoding opens instead: the main chat, or the first run.
            val listContext = LocalContext.current
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(300) // a link being opened lands first
                if (navController.currentDestination?.route != Routes.SESSION_LIST) return@LaunchedEffect
                val home = if (app.momoding.onboarding.FirstRun.needed(listContext, providerRepository.instances.isNotEmpty())) app.momoding.onboarding.ROUTE_FIRST_RUN
                    else Routes.chat(app.momoding.home.MainChat.resolve(listContext, chatRepository))
                navController.navigate(home) { popUpTo(Routes.SESSION_LIST) { inclusive = false }; launchSingleTop = true }
            }
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        }

        composable(
            route = Routes.CHAT,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: return@composable
            // momoding: the Momoding of an app is never a page here (Back would leave it stranded): whatever
            // led to it (a notification, an approval, a link) opens it the app's way, and this stays the main chat
            val momodingContext = LocalContext.current
            val momodingApp = remember(sessionId) { app.momoding.apps.MoApps.ofSession(momodingContext, sessionId) }
            if (momodingApp?.hasApp == true) {
                LaunchedEffect(sessionId) {
                    app.momoding.apps.AppChat.openWithApp(momodingContext, momodingApp)
                    val main = app.momoding.home.MainChat.resolve(momodingContext, chatRepository)
                    navController.navigate(Routes.chat(main)) {
                        popUpTo(Routes.SESSION_LIST) { inclusive = false }
                        launchSingleTop = true
                    }
                }
                return@composable
            }
            // momoding: the main chat sits on top of upstream's session list; Back there leaves the
            // app (like Home) instead of uncovering a page Momoding has no use for. Registered here,
            // after the NavHost's own handler and before the chat's sheets and menus, which still
            // take Back first.
            // A Bot without an app is Momoding talking as that Bot (switching Bots keeps the app, as in Grok Bot), so Back is the same.
            val momodingActivity = LocalContext.current as? android.app.Activity
            androidx.activity.compose.BackHandler(
                enabled = navController.previousBackStackEntry?.destination?.route == Routes.SESSION_LIST,
            ) { momodingActivity?.moveTaskToBack(true) }
            // momoding: a Bot without an app is Momoding with its own name, face and colour
            val momodingAccent = momodingApp?.let { androidx.compose.ui.graphics.Color(app.momoding.apps.AppIcon.color(it)) }
            androidx.compose.runtime.CompositionLocalProvider(app.momoding.ui.LocalAccent provides momodingAccent) {
            MaterialTheme(colorScheme = momodingAccent?.let { MaterialTheme.colorScheme.copy(primary = it) } ?: MaterialTheme.colorScheme) {
            ChatSplitScaffoldRoute(
                initialSessionId = sessionId,
                navController = navController,
                chatRepository = chatRepository,
                providerRepository = providerRepository,
                memoryRepository = memoryRepository,
                skillRepository = skillRepository,
                mcpRepository = mcpRepository,
            )
            }
            }
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.safePopBackStack() },
                onProvidersClick = { navController.safeNavigate(Routes.PROVIDER_LIST) },
                onModelGroupsClick = { navController.safeNavigate(Routes.MODEL_GROUPS) },
                onRootfsClick = { navController.safeNavigate(Routes.STORAGE) },
                onBackupClick = { navController.safeNavigate(Routes.BACKUP) },
                onEnvVarsClick = { navController.safeNavigate(Routes.ENV_VARS) },
                onSkillsClick = { navController.safeNavigate(Routes.SKILLS) },
                onHandsClick = { navController.safeNavigate(app.momoding.ui.hands.ROUTE_HANDS) }, // momoding
                onAdvancedAccessClick = { navController.safeNavigate(Routes.SHIZUKU) }, // momoding
                onRoutinesClick = { navController.safeNavigate(Routes.SCHEDULED_TASKS) }, // momoding
                onRulesClick = { navController.safeNavigate(app.momoding.ui.guard.ROUTE_RULES) }, // momoding
                onComputerClick = { navController.safeNavigate(app.momoding.ui.computer.ROUTE_COMPUTER) }, // momoding
                onModelsClick = { navController.safeNavigate(app.momoding.ui.settings.ROUTE_MODELS) }, // momoding
                onTerminalClick = { navController.safeNavigate(Routes.terminal()) },
                onMemoryClick = { navController.safeNavigate(Routes.MEMORY) },
                onAgentToolsClick = { navController.safeNavigate(Routes.AGENT_TOOLS) },
                onMcpClick = { navController.safeNavigate(Routes.MCP) },
                onSoulClick = { navController.safeNavigate(Routes.SOUL) },
                onPermissionsClick = { navController.safeNavigate(Routes.PERMISSIONS) },
                onUsageClick = { navController.safeNavigate(Routes.USAGE_STATS) },
                onAppearanceClick = { navController.safeNavigate(Routes.APPEARANCE) },
                onBackgroundClick = { navController.safeNavigate(Routes.BACKGROUND) },
                onLogsClick = { navController.safeNavigate(Routes.LOGS) },
                onAboutClick = { navController.safeNavigate(Routes.ABOUT) },
                onMountedFoldersClick = { navController.safeNavigate(Routes.MOUNTED_FOLDERS) },
                onSharedFoldersClick = { navController.safeNavigate(Routes.SHARED_FOLDERS) },
            )
        }

        composable(Routes.BACKUP) { entry ->
            // Read once per entry and consumed, so a later visit from Settings
            // opens on Backup again.
            val initialTab = remember(entry) {
                navController.previousBackStackEntry?.savedStateHandle
                    ?.remove<Int>(Routes.BACKUP_INITIAL_TAB_KEY) ?: 0
            }
            com.openminis.app.ui.settings.backup.BackupAndRestoreScreen(
                initialTab = initialTab,
                onBack = { navController.safePopBackStack() },
                onManageDestinations = { navController.safeNavigate(Routes.BACKUP_DESTINATIONS) },
                onChooseRestoreServer = { navController.safeNavigate(Routes.RESTORE_SERVERS) },
                onOpenHistoryRecord = { id ->
                    navController.safeNavigate("${Routes.BACKUP_HISTORY_DETAIL}/$id")
                },
                onBrowseDestination = { name ->
                    navController.safeNavigate(
                        "${Routes.RESTORE_BROWSE}/" + android.net.Uri.encode(name),
                    )
                },
            )
        }

        composable(
            "${Routes.BACKUP_HISTORY_DETAIL}/{recordId}",
            arguments = listOf(navArgument("recordId") { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString("recordId").orEmpty()
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val history = remember { com.openminis.app.backup.BackupHistory.get(ctx) }
            val record = remember(id) { history.records().firstOrNull { it.id == id } }
            if (record == null) {
                // The record was removed (or pruned) while this screen was on
                // the stack; there is nothing to show, so leave rather than
                // render an empty shell.
                LaunchedEffect(Unit) { navController.safePopBackStack() }
            } else {
                // The screen needs a ViewModel for the delete-with-files path
                // (it talks to rclone); scoped to this entry so it dies with
                // the screen.
                val vm: com.openminis.app.ui.settings.backup.BackupViewModel =
                    androidx.lifecycle.viewmodel.compose.viewModel()
                com.openminis.app.ui.settings.backup.BackupHistoryDetailScreen(
                    record = record,
                    onBack = { navController.safePopBackStack() },
                    onRemove = {
                        history.remove(id)
                        navController.safePopBackStack()
                    },
                    // [T-android-backup-delete-files-feedback] Await the
                    // delete and hand the screen its outcome. This used to pop
                    // on the same frame it called the ViewModel — and since the
                    // ViewModel is scoped to THIS nav entry, popping cleared it
                    // and cancelled `viewModelScope` before the IO block ran.
                    // Nothing was deleted and nothing was said, which is the
                    // "button does nothing" the user reported. The screen now
                    // pops itself via onRemoved, once the record is really gone.
                    onRemoveWithFiles = { vm.removeHistoryRecordWithFiles(id) },
                    onRemoved = { navController.safePopBackStack() },
                    onOpenDestination = { name ->
                        navController.safeNavigate(
                            "${Routes.BACKUP_DESTINATION_BROWSE}/" +
                                android.net.Uri.encode(name),
                        )
                    },
                )
            }
        }

        composable(
            "${Routes.BACKUP_DESTINATION_BROWSE}/{remoteName}",
            arguments = listOf(navArgument("remoteName") { type = NavType.StringType }),
        ) { entry ->
            val name = entry.arguments?.getString("remoteName").orEmpty()
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val remote = remember(name) {
                com.openminis.app.backup.remote.RcloneRemoteStore(ctx).remote(name)
            }
            if (remote == null) {
                // The destination was removed since the record was written.
                LaunchedEffect(Unit) { navController.safePopBackStack() }
            } else {
                val vm: com.openminis.app.ui.settings.backup.BackupViewModel =
                    androidx.lifecycle.viewmodel.compose.viewModel()
                com.openminis.app.ui.settings.backup.BackupDestinationBrowseScreen(
                    remote = remote,
                    vm = vm,
                    onBack = { navController.safePopBackStack() },
                )
            }
        }

        // [T-android-restore-server-list] Reached from the restore tab's
        // "Choose from Server…" — always, configured or not. Picking a row
        // (or finishing an add) continues to that server's package browser.
        composable(Routes.RESTORE_SERVERS) {
            com.openminis.app.ui.settings.backup.RestoreServersScreen(
                onBack = { navController.safePopBackStack() },
                onPickServer = { name ->
                    navController.safeNavigate(
                        "${Routes.RESTORE_BROWSE}/" + android.net.Uri.encode(name),
                    )
                },
            )
        }

        composable(
            "${Routes.RESTORE_BROWSE}/{remoteName}",
            arguments = listOf(navArgument("remoteName") { type = NavType.StringType }),
        ) { entry ->
            val name = entry.arguments?.getString("remoteName").orEmpty()
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val remote = remember(name) {
                com.openminis.app.backup.remote.RcloneRemoteStore(ctx).remote(name)
            }
            if (remote == null) {
                LaunchedEffect(Unit) { navController.safePopBackStack() }
            } else {
                // Scoped to the BACKUP entry so the browser and the restore
                // screen share one ViewModel — the picked package has to be
                // visible to the screen that restores it.
                val parent = remember(entry) { navController.getBackStackEntry(Routes.BACKUP) }
                val vm: com.openminis.app.ui.settings.backup.BackupViewModel =
                    androidx.lifecycle.viewmodel.compose.viewModel(parent)
                com.openminis.app.ui.settings.backup.RestoreBrowseScreen(
                    remote = remote,
                    vm = vm,
                    onBack = { navController.safePopBackStack() },
                    // [T-android-restore-picked-lands-home] Pop to BACKUP, not
                    // one level up.
                    //
                    // This screen is reachable at two different depths:
                    // BACKUP → RESTORE_BROWSE when a destination is tapped on
                    // the restore tab, but BACKUP → RESTORE_SERVERS →
                    // RESTORE_BROWSE when the user came through "Choose from
                    // Server…". A single pop is right for the first and one
                    // short for the second, so after a multi-GB download and
                    // extract the user landed back on the server list — the
                    // step BEFORE the one they just completed — with no sign
                    // of the package they had waited for. It is on the Backup
                    // screen, one more pop away, that the opened package and
                    // its category checkboxes actually render.
                    //
                    // Popping to a named destination is depth-independent, so
                    // a future third entry point cannot reintroduce this.
                    onPicked = {
                        navController.safePopBackStack(
                            route = Routes.BACKUP,
                            inclusive = false,
                        )
                    },
                )
            }
        }

        composable(Routes.BACKUP_DESTINATIONS) {
            com.openminis.app.ui.settings.backup.RcloneDestinationsScreen(
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.SHARED_FOLDERS) {
            SharedFoldersScreen(
                onBack = { navController.safePopBackStack() },
                onFolderClick = { folderId ->
                    navController.safeNavigate(Routes.sharedFoldersDetail(folderId))
                },
            )
        }

        composable(
            route = Routes.SHARED_FOLDERS_DETAIL,
            arguments = listOf(navArgument("folderId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val folderId = backStackEntry.arguments?.getString("folderId") ?: return@composable
            val ctx = androidx.compose.ui.platform.LocalContext.current
            SharedFolderDetailScreen(
                folderId = folderId,
                onBack = { navController.safePopBackStack() },
                onBrowseFiles = {
                    val rootfs = RootfsManager.getInstance(ctx.applicationContext)
                    val hostPath = java.io.File(rootfs.rootfsDir, "var/minis/$folderId")
                    val label = when (folderId) {
                        "shared" -> ctx.getString(com.openminis.app.R.string.shared_folder_name_shared)
                        "skills" -> ctx.getString(com.openminis.app.R.string.shared_folder_name_skills)
                        "memory" -> ctx.getString(com.openminis.app.R.string.shared_folder_name_memory)
                        else -> folderId
                    }
                    FilePreviewHolder.fileBrowserViewModel = FileBrowserViewModel(
                        rootPath = hostPath,
                        rootLabel = label,
                        // Route reads through PRoot bind mounts so the host
                        // dirs that back /var/minis/{shared,skills,memory}
                        // resolve, matching how chat-files browse works.
                        linuxRootPath = "/var/minis/$folderId",
                        appContext = ctx.applicationContext,
                    )
                    navController.safeNavigate(Routes.FILE_BROWSER)
                },
            )
        }

        composable(Routes.MOUNTED_FOLDERS) {
            MountedFoldersScreen(
                store = mountedFoldersStore,
                onBack = { navController.safePopBackStack() },
                onMountClick = { mountId ->
                    navController.safeNavigate(Routes.mountedFoldersDetail(mountId))
                },
            )
        }

        composable(
            route = Routes.MOUNTED_FOLDERS_DETAIL,
            arguments = listOf(navArgument("mountId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val mountId = backStackEntry.arguments?.getString("mountId") ?: return@composable
            val context = androidx.compose.ui.platform.LocalContext.current
            MountDetailScreen(
                store = mountedFoldersStore,
                mountId = mountId,
                onBack = { navController.safePopBackStack() },
                onBrowseFiles = {
                    val entry = mountedFoldersStore.entries.value.firstOrNull { it.id == mountId }
                    val hostPath = entry?.resolvedHostPath
                    if (hostPath != null) {
                        FilePreviewHolder.fileBrowserViewModel = FileBrowserViewModel(
                            rootPath = java.io.File(hostPath),
                            rootLabel = entry.name,
                        )
                        navController.safeNavigate(Routes.FILE_BROWSER)
                    } else {
                        // resolvedHostPath null = SAF tree from a non-externalstorage
                        // provider (cloud / Drive). Picker normally rejects these at
                        // add time, so this is a defensive fallback.
                        android.widget.Toast.makeText(
                            context,
                            "Mount path unavailable",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
        }

        composable(Routes.PROVIDER_LIST) {
            ProviderListScreen(
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
                onAddProvider = { navController.safeNavigate(Routes.ADD_PROVIDER) },
                onProviderClick = { instanceId ->
                    navController.safeNavigate(Routes.providerDetail(instanceId))
                },
                onVoiceServiceClick = { instanceId ->
                    navController.safeNavigate(Routes.shadowVoiceDetail(instanceId))
                },
            )
        }

        composable(
            route = Routes.SHADOW_VOICE_DETAIL,
            arguments = listOf(navArgument("instanceId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val instanceId = backStackEntry.arguments?.getString("instanceId") ?: return@composable
            ShadowVoiceDetailScreen(
                instanceId = instanceId,
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.ADD_PROVIDER) {
            AddProviderScreen(
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
                onSaved = { navController.safePopBackStack() },
            )
        }

        composable(
            route = Routes.PROVIDER_DETAIL,
            arguments = listOf(navArgument("instanceId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val instanceId = backStackEntry.arguments?.getString("instanceId") ?: return@composable
            ProviderDetailScreen(
                instanceId = instanceId,
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
                onModelEntryClick = { entryId ->
                    navController.safeNavigate(Routes.modelEntryDetail(instanceId, entryId))
                },
                onAddCustomModel = {
                    navController.safeNavigate(Routes.addCustomModel(instanceId))
                },
                onVoiceServiceClick = { id ->
                    navController.safeNavigate(Routes.shadowVoiceDetail(id))
                },
            )
        }

        composable(Routes.MODEL_GROUPS) {
            ModelGroupsScreen(
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
                onGroupClick = { groupId ->
                    navController.safeNavigate(Routes.modelGroupDetail(groupId))
                },
                onAddAgentLoopModels = {
                    navController.safeNavigate(Routes.ADD_MODELS_TO_AGENT_LOOP)
                },
                onAddAgentLoopGroups = {
                    navController.safeNavigate(Routes.ADD_GROUPS_TO_AGENT_LOOP)
                },
            )
        }

        composable(
            route = Routes.MODEL_GROUP_DETAIL,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: return@composable
            ModelGroupDetailScreen(
                groupId = groupId,
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
                onAddModels = {
                    navController.safeNavigate(Routes.addModelsToGroup(groupId))
                },
            )
        }

        composable(
            route = Routes.ADD_MODELS_TO_GROUP,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: return@composable
            AddModelsToGroupScreen(
                groupId = groupId,
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
            )
        }

        // T185: full-screen picker for adding entries to the agent-loop
        // usable set (replaces the T182 ModalBottomSheet so the visual
        // matches AddModelsToGroupScreen — same shared
        // modelEntryPickerItems composable in ui/components/).
        composable(Routes.ADD_MODELS_TO_AGENT_LOOP) {
            AddAgentLoopModelsScreen(
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
            )
        }

        // T185: companion picker for adding model groups to the agent-loop
        // set. Simpler layout (no per-provider sectioning) but same
        // selection/confirm semantics as the entries picker.
        composable(Routes.ADD_GROUPS_TO_AGENT_LOOP) {
            AddAgentLoopGroupsScreen(
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
            )
        }

        // T182: AgentLoopModels is no longer a standalone screen. The
        // picker now lives as the last section inside ModelGroupsScreen
        // (mirrors iOS Views/Providers/ModelGroupsView.swift L77-79's
        // `AgentLoopModelsSection`). Routes.AGENT_LOOP_MODELS is left
        // declared for back-compat with any deep-link string we may
        // have shipped to early users; safePopBackStack lands them on
        // the prior screen if it ever fires.
        composable(Routes.AGENT_LOOP_MODELS) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                navController.safePopBackStack()
            }
        }

        composable(
            route = Routes.MODEL_ENTRY_DETAIL,
            arguments = listOf(
                navArgument("instanceId") { type = NavType.StringType },
                navArgument("entryId") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            // [T-android-model-entry-route-slash-crash] Decode back the
            // %2F-encoded composite ids so ModelEntryDetailScreen can match
            // entry.id == "<instanceId>/<modelId>" (which carries a literal '/')
            // against the repo. Mirrors the encode in Routes.modelEntryDetail.
            val instanceId = backStackEntry.arguments?.getString("instanceId")
                ?.let { android.net.Uri.decode(it) } ?: return@composable
            val entryId = backStackEntry.arguments?.getString("entryId")
                ?.let { android.net.Uri.decode(it) } ?: return@composable
            ModelEntryDetailScreen(
                instanceId = instanceId,
                entryId = entryId,
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(
            route = Routes.ADD_CUSTOM_MODEL,
            arguments = listOf(navArgument("instanceId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val instanceId = backStackEntry.arguments?.getString("instanceId") ?: return@composable
            AddCustomModelScreen(
                instanceId = instanceId,
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.STORAGE) {
            // [T-android-storage-usage-cache] Scoped to this entry: it survives a
            // trip to a session's detail page and back (no re-measure), and is
            // dropped when the user leaves Storage.
            val storageContext = androidx.compose.ui.platform.LocalContext.current
            val storageVm: com.openminis.app.ui.settings.StorageUsageViewModel =
                androidx.lifecycle.viewmodel.compose.viewModel(
                    factory = com.openminis.app.ui.settings.StorageUsageViewModel.factory(storageContext, chatRepository),
                )
            StorageManagementScreen(
                vm = storageVm,
                onBack = { navController.safePopBackStack() },
                onRootfsClick = { navController.safeNavigate(Routes.ROOTFS_MANAGEMENT) },
                onSessionClick = { sessionId ->
                    navController.safeNavigate(Routes.sessionStorageDetail(sessionId))
                },
            )
        }

        composable(
            route = Routes.SESSION_STORAGE_DETAIL,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: return@composable
            // [T-android-storage-usage-cache] The list's ViewModel, when Storage
            // is below us on the stack: this page's measurements update its row.
            val storageVm = remember(backStackEntry) {
                runCatching { navController.getBackStackEntry(Routes.STORAGE) }.getOrNull()
            }?.let { parent ->
                androidx.lifecycle.viewmodel.compose.viewModel<com.openminis.app.ui.settings.StorageUsageViewModel>(
                    viewModelStoreOwner = parent,
                    factory = com.openminis.app.ui.settings.StorageUsageViewModel.factory(
                        androidx.compose.ui.platform.LocalContext.current, chatRepository,
                    ),
                )
            }
            SessionStorageDetailScreen(
                sessionId = sessionId,
                chatDao = chatRepository.dao,
                onBack = { navController.safePopBackStack() },
                onMeasured = { id, minis, media -> storageVm?.onSessionMeasured(id, minis, media) },
                onBrowseFiles = { rootPath ->
                    // [T-android-copy-abs-path-fullpath] This browser is rooted at
                    // the per-session host dir (filesDir/minis-sessions/<sid>),
                    // whose immediate children (workspace/ attachments/ offloads/
                    // browser/) are exactly the PRoot /var/minis/* subdirs. The
                    // host listing already resolves correctly so we keep rootPath
                    // host-based (no linuxRootPath re-routing — that would redirect
                    // /var/minis to the global/empty placeholder dir). We only pass
                    // displayLinuxPrefix = "/var/minis" so "Copy Absolute Path"
                    // emits the agent-visible /var/minis/workspace/foo.py instead of
                    // the opaque /data/user/0/.../minis-sessions/<sid>/... host path.
                    FilePreviewHolder.fileBrowserViewModel = FileBrowserViewModel(
                        rootPath = java.io.File(rootPath),
                        rootLabel = "Session Files",
                        displayLinuxPrefix = "/var/minis",
                    )
                    navController.safeNavigate(Routes.FILE_BROWSER)
                },
            )
        }

        composable(Routes.ROOTFS_MANAGEMENT) {
            val context = androidx.compose.ui.platform.LocalContext.current
            RootfsManagementScreen(
                onBack = { navController.safePopBackStack() },
                onBrowseFiles = {
                    val rootfs = RootfsManager.getInstance(context.applicationContext)
                    FilePreviewHolder.fileBrowserViewModel = FileBrowserViewModel(
                        rootPath = rootfs.rootfsDir,
                        rootLabel = "/",
                    )
                    navController.safeNavigate(Routes.FILE_BROWSER)
                },
                // [T-android-mirror-manual-select] Without this callback the
                // mirror rows fall back to the declaration-site no-op default
                // and MirrorCategoryDetailScreen (manual mirror selection,
                // iOS MirrorCategoryDetailView parity) was unreachable.
                onMirrorCategoryClick = { category ->
                    navController.safeNavigate(Routes.mirrorCategoryDetail(category.key))
                },
            )
        }

        composable(
            route = Routes.MIRROR_CATEGORY_DETAIL,
            arguments = listOf(navArgument("categoryKey") { type = NavType.StringType }),
        ) { backStackEntry ->
            val categoryKey = backStackEntry.arguments?.getString("categoryKey") ?: return@composable
            val category = com.openminis.app.ui.sandbox.MirrorCatalog.categoryFromKey(categoryKey)
                ?: return@composable
            com.openminis.app.ui.sandbox.MirrorCategoryDetailScreen(
                category = category,
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.FILE_BROWSER) {
            val vm = FilePreviewHolder.fileBrowserViewModel ?: return@composable
            FileBrowserScreen(
                viewModel = vm,
                onBack = { navController.safePopBackStack() },
                onPreviewFile = { item ->
                    FilePreviewHolder.currentItem = item
                    navController.safeNavigate(Routes.FILE_PREVIEW)
                },
            )
        }

        // Browse Chat Files (iOS parity: open FileBrowser rooted at the full
        // Linux root, focused on /var/minis. Matches AIChatView.swift L490:
        //   FileBrowserView(rootPath: dataPath, initialPath: dataPath/var/minis,
        //                   rootLabel: "/")
        // so the user can navigate up out of /var/minis into the broader rootfs.
        composable(
            route = Routes.CHAT_FILES,
            arguments = listOf(
                navArgument("sessionId") { type = NavType.StringType },
                navArgument("path") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val context = androidx.compose.ui.platform.LocalContext.current
            val rootfs = RootfsManager.getInstance(context.applicationContext)
            val varMinis = java.io.File(rootfs.rootfsDir, "var/minis")
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: return@composable
            // [T-minis-folder-link] A tapped folder link opens at that folder.
            // The browser is rooted at the rootfs and lists through the PRoot
            // resolver, so the Linux path maps onto the rootfs layout directly;
            // the folder need not exist inside the rootfs tarball itself.
            val folderPath = backStackEntry.arguments?.getString("path")
                ?.trim('/')?.takeIf { it.isNotEmpty() }
            val vm = remember(rootfs.rootfsDir.absolutePath, varMinis.absolutePath, sessionId, folderPath) {
                FileBrowserViewModel(
                    rootPath = rootfs.rootfsDir,
                    initialPath = folderPath?.let { java.io.File(rootfs.rootfsDir, it) }
                        ?: varMinis.takeIf { it.exists() },
                    rootLabel = "/",
                    // T121: route directory listings through PRootKernel bind
                    // mounts so /var/minis/{skills,memory,shared} resolve to
                    // their backing host dirs (filesDir/minis-global/<subdir>).
                    // Without this the browser walks the rootfs tarball
                    // directly and shows the empty placeholder dirs that ship
                    // inside Alpine's var/minis/ — every subdir reads as
                    // "Empty folder" even though the agent has files there.
                    linuxRootPath = "/",
                    // T147: scope per-session subdirs (attachments / workspace
                    // / offloads / browser) to THIS chat's host dir even when
                    // another session was the last to boot a PRoot — that
                    // global bindMounts state is last-writer-wins and would
                    // otherwise hide the agent's generated files for the
                    // session the user is looking at.
                    sessionId = sessionId,
                    appContext = context.applicationContext,
                )
            }
            FileBrowserScreen(
                viewModel = vm,
                onBack = { navController.safePopBackStack() },
                onPreviewFile = { item ->
                    FilePreviewHolder.currentItem = item
                    navController.safeNavigate(Routes.FILE_PREVIEW)
                },
            )
        }

        // Rendered as a Dialog destination (not a `composable`) so the
        // underlying screen — typically ChatScreen — stays in the composition
        // while preview is open. With `composable()`, NavHost unmounts the
        // previous entry, which detaches the chat LazyColumn from layout;
        // when the user pops back, LazyListState re-anchors to (0, 0) and
        // the user loses their scroll position (plus a white-flash on the
        // first frame before the list remeasures). `dialog()` keeps the
        // back entry's composition alive — listState retains both
        // firstVisibleItemIndex/Offset and its layoutInfo cache, so the
        // chat paints its previous viewport on the first frame after pop.
        // `usePlatformDefaultWidth=false` lets the dialog fill the screen
        // edge-to-edge, matching the prior full-screen composable feel;
        // `decorFitsSystemWindows=false` lets FilePreviewScreen handle its
        // own insets exactly like before.
        dialog(
            route = Routes.FILE_PREVIEW,
            dialogProperties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            val item = FilePreviewHolder.currentItem ?: return@dialog
            FilePreviewScreen(
                item = item,
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.ENV_VARS) {
            if (envVarRepository != null) {
                EnvironmentVariablesScreen(
                    envVarRepository = envVarRepository,
                    onBack = { navController.safePopBackStack() },
                )
            }
        }

        composable(app.momoding.home.ROUTE_RECOVER) { // momoding: after repeated crashes
            val scope = rememberCoroutineScope()
            val activity = LocalContext.current as? android.app.Activity
            androidx.activity.compose.BackHandler { activity?.moveTaskToBack(true) }
            app.momoding.home.RecoverScreen(
                onBackToChat = { scope.launch { navController.navigate(Routes.chat(app.momoding.home.MainChat.resolve(context, chatRepository))) { popUpTo(app.momoding.home.ROUTE_RECOVER) { inclusive = true } } } },
                onFreshChat = { navController.navigate(Routes.chat(app.momoding.home.MainChat.fresh(context))) { popUpTo(app.momoding.home.ROUTE_RECOVER) { inclusive = true } } },
            )
        }
        composable(app.momoding.ui.settings.ROUTE_MODELS) { // momoding: which model thinks, which one sees
            app.momoding.ui.settings.ModelsScreen(
                onBack = { navController.safePopBackStack() },
                onOpenHands = { navController.safeNavigate(app.momoding.ui.hands.ROUTE_HANDS) },
                onOpenProviders = { navController.safeNavigate(Routes.PROVIDER_LIST) },
                onOpenUsage = { navController.safeNavigate(Routes.USAGE_STATS) },
                onOpenGroups = { navController.safeNavigate(Routes.MODEL_GROUPS) },
            )
        }
        composable(app.momoding.ui.computer.ROUTE_COMPUTER) { // momoding: its own computer (M14)
            app.momoding.ui.computer.ComputerScreen(
                advanced = listOf(
                    Triple(com.openminis.app.R.string.storage_title, Icons.Outlined.Storage) { navController.safeNavigate(Routes.STORAGE) },
                    Triple(com.openminis.app.R.string.mo_adv_terminal, Icons.Outlined.Terminal) { navController.safeNavigate(Routes.terminal()) },
                    Triple(com.openminis.app.R.string.shared_folders_title, Icons.Outlined.FolderShared) { navController.safeNavigate(Routes.SHARED_FOLDERS) },
                    Triple(com.openminis.app.R.string.settings_mount_external_folders, Icons.Outlined.Folder) { navController.safeNavigate(Routes.MOUNTED_FOLDERS) },
                    Triple(com.openminis.app.R.string.env_var_title, Icons.Outlined.Code) { navController.safeNavigate(Routes.ENV_VARS) },
                ),
                onBack = { navController.safePopBackStack() },
                onPreview = { f ->
                    FilePreviewHolder.currentItem = com.openminis.app.ui.sandbox.FileItem(f, f.name, false, false, f.length(), f.lastModified())
                    navController.safeNavigate(Routes.FILE_PREVIEW)
                },
            )
        }
        composable(app.momoding.ui.guard.ROUTE_RULES) { // momoding: remembered approvals
            app.momoding.ui.guard.RulesScreen(onBack = { navController.safePopBackStack() })
        }
        // Voice control has its own setup page and shares the Hands permission.
        composable(app.momoding.live.ROUTE_SKYDIVE) {
            app.momoding.live.SkydiveScreen(
                onBack = { navController.safePopBackStack() },
                onAccount = { id ->
                    navController.safeNavigate(id?.let { Routes.providerDetail(it) } ?: Routes.PROVIDER_LIST)
                },
            )
        }
        composable(app.momoding.ui.hands.ROUTE_HANDS) {
            app.momoding.ui.hands.HandsScreen(
                onBack = { navController.safePopBackStack() },
                onOpenProviders = { navController.safeNavigate(Routes.PROVIDER_LIST) },
            )
        }
        composable(Routes.SKILLS) {
            if (skillRepository != null) {
                SkillsManagementScreen(
                    skillRepository = skillRepository,
                    onBack = { navController.safePopBackStack() },
                    onSkillClick = { skillId -> navController.safeNavigate(Routes.skillDetail(skillId)) },
                    onMinisSkillsClick = { navController.safeNavigate(Routes.MINIS_SKILLS_BROWSER) },
                )
            }
        }

        composable(
            route = Routes.SKILL_DETAIL,
            arguments = listOf(navArgument("skillId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val skillId = backStackEntry.arguments?.getString("skillId") ?: return@composable
            if (skillRepository != null) {
                SkillDetailScreen(
                    skillId = skillId,
                    skillRepository = skillRepository,
                    onBack = { navController.safePopBackStack() },
                    onFileClick = { id, relativePath ->
                        navController.safeNavigate(Routes.skillFile(id, relativePath))
                    },
                )
            }
        }

        composable(
            route = Routes.SKILL_FILE,
            arguments = listOf(
                navArgument("skillId") { type = NavType.StringType },
                navArgument("relativePath") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val skillId = backStackEntry.arguments?.getString("skillId") ?: return@composable
            val rawPath = backStackEntry.arguments?.getString("relativePath") ?: "SKILL.md"
            val relativePath = java.net.URLDecoder.decode(rawPath, "UTF-8")
            if (skillRepository != null) {
                SkillFileViewerScreen(
                    skillId = skillId,
                    relativePath = relativePath,
                    skillRepository = skillRepository,
                    onBack = { navController.safePopBackStack() },
                )
            }
        }

        composable(Routes.MINIS_SKILLS_BROWSER) {
            if (skillRepository != null) {
                MinisSkillsBrowserScreen(
                    skillRepository = skillRepository,
                    onBack = { navController.safePopBackStack() },
                )
            }
        }

        composable(
            Routes.TERMINAL,
            arguments = listOf(
                androidx.navigation.navArgument("initCommand") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                androidx.navigation.navArgument("sessionId") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val context = androidx.compose.ui.platform.LocalContext.current
            val initCommand = backStackEntry.arguments?.getString("initCommand")
            val sessionId = backStackEntry.arguments?.getString("sessionId")
            val session = remember { TerminalSession(context.applicationContext) }
            TerminalScreen(
                terminalSession = session,
                onBack = { navController.safePopBackStack() },
                initCommand = initCommand,
                sessionId = sessionId,
            )
        }

        // momoding: Momoding's own files as they are — a folder, a file, their git history
        val openFile: (String) -> Unit = { p ->
            val host = app.momoding.ui.files.Sandbox.host(context, p)
            navController.safeNavigate(if (host.isDirectory) app.momoding.ui.files.folderRoute(p) else app.momoding.ui.files.docRoute(p))
        }
        val openHistory: (String, String?) -> Unit = { repo, p -> navController.safeNavigate(app.momoding.ui.files.historyRoute(repo, p)) }
        composable(app.momoding.ui.home.ROUTE_ASSISTANT) {
            val go: (String) -> () -> Unit = { r -> { navController.safeNavigate(r) } }
            app.momoding.ui.home.AssistantScreen(
                app.momoding.ui.home.HomeLinks(
                    settings = go(Routes.SETTINGS),
                    persona = go(app.momoding.ui.files.docRoute(app.momoding.memory.Memory.SANDBOX_DIR + "/SOUL.md")),
                    identity = go(Routes.SOUL),
                    models = go(app.momoding.ui.settings.ROUTE_MODELS),
                    screenModel = go(app.momoding.ui.hands.ROUTE_HANDS),
                    advanced = go(Routes.SHIZUKU),
                    hands = go(app.momoding.ui.hands.ROUTE_HANDS),
                    skydive = go(app.momoding.live.ROUTE_SKYDIVE),
                    otherPermissions = go(app.momoding.ui.home.ROUTE_OTHER_PERMISSIONS),
                    routines = go(Routes.SCHEDULED_TASKS),
                    memory = go(Routes.MEMORY),
                    history = go(app.momoding.ui.files.historyRoute(app.momoding.memory.Memory.SANDBOX_DIR, null)),
                    skills = go(app.momoding.ui.home.ROUTE_SKILLS_HOME),
                    computer = go(app.momoding.ui.computer.ROUTE_COMPUTER),
                ),
            ) { navController.safePopBackStack() }
        }
        composable(app.momoding.ui.home.ROUTE_SKILLS_HOME) {
            app.momoding.ui.home.SkillsHomeScreen(
                app.momoding.ui.home.SkillLinks(
                    folder = { p -> navController.safeNavigate(app.momoding.ui.files.folderRoute(p)) },
                    sites = { navController.safeNavigate(app.momoding.ui.home.ROUTE_SITES) },
                    packs = { navController.safeNavigate(Routes.SKILLS) },
                    mcp = { navController.safeNavigate(Routes.MCP) },
                    tools = { navController.safeNavigate(Routes.AGENT_TOOLS) },
                ),
            ) { navController.safePopBackStack() }
        }
        composable(app.momoding.ui.home.ROUTE_SITES) {
            app.momoding.ui.home.SitesScreen(onSite = { d -> navController.safeNavigate(app.momoding.ui.home.siteRoute(d)) }) { navController.safePopBackStack() }
        }
        composable(app.momoding.ui.home.ROUTE_SITE, arguments = listOf(navArgument("domain") { type = NavType.StringType })) { e ->
            app.momoding.ui.home.SiteScreen(e.arguments?.getString("domain").orEmpty()) { navController.safePopBackStack() }
        }
        composable(app.momoding.ui.home.ROUTE_OTHER_PERMISSIONS) {
            app.momoding.ui.home.OtherPermissionsScreen(onRules = { navController.safeNavigate(app.momoding.ui.guard.ROUTE_RULES) }, onAll = { navController.safeNavigate(Routes.PERMISSIONS) }) { navController.safePopBackStack() }
        }
        composable(Routes.MEMORY) {
            app.momoding.ui.files.FolderScreen(app.momoding.memory.Memory.SANDBOX_DIR, openFile, openHistory) { navController.safePopBackStack() }
        }
        composable(app.momoding.ui.files.ROUTE_FOLDER, arguments = listOf(navArgument("path") { type = NavType.StringType })) { e ->
            app.momoding.ui.files.FolderScreen(e.arguments?.getString("path").orEmpty(), openFile, openHistory) { navController.safePopBackStack() }
        }
        composable(app.momoding.ui.files.ROUTE_DOC, arguments = listOf(navArgument("path") { type = NavType.StringType })) { e ->
            app.momoding.ui.files.DocScreen(e.arguments?.getString("path").orEmpty(), openHistory) { navController.safePopBackStack() }
        }
        composable(
            app.momoding.ui.files.ROUTE_HISTORY,
            arguments = listOf(navArgument("repo") { type = NavType.StringType }, navArgument("path") { type = NavType.StringType; defaultValue = "" }),
        ) { e ->
            val repo = e.arguments?.getString("repo").orEmpty()
            app.momoding.ui.files.HistoryScreen(repo, e.arguments?.getString("path")?.ifEmpty { null },
                onCommit = { sha -> navController.safeNavigate(app.momoding.ui.files.commitRoute(repo, sha)) }) { navController.safePopBackStack() }
        }
        composable(
            app.momoding.ui.files.ROUTE_COMMIT,
            arguments = listOf(navArgument("repo") { type = NavType.StringType }, navArgument("sha") { type = NavType.StringType }),
        ) { e ->
            app.momoding.ui.files.CommitScreen(e.arguments?.getString("repo").orEmpty(), e.arguments?.getString("sha").orEmpty()) { navController.safePopBackStack() }
        }

        // [T-mcp-integration-android] MCP Integrations management screen.
        composable(Routes.MCP) {
            if (mcpRepository != null) {
                com.openminis.app.ui.settings.MCPIntegrationsScreen(
                    mcpRepository = mcpRepository,
                    onBack = { navController.safePopBackStack() },
                    envVarRepository = envVarRepository,
                )
            }
        }

        // [T-soul-md] SOUL.md editor.
        composable(Routes.SOUL) {
            com.openminis.app.ui.settings.SoulSettingsScreen(
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.PERMISSIONS) {
            OffloadPermissionScreen(
                onBack = { navController.safePopBackStack() },
                // [T-android-privileged-backend] Single Shizuku-protocol screen
                // handles both Shizuku and AXManager managers; the old
                // multi-backend screen was retired in favour of a single
                // surface (the two managers share one binder slot, so a
                // multi-backend abstraction was misleading).
                onOpenPrivilegedBackend = { navController.safeNavigate(Routes.SHIZUKU) },
            )
        }

        composable(Routes.SHIZUKU) {
            app.momoding.ui.phone.PhoneShellScreen(onBack = { navController.safePopBackStack() })
        }

        composable(Routes.SYSTEM_PERMISSIONS) {
            SystemPermissionsScreen(
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.USAGE_STATS) {
            UsageStatsScreen(
                chatDao = chatRepository.dao,
                providerConfig = providerRepository.config.value,
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.APPEARANCE) {
            AppearanceScreen(
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.BACKGROUND) {
            BackgroundSettingsScreen(
                onBack = { navController.safePopBackStack() },
            )
        }

        // `minis://settings/agents` is a published deep link: it opens the tools page.
        composable(Routes.AGENTS) {
            com.openminis.app.ui.settings.AgentToolsSettingsScreen(
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.AGENT_TOOLS) {
            com.openminis.app.ui.settings.AgentToolsSettingsScreen(
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.safePopBackStack() })
        }

        composable(Routes.LOGS) {
            LogManagementScreen(
                onBack = { navController.safePopBackStack() },
                onLogFileClick = { fileName ->
                    navController.safeNavigate(Routes.logDetail(fileName))
                },
            )
        }

        composable(
            route = Routes.LOG_DETAIL,
            arguments = listOf(navArgument("fileName") { type = NavType.StringType }),
        ) { backStackEntry ->
            val fileName = backStackEntry.arguments?.getString("fileName") ?: return@composable
            LogDetailScreen(
                fileName = fileName,
                onBack = { navController.safePopBackStack() },
            )
        }

        composable(app.momoding.onboarding.ROUTE_FIRST_RUN_PREVIEW) { // momoding: walkthrough of the first run
            app.momoding.onboarding.FirstRunScreen(
                providerRepository = providerRepository,
                onAddProvider = { navController.safeNavigate(Routes.ADD_PROVIDER) },
                onPickModels = {},
                onDone = { navController.safePopBackStack() },
                preview = true,
            )
        }
        // momoding: first run (connect a model → meet → notifications), then the main chat
        composable(app.momoding.onboarding.ROUTE_FIRST_RUN) {
            val firstRunScope = androidx.compose.runtime.rememberCoroutineScope()
            app.momoding.onboarding.FirstRunScreen(
                providerRepository = providerRepository,
                onAddProvider = { navController.safeNavigate(Routes.ADD_PROVIDER) },
                onPickModels = { navController.safeNavigate(Routes.ONBOARDING_MODELS) },
                onDone = {
                    firstRunScope.launch {
                        val id = app.momoding.home.MainChat.resolve(context, chatRepository)
                        navController.navigate(Routes.chat(id)) {
                            popUpTo(app.momoding.onboarding.ROUTE_FIRST_RUN) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable(Routes.ONBOARDING_MODELS) {
            OnboardingModelSelectionScreen(
                providerRepository = providerRepository,
                onBack = { navController.safePopBackStack() },
                onAddCustomModel = { instanceId ->
                    navController.safeNavigate(Routes.addCustomModel(instanceId))
                },
            )
        }

        // [T-android-scheduled-tasks-design] Scheduled tasks list + editor.
        composable(Routes.SCHEDULED_TASKS) {
            com.openminis.app.ui.scheduled.ScheduledTasksScreen(
                onBack = { navController.safePopBackStack() },
                onEditTask = { taskId ->
                    navController.safeNavigate(Routes.scheduledTaskEdit(taskId))
                },
                onViewRuns = { taskId ->
                    navController.safeNavigate(Routes.scheduledTaskRuns(taskId))
                },
                onOpenSession = { sessionId ->
                    navController.safeNavigate(Routes.chat(sessionId))
                },
            )
        }
        // [T-android-scheduled-tasks-run-records] per-task run records.
        composable(
            route = Routes.SCHEDULED_TASK_RUNS,
            arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getString("taskId") ?: return@composable
            com.openminis.app.ui.scheduled.ScheduledTaskRunsScreen(
                taskId = taskId,
                onBack = { navController.safePopBackStack() },
                onOpenSession = { sessionId ->
                    navController.safeNavigate(Routes.chat(sessionId))
                },
            )
        }
        composable(
            route = Routes.SCHEDULED_TASK_EDIT,
            arguments = listOf(
                navArgument("taskId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getString("taskId")
            com.openminis.app.ui.scheduled.ScheduledTaskEditScreen(
                taskId = taskId,
                onBack = { navController.safePopBackStack() },
                onOpenSession = { sessionId ->
                    navController.safeNavigate(Routes.chat(sessionId))
                },
            )
        }
    }
}
