package app.momoding.live

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.openminis.app.auth.OpenAIOAuthManager
import com.openminis.app.data.model.ProviderCredential
import com.openminis.app.data.model.ProviderType
import com.openminis.app.accessibility.RestrictedSettingsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import app.momoding.hands.Hands
import app.momoding.hands.HandsSetup
import app.momoding.ui.Tones
import app.momoding.ui.files.resumes
import com.openminis.app.MinisApp
import com.openminis.app.accessibility.MinisAccessibilityService
import com.openminis.app.ui.components.MinisButton
import com.openminis.app.ui.settings.SettingsScaffold
import com.openminis.app.ui.settings.SettingsSwitchRow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.openminis.app.R
import com.openminis.app.data.model.ProviderInstance
import com.openminis.app.ui.settings.SettingsRow
import com.openminis.app.ui.settings.SettingsSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val ROUTE_SKYDIVE = "momoding/skydive"

/** A static voice illustration. It never implies the microphone is recording. */
@Composable
private fun SkydiveMark() {
    val green = Tones.actionText
    Box(Modifier.fillMaxWidth().height(132.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.widthIn(max = 296.dp).fillMaxWidth().fillMaxHeight()) {
            drawCircle(Brush.radialGradient(listOf(green.copy(alpha = .16f), green.copy(alpha = 0f)),
                center, size.height / 2), radius = size.height / 2)
            val bars = listOf(6, 20, 12, 28, 54, 36, 18, 32, 15, 6)
            val gap = size.width / 6
            for (side in listOf(-1, 1)) {
                bars.forEachIndexed { index, height ->
                    val x = center.x + side * (gap + index * (center.x - gap - 4.dp.toPx()) / bars.lastIndex)
                    val radius = height.dp.toPx() / 2
                    drawLine(green.copy(alpha = .48f - index * .042f),
                        Offset(x, center.y - radius), Offset(x, center.y + radius),
                        strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
        Image(painterResource(R.drawable.skydive_cursor), null, Modifier.size(76.dp))
    }
}

@Composable
internal fun SkydiveScreen(onBack: () -> Unit, onAccount: (String?) -> Unit) {
    SettingsScaffold(title = "Skydive", centerTitle = true, onBack = onBack) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkydiveMark()
            Text(stringResource(R.string.mo_live_summary), style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
        if (android.os.Build.VERSION.SDK_INT >= 34) Setup(onAccount)
        else SettingsSection {
            SettingsRow(stringResource(R.string.mo_live_device), stringResource(R.string.mo_live_android),
                Icons.Outlined.PhoneAndroid, showDivider = false)
        }
        Spacer(Modifier.height(28.dp))
    }
}

internal enum class SetupStep { CHECK, UNSUPPORTED, SIGN_IN, CONTROLS, ENABLE, START, BUSY, STOP }

internal fun setupStep(video: Boolean?, signedIn: Boolean, connected: Boolean, enabled: Boolean,
                       busy: Boolean, running: Boolean): SetupStep = when {
    running -> SetupStep.STOP
    busy -> SetupStep.BUSY
    video == null -> SetupStep.CHECK
    !video -> SetupStep.UNSUPPORTED
    !signedIn -> SetupStep.SIGN_IN
    !connected -> SetupStep.CONTROLS
    !enabled -> SetupStep.ENABLE
    else -> SetupStep.START
}

@RequiresApi(34)
@Composable
private fun Setup(onAccount: (String?) -> Unit) {
    val context = LocalContext.current
    val tick = resumes()
    val repo = (context.applicationContext as MinisApp).providerRepositoryOrNull
    val config = repo?.config?.collectAsState()?.value
    val accounts = remember(tick, config) { config?.instances.orEmpty().filter { it.liveAccount(context) } }
    val enabled by remember(context) { Hands.enabledFlow(context) }.collectAsState(initial = Hands.enabled(context))
    val busy by Hands.active.collectAsState()
    val connected by MinisAccessibilityService.connected.collectAsState()
    val supported by produceState<Boolean?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching { SkydivePeer.supportsVideo(context.applicationContext) }.getOrDefault(false)
        }
    }
    val status by LiveService.status.collectAsState()
    var testPicker by remember { mutableStateOf(false) }
    fun testConnection(id: String) {
        testPicker = false
        LiveService.status.value = null
        runCatching {
            context.startService(Intent(context, LiveService::class.java).setAction(LiveService.CHECK)
                .putExtra("account", id))
        }.onFailure { LiveService.status.value = context.getString(R.string.mo_live_failure) }
    }
    val step = setupStep(supported, accounts.isNotEmpty(), connected, enabled, busy, LiveService.active != null)
    var waiting by remember { mutableStateOf(false) }
    LaunchedEffect(step, tick) {
        waiting = false
        if (step == SetupStep.CONTROLS) {
            val services = android.provider.Settings.Secure.getString(context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            if (services.split(':').any { it.equals(MinisAccessibilityService.SERVICE_ID, true) }) {
                waiting = true
                delay(5_000)
                waiting = false
            }
        }
    }

    val scope = rememberCoroutineScope()
    var signingIn by remember { mutableStateOf(false) }
    val signIn: () -> Unit = {
        if (repo != null && !signingIn) {
            signingIn = true
            LiveService.status.value = null
            scope.launch {
                val id = java.util.UUID.randomUUID().toString()
                try {
                    val auth = OpenAIOAuthManager(context, id)
                    val token = withTimeoutOrNull(180_000) { auth.performLogin(context, selectAccount = true) }
                    if (token == null) {
                        LiveService.status.value = context.getString(R.string.mo_live_signin_failed)
                    } else {
                        val labels = repo.config.value.instances.map { it.label }
                        val name = generateSequence(1) { it + 1 }.map { if (it == 1) "ChatGPT" else "ChatGPT $it" }
                            .first { it !in labels }
                        repo.saveApiKey(id, token)
                        repo.addInstance(ProviderInstance(id, name, ProviderType.openAI, ProviderCredential.oauth))
                        repo.triggerAsyncModelReconcile(id)
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    LiveService.status.value = context.getString(R.string.mo_live_signin_failed)
                } finally { signingIn = false }
            }
        }
    }
    val help = when {
        signingIn -> R.string.mo_live_signing_in
        waiting -> R.string.mo_live_waiting
        else -> when (step) {
            SetupStep.CHECK -> R.string.mo_live_checking
            SetupStep.UNSUPPORTED -> R.string.mo_live_encoder
            SetupStep.SIGN_IN -> R.string.mo_live_login
            SetupStep.CONTROLS -> R.string.mo_hands_need_a11y_fix
            SetupStep.ENABLE -> R.string.mo_live_enable
            SetupStep.START -> R.string.mo_live_example
            SetupStep.BUSY -> R.string.mo_live_unavailable
            SetupStep.STOP -> R.string.mo_live_stop
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val ready = step == SetupStep.START
        val running = step == SetupStep.STOP
        val result = status?.takeIf { ready || running || step == SetupStep.SIGN_IN }
        if (result == null && !running) {
            Text(stringResource(help), Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center)
        }
        if (result != null) {
            val verified = result == stringResource(R.string.mo_live_verified)
            val tone = if (running || verified) Tones.actionText else MaterialTheme.colorScheme.error
            Row(Modifier.fillMaxWidth().background(tone.copy(alpha = .08f), RoundedCornerShape(16.dp))
                .padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (running && result == stringResource(R.string.mo_live_connecting)) CircularProgressIndicator(Modifier.size(18.dp), color = tone, strokeWidth = 2.dp)
                else Icon(if (verified || running) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                    null, Modifier.size(20.dp), tint = tone)
                Text(result, style = MaterialTheme.typography.bodyMedium, color = tone)
            }
        }
        val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        when {
            signingIn || waiting || step == SetupStep.CHECK -> LinearProgressIndicator(Modifier.fillMaxWidth())
            step == SetupStep.SIGN_IN -> MinisButton(onClick = signIn, enabled = repo != null, modifier = button) {
                Text(stringResource(R.string.mo_live_sign_in))
            }
            step == SetupStep.CONTROLS -> {
                MinisButton(onClick = { HandsSetup.openAccessibility(context) }, modifier = button) {
                    Text(stringResource(R.string.mo_live_controls))
                }
                if (RestrictedSettingsManager.isRestricted(context)) {
                    TextButton(onClick = { HandsSetup.openAppDetails(context) }) {
                        Text(stringResource(R.string.mo_live_restricted))
                    }
                }
            }
            step == SetupStep.ENABLE -> MinisButton(onClick = { Hands.setEnabled(context, true) }, modifier = button) {
                Text(stringResource(R.string.mo_hands_switch))
            }
            step == SetupStep.START -> StartButton(accounts, signIn)
            step == SetupStep.STOP -> MinisButton(onClick = { LiveService.stop() }, modifier = button,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                Text(stringResource(R.string.mo_live_end))
            }
        }
        if (ready || step == SetupStep.SIGN_IN) {
            Text(stringResource(if (ready) R.string.mo_live_permissions else R.string.mo_live_note),
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (!busy && !signingIn && accounts.isNotEmpty() && supported == true) {
        SettingsSection {
            val canTest = step == SetupStep.START
            SettingsRow("ChatGPT", accounts.joinToString { it.label }, logo = R.drawable.mo_logo_openai,
                onClick = { onAccount(accounts.singleOrNull()?.id) }, showDivider = enabled)
            if (enabled) SettingsSwitchRow(stringResource(R.string.mo_hands_switch), checked = enabled,
                onCheckedChange = { Hands.setEnabled(context, it) }, icon = Icons.Outlined.TouchApp, showDivider = canTest)
            if (canTest) SettingsRow(stringResource(R.string.mo_live_check), stringResource(R.string.mo_live_check_hint),
                icon = Icons.Outlined.NetworkCheck, showDivider = false, onClick = {
                    if (accounts.size == 1) testConnection(accounts.single().id) else testPicker = true
                })
        }
        if (testPicker && step == SetupStep.START) {
            AlertDialog(onDismissRequest = { testPicker = false }, title = { Text(stringResource(R.string.mo_live_check)) },
                text = {
                    Column {
                        accounts.forEach { account ->
                            TextButton(onClick = { testConnection(account.id) }) { Text(account.label) }
                        }
                    }
                }, confirmButton = {
                    TextButton(onClick = { testPicker = false }) { Text(stringResource(android.R.string.cancel)) }
                })
        }
    }
}

/** Capture grants live only in the result callback and the private foreground service. */
@RequiresApi(34)
@Composable
private fun StartButton(accounts: List<ProviderInstance>, signIn: () -> Unit) {
    val context = LocalContext.current
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val capture = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val id = selected
        selected = null
        if (id != null && result.resultCode == Activity.RESULT_OK && result.data != null &&
            accounts.any { it.id == id } && MinisAccessibilityService.connected.value && Hands.enabled(context) && !Hands.active.value) {
            runCatching {
                context.startForegroundService(Intent(context, LiveService::class.java)
                    .putExtra("account", id).putExtra("projection", result.data))
            }.onFailure { LiveService.status.value = context.getString(R.string.mo_live_capture) }
        }
    }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && selected != null) {
            runCatching {
                val projection = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                capture.launch(projection.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()))
            }.onFailure {
                selected = null
                LiveService.status.value = context.getString(R.string.mo_live_capture)
            }
        } else {
            selected = null
            LiveService.status.value = context.getString(R.string.mo_live_mic)
        }
    }
    MinisButton(onClick = { confirming = true }, enabled = selected == null,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
        Icon(Icons.Outlined.GraphicEq, null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.mo_live_start))
    }
    if (confirming) {
        AlertDialog(onDismissRequest = { confirming = false }, icon = { Image(painterResource(R.drawable.skydive_cursor), null, Modifier.size(40.dp)) },
            title = { Text(stringResource(R.string.mo_live_start)) },
            text = { Text(stringResource(R.string.mo_live_consent)) },
            confirmButton = {
                androidx.compose.foundation.layout.Column {
                    if (accounts.size > 1) TextButton(onClick = { confirming = false; signIn() }) {
                        Text(stringResource(R.string.mo_live_add_account))
                    }
                    accounts.forEach { account ->
                        TextButton(onClick = {
                            confirming = false
                            selected = account.id
                            LiveService.status.value = null
                            mic.launch(Manifest.permission.RECORD_AUDIO)
                        }) { Text(if (accounts.size == 1) stringResource(R.string.mo_live_continue)
                            else stringResource(R.string.mo_live_use, account.label)) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text(stringResource(android.R.string.cancel)) } })
    }
}
