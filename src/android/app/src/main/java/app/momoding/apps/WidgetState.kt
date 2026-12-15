package app.momoding.apps

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class WidgetState(context: Context, app: MoApps.App, private val refreshing: Boolean = false) {
    @Volatile internal var changed = false
    val data = MoApps.data(context, app)
    private val cache = File(app.vault, "${app.name}.widget-reads.json")
    private val saved by lazy { runCatching { JSONObject(cache.readText()) }.getOrDefault(JSONObject()) }
    private val fetched = ConcurrentHashMap<String, JSONObject>()

    fun legacyRead(args: String, fetch: () -> JSONObject): JSONObject {
        val key = MessageDigest.getInstance("SHA-256").digest(args.toByteArray()).joinToString("") { "%02x".format(it) }
        val previous = saved.optJSONObject(key)
        if (!refreshing) return previous ?: error("No saved GET response yet. Use momoding.on('refresh', ...) for updates.")
        return fetched.computeIfAbsent(key) {
            runCatching { fetch().also { check(it.optInt("status") in 200..299) } }
                .getOrElse { failure -> previous ?: throw failure }
        }
    }

    fun saveReads() {
        if (fetched.isEmpty()) return
        val temp = File(cache.path + ".tmp")
        temp.writeText(JSONObject(fetched.toMap()).toString())
        check(temp.renameTo(cache))
    }
}
