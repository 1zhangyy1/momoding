package app.momoding.live

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

// Local synthetic service and device edges. The shipped QuickJS bridge runs unchanged.
class LiveBridgeTest {
    private class Fixture : AutoCloseable {
        val active = CompletableDeferred<Unit>()
        val ended = CompletableDeferred<SkydiveCalls.Outcome>()
        val messages = Channel<JSONObject>(Channel.UNLIMITED)
        val actions = Channel<String>(Channel.UNLIMITED)
        val bridge = SkydiveCalls(InstrumentationRegistry.getInstrumentation().targetContext,
            { messages.trySend(JSONObject(it)) }, { active.complete(Unit) }, { ended.complete(it) }
        ) { method, p, done ->
            actions.trySend("$method:" + p.optString("text",p.optString("phase","-")))
            done(true)
        }
        var seq = 0
        fun event(json: String) = bridge.post("event",json)
        fun start(task: String = "") {
            bridge.post("start",JSONObject().put("id","test").put("task",task))
            event("""{"type":"session.created","session":{"id":"test"}}""")
        }
        fun frame(n: Int, w: Int) {
            bridge.post("frame",JSONObject().put("frame_id",n).put("input_video_capture_ntp_ms",n)
                .put("input_window",w).put("width",540).put("height",1200))
        }
        suspend fun input(n: Int): String {
            val id = seq++
            event("""{"type":"computer.commands","batch_seq":$id,"updates":[{"op":"ready","command_id":"a$id","input_video_capture_ntp_ms":$n,"command":{"type":"computer.text","text":"test$id"}}]}""")
            val result = messages.receive().getJSONArray("results").getJSONObject(0)
            assertEquals("a$id",result.getString("command_id"))
            return result.getString("status")
        }
        override fun close() = bridge.close()
    }

    private fun exercise(block: suspend Fixture.() -> Unit) = runBlocking {
        Fixture().use { withTimeout(15000) { it.block() } }
    }

    @Test fun interruptAndWindowSwitch() = exercise {
        start()
        active.await()
        frame(100,1)
        bridge.post("interrupt")
        frame(101,2)
        assertEquals("skipped",input(100))
        frame(102,3)
        assertEquals("skipped",input(101))
        assertEquals("succeeded",input(102))
        assertEquals("type_text:test2", actions.receive())
        assertEquals("skipped",input(102))
        assertTrue(actions.tryReceive().isFailure)
    }

    @Test fun platformRejectionBeforeCapture() = exercise {
        bridge.post("start", JSONObject().put("id", "test").put("task", ""))
        event("""{"type":"error","error":{"code":"unsupported_platform","message":"Android"}}""")
        assertEquals(SkydiveCalls.Outcome.PLATFORM, ended.await())
        assertFalse(active.isCompleted)
        assertTrue(actions.tryReceive().isFailure)
    }

    @Test fun deniedWhileActive() = exercise {
        start()
        active.await()
        event("""{"type":"computer.safety.started","check_id":"gate"}""")
        event("""{"type":"computer.safety.finished","check_id":"gate","outcome":"blocked"}""")
        assertEquals(SkydiveCalls.Outcome.FAILED,ended.await())
        assertTrue(actions.tryReceive().isFailure)
    }

    @Test fun typedWaitsForAcknowledgment() = repeat(20) { checkTypedHandshake() }

    private fun checkTypedHandshake() = exercise {
        start("hello")
        val text = messages.receive()
        assertEquals("input.text.append",text.getString("type"))
        assertFalse(active.isCompleted)
        event(JSONObject().put("type","input.accepted").put("delivery","inference_transport")
            .put("client_event_id", text.getString("event_id")).toString())
        active.await()
    }

    @Test fun rejectedInkDoesNotEndVoice() = exercise {
        bridge.post("start", JSONObject().put("id","test").put("task","").put("ink",true))
        event("""{"type":"session.created","session":{"id":"test"}}""")
        active.await()
        frame(100,1)
        event("""{"type":"computer.commands","batch_seq":0,"updates":[{"op":"ready","command_id":"bad","input_video_capture_ntp_ms":100,"command":{"type":"computer.ink","tool":"pen","points":["900,400"]}}]}""")
        assertEquals("failed",messages.receive().getJSONArray("results").getJSONObject(0).getString("status"))
        seq = 1
        frame(101,1)
        assertEquals("succeeded",input(101))
        assertEquals("type_text:test1", actions.receive())
        assertFalse(ended.isCompleted)
    }

    @Test fun inkBurstThenControl() = exercise {
        bridge.post("start", JSONObject().put("id","test").put("task","").put("ink",true))
        event("""{"type":"session.created","session":{"id":"test"}}""")
        active.await()
        frame(100,1)
        repeat(5) { i ->
            event("""{"type":"computer.commands","batch_seq":$i,"updates":[{"op":"ready","command_id":"ink$i","input_video_capture_ntp_ms":100,"command":{"type":"computer.ink","tool":"pen","points":["50,100","51,102"]}}]}""")
        }
        repeat(5) {
            assertEquals("skydive_ink:-", actions.receive())
            assertEquals("succeeded", messages.receive().getJSONArray("results").getJSONObject(0).getString("status"))
        }
        seq = 5
        assertEquals("succeeded", input(100))
        assertFalse(ended.isCompleted)
    }

    @Test fun mockDeviceRoundTrips() = exercise {
        start()
        active.await()
        val ms = (0 until 110).map { i ->
            val n = 1000+i
            val before = System.nanoTime()
            frame(n,1)
            assertEquals("succeeded",input(n))
            assertEquals("type_text:test$i", actions.receive())
            (System.nanoTime()-before)/1e6
        }.drop(10).sorted()
        Log.i("LiveBridge","n=100 p50=${ms[49]} p95=${ms[94]} max=${ms.last()} ms")
    }

    @Test fun voiceTurnIsNotHangup() = exercise {
        start()
        active.await()
        frame(100,1)
        event("""{"type":"computer.commands","batch_seq":0,"updates":[{"op":"ready","command_id":"halt","command":{"type":"computer.stop"}}]}""")
        seq++
        assertEquals("succeeded",messages.receive().getJSONArray("results").getJSONObject(0).getString("status"))
        assertFalse(ended.isCompleted)
        assertEquals("skipped",input(100))
        frame(101,1)
        assertEquals("succeeded",input(101))
        assertEquals("type_text:test2",actions.receive())
        event("""{"type":"computer.commands","batch_seq":3,"updates":[{"op":"ready","command_id":"end","command":{"type":"computer.hangup"}}]}""")
        assertEquals(SkydiveCalls.Outcome.FINISHED,ended.await())
    }

    @Test fun sameWindowAnimationDoesNotInvalidateEverything() = exercise {
        start()
        active.await()
        for (n in 100..164) frame(n,1)
        assertEquals("skipped",input(100))
        assertEquals("succeeded",input(101))
        assertEquals("type_text:test1",actions.receive())
        assertTrue(actions.tryReceive().isFailure)
    }

    @Test fun userInterruptDuringDrag() = exercise {
        start()
        active.await()
        frame(100,1)
        event("""{"type":"computer.commands","batch_seq":0,"updates":[
          {"op":"ready","command_id":"point","input_video_capture_ntp_ms":100,"command":{"type":"computer.move","x":{"absolute":100},"y":{"absolute":200}}},
          {"op":"ready","command_id":"press","input_video_capture_ntp_ms":100,"command":{"type":"computer.drag","button":"left"}}
        ]}""")
        seq++
        repeat(2) { assertEquals("succeeded", messages.receive().getJSONArray("results").getJSONObject(0).getString("status")) }
        assertEquals("skydive_cursor:-",actions.receive())
        assertEquals("drag:down",actions.receive())
        bridge.post("interrupt")
        assertEquals("drag:cancel",actions.receive())
        frame(101,2)
        assertEquals("skipped",input(100))
        assertEquals("succeeded",input(101))
        assertEquals("type_text:test2", actions.receive())
    }
}
