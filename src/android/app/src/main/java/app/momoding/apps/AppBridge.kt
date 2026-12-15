package app.momoding.apps

import app.momoding.home.MainChat
import com.openminis.app.MinisApp

import android.content.Context
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import app.momoding.guard.GateOutcome
import app.momoding.guard.RiskGate
import app.momoding.task.TaskGuard
import com.openminis.app.data.model.LLMMessage
import com.openminis.app.logging.AppLogger
import com.openminis.app.provider.ProviderFactory
import com.openminis.app.sandbox.NativeOffloadRequest
import com.openminis.app.sandbox.NativeOffloadServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.Locale

/**
 * `window.momoding`: what an app can do beyond its page. Few calls, each wide, so the Bot builds
 * with what it already knows (Fibona hands its agent the whole SDK; an app gets the agent's own
 * phone commands, through the same approvals as everywhere in Momoding):
 *
 *     momoding.run("android-calendar list --next 2")   a phone command, as the agent runs them
 *     momoding.ask(prompt, {system, json})             the person's model, as a function
 *     momoding.http(url, {method, headers, body})      the web: public addresses, no CORS; {{NAME}} borrows a key (AppKeys)
 *     momoding.keys() / momoding.key(name, {site, why}) the keys it may borrow; asking the person for one
 *     momoding.store.get/set/remove/all                what the app keeps; its Bot can read it
 *     momoding.chat(text)                              the app's own Momoding, to change it
 *
 * One bridge per WebView, for every app loaded in it: each call carries the token its page was
 * served with (AppPage), which names the app. [mode]: on the person's screen, run in the background
 * for an event (AppEvents), drawn for its home-screen widget (WidgetShot), or checked in the agent's browser.
 */
class AppBridge(private val context: Context, private val webView: WebView, private val mode: Mode, private val widgetState: WidgetState? = null) {
    @Volatile internal var handlingWidgetEvent = false
    private val drawing get() = mode == Mode.WIDGET && !handlingWidgetEvent
    private fun data(app: MoApps.App) = if (drawing) requireNotNull(widgetState).data else MoApps.data(context, app, preview)
    enum class Mode {
        /** The person is using it: their data, questions asked on its screen. */
        SCREEN,
        /** Run for an event with nobody looking: their data, only what they already allowed. */
        BACKGROUND,
        /** Its widget, drawn with nobody looking: as [BACKGROUND]; what arrives for the app is left to the app. */
        WIDGET,
        /** The agent's own check: a copy of the data, nothing reaches the person. */
        PREVIEW,
    }
    private val preview get() = mode == Mode.PREVIEW

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val main = Handler(Looper.getMainLooper())

    fun close() = scope.cancel()

    private fun app(token: String): MoApps.App? = AppPage.appFor(token)?.let { MoApps.get(context, it) }

    @JavascriptInterface
    fun info(token: String): String {
        val app = app(token) ?: return "{}"
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return JSONObject()
            .put("app", JSONObject().put("name", app.name).put("title", app.title))
            .put("device", JSONObject().put("dark", night).put("language", Locale.getDefault().toLanguageTag()))
            .put("preview", preview)
            .toString()
    }

    // in the agent's browser the app keeps a copy of the person's data, never theirs (MoApps.data)
    @JavascriptInterface fun storeGet(token: String, key: String): String? = app(token)?.let { data(it).opt(key) }?.let(::literal)
    @JavascriptInterface fun storeSet(token: String, key: String, valueJson: String?) {
        val app = app(token) ?: return
        if (drawing) return
        if (!MoApps.dataPut(context, app, key, valueJson, preview)) return
        if (mode == Mode.WIDGET) requireNotNull(widgetState).changed = true
        // what it keeps changed, so its widget is drawn again — unless that is the widget's own drawing
        if (!preview && mode != Mode.WIDGET) AppWidget.refresh(context, app)
    }
    @JavascriptInterface fun storeAll(token: String): String = app(token)?.let { data(it).toString() } ?: "{}"

    @JavascriptInterface
    fun log(token: String, level: String, line: String) {
        // what the agent's own checks print is marked, so the app's log tells them from the person's use
        app(token)?.let { MoApps.log(it, (if (level == "error") "ERROR" else "log") + if (preview) " preview" else "", line) }
    }

    @JavascriptInterface
    fun chat(token: String, text: String) {
        val app = app(token) ?: return
        if (mode != Mode.SCREEN) { MoApps.log(app, "log", "momoding.chat(${JSONObject.quote(text)}) — opens the app's chat when it is on the screen"); return }
        main.post { AppChat.open(context, app, text) }
    }

    /** What the app's home-screen widget shows: {title, value, lines, color} (AppWidget). Not from the agent's checks. */
    @JavascriptInterface
    fun widget(token: String, contentJson: String) {
        val app = app(token) ?: return
        if (mode == Mode.WIDGET) return
        if (preview) { MoApps.log(app, "log preview", "momoding.widget($contentJson)"); return }
        runCatching { AppWidget.set(context, app, JSONObject(contentJson)) }
        // said where it is read: on a phone that refuses widgets, this shows nowhere
        if (!AppHome.possible(context, AppHome.What.WIDGET) && widgetNoted.add(app.name))
            MoApps.log(app, "log", "momoding.widget: this phone's home screen refuses widgets, so it shows nowhere")
    }

    /** The page is loaded and its handlers are set: hand it what arrived for it (AppEvents). */
    @JavascriptInterface
    fun ready(token: String) {
        val app = app(token) ?: return
        if (preview || mode == Mode.WIDGET) return // the person's arrivals are the app's, not the agent's or the widget's
        scope.launch {
            val events = AppEvents.pending(app, ask = mode == Mode.SCREEN)
            if (events.isNotEmpty()) main.post { runCatching { webView.evaluateJavascript(AppEvents.script(events), null) } }
        }
    }

    /** The page's handlers ran for these arrivals. */
    @JavascriptInterface
    fun handled(token: String, idsJson: String) {
        val app = app(token) ?: return
        if (preview || mode == Mode.WIDGET) return
        val ids = runCatching { JSONArray(idsJson) }.getOrDefault(JSONArray())
        AppEvents.handled(app, (0 until ids.length()).map { ids.optString(it) }.toSet())
    }

    /** The async calls: the page waits on a promise, answered by __momodingResolve(id, ok, value). */
    @JavascriptInterface
    fun call(token: String, id: Int, method: String, argsJson: String) {
        val app = app(token) ?: return
        val readOnly = drawing
        scope.launch {
            val args = runCatching { JSONArray(argsJson) }.getOrDefault(JSONArray())
            val result = runCatching {
                if (readOnly) {
                    val options = args.optJSONObject(1) ?: JSONObject()
                    check(method == "http" && options.optString("method", "GET").equals("GET", true)) {
                        "Use momoding.$method in a widget refresh or click handler"
                    }
                    return@runCatching requireNotNull(widgetState).legacyRead(argsJson) { http(args.optString(0), options) }
                }
                when (method) {
                    "ask" -> ask(args.optString(0), args.optJSONObject(1) ?: JSONObject())
                    "run" -> run(app, args.optString(0))
                    "http" -> http(args.optString(0), args.optJSONObject(1) ?: JSONObject())
                    "keys" -> AppKeys.list(context)
                    "key" -> key(app, args.optString(0), args.optJSONObject(1) ?: JSONObject())
                    "tell" -> tell(app, args.optString(0))
                    else -> throw IllegalArgumentException("momoding.$method does not exist")
                }
            }
            result.exceptionOrNull()?.let { MoApps.log(app, "ERROR", "momoding.$method: ${it.message}") }
            val js = result.fold(
                { "window.__momodingResolve($id,true,${literal(it)})" },
                { "window.__momodingResolve($id,false,${JSONObject.quote(it.message ?: it.toString())})" },
            )
            main.post { runCatching { webView.evaluateJavascript(js, null) } }
        }
    }

    private suspend fun ask(prompt: String, opts: JSONObject): Any {
        // pictures ({images: [data URLs]}) go to a model that can see them
        val images = opts.optJSONArray("images")?.let { arr -> (0 until arr.length()).mapNotNull { pictureBytes(arr.optString(it)) } }.orEmpty()
        val model = (if (images.isNotEmpty()) app.momoding.hands.Hands.screenModel(context) else app.momoding.hands.Hands.textModel(context))
            ?: throw IllegalStateException(if (images.isNotEmpty()) "no model that can see pictures is set up in Momoding" else "no model is set up in Momoding")
        val provider = ProviderFactory.create(model.instance, model.apiKey, model.entry.model, context)
        val json = opts.optBoolean("json")
        val system = opts.optString("system").ifBlank { "You are part of a small app on the person's phone. Answer the app's request directly." } +
            if (json) "\nAnswer with one JSON value only: no prose, no code fence." else ""
        val text = provider.sendMessage(
            messages = listOf(LLMMessage(role = LLMMessage.Role.USER, content = prompt, contentParts = if (images.isEmpty()) emptyList() else
                listOf(com.openminis.app.data.model.AgentContentPart.Text(prompt)) + images.map { (bytes, mime) -> com.openminis.app.data.model.AgentContentPart.ImageData(bytes, mime) })),
            systemPrompt = system,
            maxTokens = opts.optInt("maxTokens", 4096),
        ).text.orEmpty().trim()
        if (!json) return text
        val body = text.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        return runCatching { JSONTokener(body).nextValue() }.getOrElse { throw IllegalStateException("the model did not answer JSON: ${text.take(200)}") }
    }

    /** A `data:image/…;base64,…` URL as bytes and type. */
    private fun pictureBytes(url: String): Pair<ByteArray, String>? {
        val m = Regex("^data:(image/[a-z+.-]+);base64,(.+)$", RegexOption.DOT_MATCHES_ALL).find(url) ?: return null
        return runCatching { android.util.Base64.decode(m.groupValues[2], android.util.Base64.DEFAULT) to m.groupValues[1] }.getOrNull()
    }

    private suspend fun run(app: MoApps.App, command: String): JSONObject {
        val argv = words(command)
        val name = argv.firstOrNull() ?: throw IllegalArgumentException("momoding.run needs a command")
        if (!runnable(name)) throw IllegalArgumentException("$name is not a phone command an app can run (android-*, momoding-web, minis-scheduled)")
        require(name in NativeOffloadServer.registeredHandlers) { "$name is not available" }
        // The agent's check changes nothing on the phone.
        if (preview && !reads(argv)) {
            MoApps.log(app, "log preview", "momoding.run(${JSONObject.quote(command)}) — not done in a check; on the phone it would be")
            return JSONObject().put("code", 0).put("output", "").put("preview", true)
        }
        val gateSession = app.botSession ?: MainChat.resolve(context, (context.applicationContext as MinisApp).chatRepository)
        val binding = TaskGuard.bind(context, gateSession)
        // what this app may use is the person's choice, asked on its screen (the agent's own checks are its work, not the app's)
        val allowed = when (mode) {
            Mode.SCREEN -> AppPermissions.check(app, name)
            Mode.BACKGROUND, Mode.WIDGET -> AppPermissions.allowedAlready(app, name)
            Mode.PREVIEW -> true
        }
        if (!allowed) throw IllegalStateException("the person has not allowed this app to use $name")
        // The UI keeps its original promise; an interrupted caller can resume from its saved recipe.
        val recipe = JSONObject().put("command", command).put("tool_title", app.title + ": " + command).toString()
        val gate = RiskGate.checkShell(gateSession, command, summary = app.title + ": " + command,
            shellArgs = recipe, binding = binding)
        when (gate) {
            is GateOutcome.Denied -> throw IllegalStateException(gate.message)
            is GateOutcome.Waiting -> return JSONObject().put("code", 202).put("task", gate.taskId).put("output", "Waiting for approval.")
            is GateOutcome.Allowed -> Unit
        }
        val action = RiskGate.started(gate)
        var executed: com.openminis.app.sandbox.NativeOffloadResult? = null
        val r = try {
            NativeOffloadServer.dispatch(NativeOffloadRequest(pid = 0, argv = argv,
                env = action?.command?.let { mapOf("MINIS_EXECUTION_ID" to it.process) }.orEmpty(),
                cwd = "/", sessionId = gateSession, binding = binding.copy(taskId = action?.taskId ?: binding.taskId))).also { executed = it }
        } finally {
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                RiskGate.finished(action, executed?.output ?: "The native command was interrupted; verify its outcome before repeating.",
                    executed?.exitCode == 0, unknown = executed == null)
            }
        }
        val out = JSONObject().put("code", r.exitCode).put("output", r.output)
        runCatching { JSONTokener(r.output.trim()).nextValue() }.getOrNull()?.takeIf { it is JSONObject || it is JSONArray }?.let { out.put("json", it) }
        AppLogger.info(TAG, "${app.name} ran $name -> ${r.exitCode}")
        return out
    }

    /** Something for the app's own Momoding to do, in its chat; on the screen only (in a check it is logged). */
    private fun tell(app: MoApps.App, text: String): String {
        require(text.isNotBlank()) { "momoding.tell needs what to ask" }
        if (preview) { MoApps.log(app, "log preview", "momoding.tell(${JSONObject.quote(text)}) — goes to the app's Momoding on the phone"); return "sent" }
        AppBots.tell(context, app, text, AppBots.From.APP)
        return "sent"
    }

    /** Whether Momoding has the key [name]; if not, the person is asked for it on the app's screen (never in a check). */
    private suspend fun key(app: MoApps.App, name: String, opts: JSONObject): Boolean {
        if (AppKeys.has(context, name) || mode != Mode.SCREEN) {
            if (preview) MoApps.log(app, "log preview", "momoding.key(${JSONObject.quote(name)}) — on the phone the person is asked for it when Momoding lacks it")
            return AppKeys.has(context, name)
        }
        return AppKeys.ask(context, app, name, opts.optString("site"), opts.optString("why"))
    }

    private fun http(url: String, opts: JSONObject): JSONObject {
        val method = opts.optString("method", "GET").uppercase()
        val given = opts.optJSONObject("headers")?.let { h -> h.keys().asSequence().associateWith { h.getString(it) } }.orEmpty()
        // a borrowed key goes in here, on the way out, and only to its own site
        val (to, headers) = AppKeys.fill(context, url, given)
        val b = Request.Builder().url(to)
        headers.forEach { (k, v) -> b.header(k, v) }
        if (method != "GET" && method != "HEAD") {
            val body = opts.opt("body")?.let { if (it is String) it else it.toString() }.orEmpty()
            b.method(method, body.toRequestBody(headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value?.toMediaTypeOrNull()))
        }
        // with a key in it, a redirect is not followed: it could lead the key elsewhere
        val client = app.momoding.web.WebLookup.client.let { c -> if (to == url && headers == given) c else c.newBuilder().followRedirects(false).followSslRedirects(false).build() }
        client.newCall(b.build()).execute().use { r ->
            val text = r.body?.source()?.let { s -> s.request(MAX_HTTP); s.buffer.readUtf8(minOf(s.buffer.size, MAX_HTTP)) }.orEmpty()
            return JSONObject().put("status", r.code).put("text", text).put("url", url)
        }
    }

    companion object {
        /** Apps already told, since Momoding started, that this phone shows their widget nowhere (once is enough). */
        private val widgetNoted = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

        private const val TAG = "AppBridge"
        const val GATE_PREFIX = "app:"
        const val JS_NAME = "__momodingNative"
        private const val MAX_HTTP = 2L * 1024 * 1024

        /** [value] as a JSON literal: a string quoted, an object or array as it is. */
        fun literal(value: Any?): String = JSONArray().put(value ?: JSONObject.NULL).toString().removePrefix("[").removeSuffix("]")

        /** The agent's phone commands, not the Linux shell and not the screen. */
        fun runnable(name: String) = name.startsWith("android-") || name == "momoding-web" || name == "minis-scheduled"

        /** Commands that only look; any other phone command in an app's check is logged, not done. */
        private val LOOKS = setOf("android-weather", "android-device", "momoding-web")
        private val LOOK_VERBS = setOf("list", "get", "search", "read", "read-notifications", "status", "info", "stats", "help", "--help", "-h")

        /** [argv] only reads: the phone is the same after it as before. */
        fun reads(argv: List<String>) = argv.firstOrNull() in LOOKS || argv.getOrNull(1) in LOOK_VERBS

        /** A command line split as the shell would: spaces, '…' and "…" quotes, backslash escapes. */
        fun words(line: String): List<String> {
            val out = mutableListOf<String>()
            val cur = StringBuilder()
            var quote: Char? = null
            var any = false
            var i = 0
            while (i < line.length) {
                val c = line[i]
                when {
                    quote != null && c == quote -> quote = null
                    quote == null && (c == '\'' || c == '"') -> { quote = c; any = true }
                    c == '\\' && quote != '\'' && i + 1 < line.length -> { cur.append(line[++i]); any = true }
                    quote == null && c.isWhitespace() -> { if (any) { out.add(cur.toString()); cur.clear(); any = false } }
                    else -> { cur.append(c); any = true }
                }
                i++
            }
            if (any) out.add(cur.toString())
            return out
        }

        /** The page's first script; [token] binds its calls to its app. */
        fun shim(token: String) = """(() => {
  if (window.momoding) return
  const N = window.$JS_NAME, T = "$token"
  if (!N) return
  let seq = 0
  const waits = {}
  const handlers = {}
  window.__momodingResolve = (id, ok, value) => {
    const w = waits[id]; if (!w) return; delete waits[id]
    ok ? w[0](value) : w[1](new Error(value))
  }
  const call = (method, ...args) => new Promise((resolve, reject) => {
    const id = ++seq; waits[id] = [resolve, reject]; N.call(T, id, method, JSON.stringify(args))
  })
  const text = x => typeof x === 'string' ? x : (x instanceof Error ? (x.stack || x.message) : JSON.stringify(x))
  const info = JSON.parse(N.info(T))
  window.momoding = {
    app: info.app, device: info.device, preview: info.preview,
    store: {
      get: key => { const v = N.storeGet(T, String(key)); return v == null ? undefined : JSON.parse(v) },
      set: (key, value) => N.storeSet(T, String(key), value === undefined ? null : JSON.stringify(value)),
      remove: key => N.storeSet(T, String(key), null),
      all: () => JSON.parse(N.storeAll(T)),
    },
    ask: (prompt, options = {}) => call('ask', String(prompt), options),
    run: command => call('run', String(command)),
    http: (url, options = {}) => call('http', String(url), options),
    keys: () => call('keys'),
    key: (name, options = {}) => call('key', String(name), options),
    chat: (text = '') => N.chat(T, String(text)),
    tell: text => call('tell', String(text)),
    on: (type, handler) => { (handlers[type] = handlers[type] || []).push(handler) },
    widget: content => N.widget(T, JSON.stringify(content || {})),
  }
  // Older pages read the store only at startup. Don't reload over a draft.
  const edited = new WeakSet()
  let deferred = false
  document.addEventListener('input', e => {
    const field = e.target
    if (field.isContentEditable || field.matches('textarea,input')) {
      edited.add(field)
      if (deferred) window.__momodingStoreChanged()
    }
  }, true)
  window.__momodingStoreChanged = () => {
    if (handlers.storechange) {
      for (const handler of handlers.storechange) handler()
      return
    }
    const fields = document.querySelectorAll('input,textarea,[contenteditable]')
    deferred = [...fields].some(el => {
      if (!edited.has(el)) return false
      if (el.isContentEditable) return !!el.textContent
      if (el.type === 'checkbox' || el.type === 'radio') return el.checked !== el.defaultChecked
      return el.value !== el.defaultValue
    })
    if (!deferred) location.reload()
  }
  // the page has settled: loaded, every momoding call answered, its fonts in (WidgetShot draws it then)
  let refreshing = false
  window.__momodingRefresh = async () => {
    refreshing = true
    try {
      for (const handler of handlers.refresh || []) await handler()
    } finally { refreshing = false }
  }
  window.__momodingIdle = () => !refreshing && document.readyState === 'complete' && !Object.keys(waits).length && (!document.fonts || document.fonts.status === 'loaded')
  // what arrived for the app (a text, a notification), handed over by the platform; handled ones are acknowledged
  window.__momodingDeliver = async events => {
    const done = []
    for (const e of events) {
      const list = handlers[e.type] || []
      for (const handler of list) {
        try { await handler(e) } catch (err) { N.log(T, 'error', 'momoding.on(' + e.type + '): ' + text(err)) }
      }
      if (list.length) done.push(e.id)
    }
    if (done.length) N.handled(T, JSON.stringify(done))
  }
  const whenReady = () => setTimeout(() => N.ready(T), 0)
  if (document.readyState === 'complete') whenReady(); else window.addEventListener('load', whenReady)
  for (const level of ['log', 'warn', 'error']) {
    const original = console[level].bind(console)
    console[level] = (...a) => { N.log(T, level === 'error' ? 'error' : 'log', a.map(text).join(' ')); original(...a) }
  }
  const failed = message => {
    window.__momodingPageError = message
    N.log(T, 'error', message)
  }
  window.addEventListener('error', e => failed((e.message || 'error') + ' @' + String(e.filename || '').split('/').pop() + ':' + e.lineno))
  window.addEventListener('unhandledrejection', e => failed('unhandled: ' + text(e.reason)))
})()"""
    }
}
