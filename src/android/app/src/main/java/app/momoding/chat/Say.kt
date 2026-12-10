package app.momoding.chat

import com.openminis.app.data.model.AgentContentPart
import com.openminis.app.data.model.AgentToolDefinition
import com.openminis.app.data.model.AgentToolParam
import com.openminis.app.data.model.LLMMessage
import org.json.JSONArray
import org.json.JSONObject

/**
 * The chat's voice (调研/M64, after Grok Bot's SendMessage): `send_message`, one call per bubble.
 * The model decides where one message ends and the next begins, so a reply is never cut up by
 * guessing at blank lines. In a step that sends, the plain text beside it is its own working out.
 * A step that sends nothing shows its plain text: a model that forgets to send (DeepSeek often
 * does) still talks, and nobody is left staring at nothing while it works.
 *
 * A step of nothing but messages ends the turn (the reply is out; no further request just to stop,
 * and a weaker model cannot drift into sending it again). A turn the app started that ends having
 * shown nothing stays quiet.
 */
object Say {
    const val NAME = "send_message"

    /** How a turn the app started stays quiet. */
    const val QUIET = "send nothing: nothing shows and nobody is notified."

    /** What the model gets back when it sent alongside work: the message is out, the work goes on. */
    const val SENT = "Sent."

    fun definition() = AgentToolDefinition(
        name = NAME,
        description = "Send the person one chat message. This is how you talk; in a step that calls it, what you write outside it stays private. " +
            "One call is one chat message; to say two things, make two calls in the same step. " +
            "A step of nothing but messages is your reply and ends your turn: while there is still work to do, send along with your next tool call.",
        parameters = mapOf(
            "text" to AgentToolParam("string", "The message, as you would text it: a few lines on a phone screen. More than that is several messages, one per point or item. A card block (```momoding-...) goes in the message it belongs to."),
        ),
        required = listOf("text"),
    )

    /** The words of one call, or null while its arguments are still arriving. */
    fun text(args: String?): String? =
        args?.let { runCatching { JSONObject(it).optString("text") }.getOrNull() }?.trim()?.takeIf { it.isNotEmpty() }

    /** What a stored row said to the person: its messages if it sent any, else its plain text. */
    fun said(partsJson: String): String? {
        val parts = runCatching { JSONArray(partsJson) }.getOrNull() ?: return null
        val sent = mutableListOf<String>()
        val written = mutableListOf<String>()
        for (i in 0 until parts.length()) {
            val p = parts.optJSONObject(i) ?: continue
            when (p.optString("type")) {
                "toolUse" -> p.optJSONObject("value")?.takeIf { it.optString("name") == NAME }
                    ?.let { text(it.optString("input")) }?.let(sent::add)
                "text" -> p.optString("value").takeIf { it.isNotBlank() }?.let(written::add)
            }
        }
        return (sent.ifEmpty { written }).joinToString("\n\n").ifEmpty { null }
    }

    /**
     * Words the person wrote, as against what the app hands the chat in their place: a routine's
     * run, a hand's report, the sub agents' reports of 1.0.x. The chat draws only the first as
     * their bubble, and only a turn they opened is owed an answer.
     */
    fun fromPerson(text: String): Boolean =
        com.openminis.app.scheduled.ScheduledTaskMarker.parse(text) == null &&
            !text.startsWith(app.momoding.task.TaskEngine.REPORT_CUE) && !text.startsWith("<agent_callback")

    /** The turn under way answers the person: the last thing written into the chat is theirs. */
    fun answering(history: List<LLMMessage>): Boolean {
        for (m in history.asReversed()) {
            if (m.role != LLMMessage.Role.USER) continue
            val words = m.contentParts.filterIsInstance<AgentContentPart.Text>().map { Clock.unstamped(it.text).trimStart() }
                .filterNot { it.isEmpty() || it.startsWith("<system-reminder>") }
            if (words.isEmpty()) continue // a tool's result, or a note of the app's
            return fromPerson(words.joinToString("\n"))
        }
        return false
    }

    /** What a turn showed the person, from its stored rows in order: each step's messages, or its words when it sent none. */
    fun shown(rows: List<String>): String? =
        rows.mapNotNull(::said).filterNot(Quiet::chose).joinToString("\n\n").ifEmpty { null }

    /** What a turn said, from its stored rows in order: every message it sent. Null when it sent nothing. */
    fun saidInTurn(rows: List<String>): String? =
        rows.filter { it.contains("\"$NAME\"") }.mapNotNull(::said).joinToString("\n\n").ifEmpty { null }

    /** What the last reply sent, its messages joined; null when it sent none. */
    fun lastSent(history: List<LLMMessage>): String? =
        history.lastOrNull { it.role == LLMMessage.Role.ASSISTANT }?.contentParts
            ?.filterIsInstance<AgentContentPart.ToolUse>()?.filter { it.name == NAME }
            ?.mapNotNull { text(it.input.toString()) }?.joinToString("\n\n")?.ifEmpty { null }

    /** One message as it is drawn: its words in one bubble, each card on its own. */
    fun pieces(text: String): List<String> {
        val out = mutableListOf<String>()
        var at = 0
        for (m in FENCE.findAll(text)) {
            text.substring(at, m.range.first).trim().takeIf { it.isNotEmpty() }?.let(out::add)
            out.add(m.value.trim())
            at = m.range.last + 1
        }
        text.substring(at).trim().takeIf { it.isNotEmpty() }?.let(out::add)
        return out
    }

    private val FENCE = Regex("(?m)^[ \\t]*```[\\s\\S]*?^[ \\t]*```[ \\t]*$")
}
