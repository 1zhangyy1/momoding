// Adapted from fundotinc/joyride 690d633 (MIT, see assets/skydive/LICENSE.txt).
package app.momoding.live

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.function
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.Executors

/** A single queue owns the JS heap. The peer can only supply data, never source. */
internal class SkydiveCalls(
    context: Context, private val send: (String) -> Unit,
    private val activate: () -> Unit, private val end: (Outcome) -> Unit,
    private val dispatch: (String, JSONObject, (Boolean) -> Unit) -> Unit,
) : AutoCloseable {
    enum class Outcome { FINISHED, FAILED, ACCESS_DENIED, PLATFORM, SERVICE }
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "Skydive-protocol") }.asCoroutineDispatcher()
    private val scope = CoroutineScope(worker + SupervisorJob())
    private val main = Handler(Looper.getMainLooper())
    private val alarms = mutableMapOf<Long, Runnable>()
    private var js: QuickJs? = null
    private lateinit var pump: ByteArray
    private var current = ""
    @Volatile private var closed = false

    // evaluate() can suspend even on a single worker. Protect the whole evaluation,
    // so another callback cannot replace current or use pump before compilation.
    private val serial = Mutex()
    private fun enqueue(block: suspend () -> Unit) {
        scope.launch { serial.withLock { block() } }
    }

    init {
        enqueue {
            try {
                val engine = QuickJs.create(worker)
                js = engine
                engine.function("randomUUID") { UUID.randomUUID().toString() }
                engine.function("takeMessage") { current }
                engine.function("utf8Size") { (it[0] as String).toByteArray().size }
                engine.function("activate") { if (!closed) main.post(activate); Unit }
                engine.function("endCall") { args ->
                    val outcome = when {
                        args[1] == "SKYDIVE_PLATFORM" -> Outcome.PLATFORM
                        args[1] == "SKYDIVE_ACCESS" -> Outcome.ACCESS_DENIED
                        args[1] == "SKYDIVE_SERVICE" -> Outcome.SERVICE
                        args[0] == true -> Outcome.FAILED
                        else -> Outcome.FINISHED
                    }
                    if (!closed && outcome != Outcome.FINISHED) {
                        android.util.Log.w("MomodingLive", "Protocol $outcome ${args[2]}")
                    }
                    if (!closed) main.post { end(outcome) }
                    Unit
                }
                engine.function("sendMessage") { if (!closed) send(it[0] as String) }
                engine.function("alarm") { args ->
                    val id = (args[0] as Number).toLong()
                    val task = Runnable { post("alarm", id = id) }
                    alarms[id] = task
                    main.postDelayed(task, (args[1] as Number).toLong())
                    Unit
                }
                engine.function("cancelAlarm") { args ->
                    alarms.remove((args[0] as Number).toLong())?.let { main.removeCallbacks(it) }
                    Unit
                }
                engine.function("dispatch") { args ->
                    val id = (args[0] as Number).toLong()
                    val method = args[1] as String
                    val params = JSONObject(args[2] as String)
                    main.post { if (!closed) dispatch(method, params) { post("reply", it, id) } }
                    Unit
                }
                fun asset(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }
                // Node imports are supplied by the embedded host in peer.mjs.
                val code = listOf("commands", "android", "session", "peer").joinToString("\n") { name ->
                    asset("skydive/$name.mjs").lineSequence().filterNot { it.startsWith("import ") }
                        .joinToString("\n") { it.removePrefix("export ") }
                }
                engine.evaluate<Unit>("const timing = " + asset("skydive/timing.json") + ";\n" + code + "\nvoid 0;")
                pump = engine.compile("pump()", "message.js")
            } catch (e: LinkageError) {
                // Some devices cannot load this native runtime. End before activation.
                failInitialization(e)
            } catch (e: Exception) {
                failInitialization(e)
            }
        }
    }

    private fun failInitialization(error: Throwable) {
        android.util.Log.e("MomodingLive", "Protocol initialization failed " + error.javaClass.simpleName)
        main.post { if (!closed) end(Outcome.FAILED) }
    }

    fun post(type: String, value: Any? = null, id: Long = 0) {
        if (closed) return
        enqueue {
            if (closed) return@enqueue
            if (type == "alarm") alarms.remove(id)
            current = JSONObject().put("type", type).put("value", value).put("id", id).toString()
            try { js?.evaluate<Unit>(pump) }
            catch (e: Exception) {
                // The exception may include user text. Only emit fixed protocol diagnostics.
                val detail = e.message.orEmpty()
                val cause = listOf("Invalid command batch", "Invalid command update", "Invalid ink preview",
                    "Invalid frame", "Invalid command", "Invalid event identifier", "Invalid Skydive",
                    "Unsupported Skydive event", "Unexpected Skydive closure", "Command already ended",
                    "Display geometry changed", "Safety check", "already pending", "stack overflow",
                    "pending", "Cannot convert", "out of memory", "ReferenceError", "TypeError",
                    "SyntaxError", "RangeError", "InternalError", "Exception in HostFunction")
                    .firstOrNull { detail.contains(it, ignoreCase = true) } ?: "unclassified"
                android.util.Log.w("MomodingLive", "Local $type failed: ${e.javaClass.simpleName} $cause")
                main.post { if (!closed) end(Outcome.FAILED) }
            }
            finally { current = "" }
        }
    }

    override fun close() {
        closed = true
        enqueue {
            alarms.values.forEach { main.removeCallbacks(it) }
            js?.close()
            worker.close()
        }
    }
}
