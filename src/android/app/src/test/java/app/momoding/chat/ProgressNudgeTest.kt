package app.momoding.chat

import com.openminis.app.data.model.AgentContentPart
import com.openminis.app.data.model.LLMMessage
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressNudgeTest {
    private fun person(text: String) = LLMMessage(LLMMessage.Role.USER, text, contentParts = listOf(AgentContentPart.Text(text)))
    /** One step; with [said], a message sent in the same step. Plain text is working out, not a word to them. */
    private fun step(i: Int, said: String = "", thought: String = "") = listOf(
        LLMMessage(LLMMessage.Role.ASSISTANT, thought, contentParts = listOfNotNull(
            thought.takeIf { it.isNotEmpty() }?.let { AgentContentPart.Text(it) },
            said.takeIf { it.isNotEmpty() }?.let { AgentContentPart.ToolUse("s$i", Say.NAME, JSONObject().put("text", it)) },
            AgentContentPart.ToolUse("t$i", "shell_execute", JSONObject()),
        )),
        LLMMessage(LLMMessage.Role.USER, "", contentParts = listOfNotNull(
            said.takeIf { it.isNotEmpty() }?.let { AgentContentPart.ToolResult("s$i", Say.NAME, Say.SENT) },
            AgentContentPart.ToolResult("t$i", "shell_execute", "out $i"),
        )),
    )

    @Test fun eightQuietStepsMakeANoteDue() {
        val h = listOf(person("比价")) + (1..8).flatMap { step(it, if (it == 1) "在查两款手机" else "") }
        assertEquals(7, ProgressNudge.quietSteps(h)) // the first step came with a line
        assertFalse(ProgressNudge.due(h))
        val h2 = h + step(9)
        assertTrue(ProgressNudge.due(h2))
    }

    @Test fun theNoteItselfStartsTheCountAgain() {
        val h = listOf(person("比价")) + (1..8).flatMap { step(it) } + person(ProgressNudge.TEXT) + (9..12).flatMap { step(it) }
        assertEquals(4, ProgressNudge.quietSteps(h))
        assertFalse(ProgressNudge.due(h))
    }

    @Test fun aPersonWaitingInSilenceHearsFirst() {
        val h = listOf(person("查周六京沪最早的高铁")) + (1..2).flatMap { step(it, thought = "I'll check the trains.") }
        assertEquals(ProgressNudge.OPENING_TEXT, ProgressNudge.note(h))
        val told = listOf(person("查周六京沪最早的高铁")) + step(1, "在查") + (2..4).flatMap { step(it) }
        assertEquals(null, ProgressNudge.note(told))
    }

    @Test fun shortJobsAreLeftAlone() {
        assertFalse(ProgressNudge.due(listOf(person("几点了")) + step(1)))
    }
}
