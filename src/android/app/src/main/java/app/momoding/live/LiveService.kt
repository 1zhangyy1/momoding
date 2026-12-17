// Adapted from fundotinc/joyride 690d633 (MIT, see assets/skydive/LICENSE.txt).
package app.momoding.live

import android.accessibilityservice.AccessibilityService
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.*
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.annotation.RequiresApi
import app.momoding.guard.TapWords
import app.momoding.hands.Hands
import app.momoding.hands.ScreenWords
import com.openminis.app.MinisApp
import com.openminis.app.R
import com.openminis.app.accessibility.MinisAccessibilityService
import com.openminis.app.auth.OpenAIOAuthManager
import com.openminis.app.data.model.ProviderCredential
import com.openminis.app.data.model.ProviderInstance
import com.openminis.app.data.model.ProviderType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

internal fun ProviderInstance.liveAccount(context: Context): Boolean {
    if (!isEnabled || providerType != ProviderType.openAI || credentialType != ProviderCredential.oauth ||
        !customBaseURL.isNullOrBlank()) return false
    val auth = OpenAIOAuthManager(context, id)
    return auth.loadManualBearerToken().isNullOrEmpty() && auth.isAuthenticated()
}

class LiveService : Service() {
    companion object {
        internal const val CHECK = "app.momoding.live.CHECK"
        @Volatile internal var active: LiveService? = null
            private set
        internal val status = MutableStateFlow<String?>(null)
        fun stop() {
            val service = active ?: return
            if (Looper.myLooper() == Looper.getMainLooper()) service.end()
            else service.main.post { service.end() }
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private val timing by lazy { JSONObject(assets.open("skydive/timing.json").bufferedReader().use { it.readText() }) }
    private val transport get() = timing.getJSONObject("transport")
    val handshake get() = transport.getInt("skydiveHandshakeMs")
    private val deadline = Runnable { end(getString(R.string.mo_live_timeout)) }
    private val locked = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = end()
    }
    private lateinit var ax: MinisAccessibilityService
    private lateinit var account: String
    private val screen = Rect()
    private var controls: LiveOverlay? = null
    private var gesture: SkydiveGesture? = null
    private var peer: SkydivePeer? = null
    private var target: LiveTarget? = null
    private var serial = 0L
    private var w = 0
    private var h = 0
    @Volatile var generation = -1L
        private set

    override fun onBind(intent: Intent?) = null

    /** Signaling runs on IO. Do not pass credentials through intents, JS or diagnostics. */
    internal fun access(refresh: Boolean): String = runBlocking {
        val repo = (application as MinisApp).providerRepositoryOrNull
        val instance = repo?.config?.value?.instances?.firstOrNull { it.id == account }
        check(active === this@LiveService && instance?.liveAccount(this@LiveService) == true)
        val auth = OpenAIOAuthManager(this@LiveService, account)
        if (refresh && !auth.refreshToken()) throw LoginRequired()
        auth.validAccessToken() ?: throw LoginRequired()
    }

    @RequiresApi(34)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") { end(); stopSelf(); return START_NOT_STICKY }
        if (active != null) return START_NOT_STICKY
        val checking = intent?.action == CHECK
        val projection = if (checking) null else intent?.getParcelableExtra("projection", Intent::class.java)
        val id = intent?.getStringExtra("account")
        val access = MinisAccessibilityService.getInstance()
        if (access == null || (!checking && projection == null) || id == null || !Hands.enabled(this) || !Hands.claim()) {
            status.value = getString(R.string.mo_live_unavailable)
            stopSelf()
            return START_NOT_STICKY
        }
        active = this
        ax = access
        account = id
        try {
            if (!checking) {
                val manager = getSystemService(NotificationManager::class.java)!!
                manager.createNotificationChannel(NotificationChannel("momoding.live","Skydive",NotificationManager.IMPORTANCE_LOW))
                val stop = PendingIntent.getService(this, 0, Intent(this, javaClass).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
                val note = Notification.Builder(this,"momoding.live").setSmallIcon(R.drawable.ic_notification_completed)
                    .setContentTitle("Skydive").setContentText(getString(R.string.mo_live_stop))
                    .setContentIntent(stop).setOngoing(true).build()
                startForeground(7437, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            }
            registerReceiver(locked, IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED)
            screen.set(ax.getSystemService(WindowManager::class.java)!!.maximumWindowMetrics.bounds)
            if (!checking) {
                controls = LiveOverlay(ax, timing.getJSONObject("overlay").getLong("announcementMs")) { end() }
                controls!!.show()
                check(ax.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME))
                gesture = SkydiveGesture(ax, screen, controls!!, timing.getJSONObject("input").getLong("skydiveHoldMs"))
            }
            status.value = getString(R.string.mo_live_connecting)
            peer = SkydivePeer(this, projection, captureSize()).also { it.start() }
            main.postDelayed(deadline, handshake.toLong())
            main.postDelayed({ end() }, transport.getLong("skydiveCallMs"))
        } catch (_: Exception) { end(getString(R.string.mo_live_failure)) }
        return START_NOT_STICKY
    }

    internal fun connected() {
        if (active !== this) return
        main.removeCallbacks(deadline)
        controls?.connected()
        status.value = getString(R.string.mo_live_listening)
        android.util.Log.i("MomodingLive", "Capture started")
        observe()
    }

    private fun captureSize() = SkydiveVideo.captureSize(screen.width(), screen.height())

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (active === this) observe()
    }

    internal fun onWindowEvent(event: AccessibilityEvent) {
        if (event.eventType == AccessibilityEvent.TYPE_TOUCH_INTERACTION_START) interruptInput()
        observe()
    }

    internal fun observe() {
        if (active !== this) return
        if (!Hands.enabled(this) || ax !== MinisAccessibilityService.getInstance()) return end()
        if (controls == null) return
        val bounds = ax.getSystemService(WindowManager::class.java)!!.maximumWindowMetrics.bounds
        val resized = bounds != screen
        val next = runCatching { LiveTarget.current(ax) }.getOrNull()
        if (!resized && target == next) return
        if (resized) {
            screen.set(bounds)
            peer?.resize(captureSize())
        }
        controls?.targetChanged(next != null)
        android.util.Log.i("MomodingLive", "Target available=" + (next != null))
        target = next
        interruptInput()
    }

    private fun interruptInput() {
        generation = if (target == null) -1 else ++serial
        w = 0
        h = 0
        gesture?.cancel()
        peer?.interrupt()
    }

    internal fun frame(epoch: Long, width: Int, height: Int): Boolean {
        if (active !== this || epoch != generation || epoch < 0) return false
        if ((width > height) != (screen.width() > screen.height())) return false
        if (w != 0 && (w != width || h != height)) {
            end(getString(R.string.mo_live_resize))
            return false
        }
        if (w == 0) android.util.Log.i("MomodingLive", "First picture ${width}x$height")
        w = width
        h = height
        return true
    }

    internal fun dispatch(method: String, p: JSONObject, reply: (Boolean) -> Unit) {
        val done: (Boolean) -> Unit = { ok ->
            android.util.Log.i("MomodingLive", "Action $method accepted=$ok")
            reply(ok)
        }
        if (active !== this || controls == null) return done(false)
        if (method == "drag" && p.optString("phase") == "cancel") {
            gesture?.cancel(p.optLong("gesture_id", -1))
            return done(true)
        }
        observe()
        val window = target ?: return done(false)
        if (p.optLong("input_window", -1) != generation || w == 0) return done(false)
        if (method == "press_key" || method == "type_text") controls?.dismissGreeting()
        try {
            when (method) {
                "skydive_label" -> done(controls?.announce(p.getString("text")) == true)
                "skydive_ink" -> done(controls?.draw(p, w, h) == true)
                "type_text" -> done(window.edit(p, p.getString("text")))
                "press_key" -> done(when (p.getString("key").lowercase()) {
                    "back","esc","escape","browser_back","browserback","alt+left" ->
                        ax.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                    "spotlight" -> {
                        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        val launcher = packageManager.resolveActivity(home, 0)?.activityInfo?.packageName ?: return done(false)
                        ax.startActivity(Intent(Intent.ACTION_ALL_APPS).setPackage(launcher).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        true
                    }
                    else -> window.edit(p, null)
                })
                "click", "drag", "skydive_cursor" -> {
                    val phase = p.optString("phase")
                    if (method == "click" || method == "drag" && (phase.isEmpty() || phase == "down")) {
                        val swipe = phase.isEmpty() && method == "drag"
                        val x = p.getInt(if (swipe) "from_x" else "x") * screen.width() / w
                        val y = p.getInt(if (swipe) "from_y" else "y") * screen.height() / h
                        if (!window.bounds.contains(x, y)) return done(false)
                        val label = ScreenWords.at(ax, x, y).orEmpty()
                        if (TapWords.classify(label) != null || TapWords.looksSecret(label)) {
                            end(getString(R.string.mo_live_handoff))
                            return done(false)
                        }
                    }
                    gesture?.apply(method, p, w, h, done) ?: done(false)
                }
                else -> done(false)
            }
        } catch (_: Exception) { done(false) }
    }

    internal fun end(reason: String? = null) {
        if (active !== this) return
        active = null
        generation = -1
        target = null
        main.removeCallbacksAndMessages(null)
        runCatching { unregisterReceiver(locked) }
        runCatching { gesture?.cancel() }
        peer?.close()
        peer = null
        runCatching { controls?.close() }
        controls = null
        status.value = reason
        Hands.setActive(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        if (reason != null) Toast.makeText(this, reason, Toast.LENGTH_LONG).show()
    }
    override fun onDestroy() { end(); super.onDestroy() }
}
