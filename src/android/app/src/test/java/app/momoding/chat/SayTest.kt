package app.momoding.chat

import com.openminis.app.data.model.AgentContentPart
import com.openminis.app.data.model.LLMMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SayTest {
    private val time = "<time>2026-12-10 Thursday 16:04</time>\n"
    private fun user(vararg parts: String) =
        LLMMessage(LLMMessage.Role.USER, parts.joinToString(""), contentParts = parts.map { AgentContentPart.Text(it) })

    @Test
    fun `the person's words, with their time, are answered`() {
        assertTrue(Say.answering(listOf(user(time + "明天天气怎么样"))))
        assertTrue(Say.answering(listOf(user(time, "明天天气怎么样"))))
    }

    @Test
    fun `a task's report woke the chat, not the person, even with its time in front`() {
        assertFalse(Say.answering(listOf(user("你好"), user(time + "[task 6e34d9 · command · done] 好了"))))
        assertFalse(Say.answering(listOf(user("你好"), user(time, "[task 6e34d9 · command · done] 好了"))))
    }

    @Test
    fun `an app note, timed or not, is passed over`() {
        val note = "<system-reminder>This note was added by the Momoding app itself.</system-reminder>"
        assertFalse(Say.answering(listOf(user("[task 1 · command · done] ok"), user(time + note))))
        assertTrue(Say.answering(listOf(user("在吗"), user(note))))
    }

    @Test
    fun `a turn shows each step's messages, or its words when the step sent none`() {
        val sent = """[{"type":"text","value":"working"},{"type":"toolUse","value":{"name":"send_message","input":"{\"text\":\"在查\"}"}}]"""
        val spoke = """[{"type":"text","value":"查到了"}]"""
        val quiet = """[{"type":"text","value":"${Quiet.MARK.replace("\n", "\\n")}"}]"""
        assertEquals("在查\n\n查到了", Say.shown(listOf(sent, spoke, quiet)))
    }
}
