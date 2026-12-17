// Adapted from fundotinc/joyride 690d633 (MIT, see assets/skydive/LICENSE.txt).
package app.momoding.live

import com.openminis.app.R
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import org.json.JSONObject

class ProtocolTest {
    @Test fun rotationPreservesCaptureBudgetAndEvenDimensions() {
        assertEquals(540 to 1212, SkydiveVideo.captureSize(1080, 2426))
        assertEquals(1212 to 540, SkydiveVideo.captureSize(2426, 1080))
        assertEquals(540 to 540, SkydiveVideo.captureSize(1080, 1080))
    }

    @Test fun accessDenialIsSeparateFromLoginAndTransportErrors() {
        fun denied(code: Int, detail: String = "") =
            SkydiveSignaling.Status(code, detail.byteInputStream()).accessDenied()
        assertTrue(denied(403))
        assertTrue(denied(400, "skydive_not_enabled"))
        assertTrue(denied(400, "Your account does not have access"))
        assertTrue(denied(400, "You don't have access to Skydive"))
        assertFalse(denied(401))
        assertFalse(denied(429))
        assertFalse(denied(400, "invalid access token"))
        assertFalse(denied(400, "unsupported platform"))
    }

    @Test fun connectionFailuresKeepTheirMeaning() {
        fun http(code: Int, detail: String = "") =
            connectionMessage(SkydiveSignaling.Status(code, detail.byteInputStream()))
        assertEquals(R.string.mo_live_request, http(403))
        assertEquals(R.string.mo_live_request, http(403, "request from android"))
        assertEquals(R.string.mo_live_entitlement, http(403, "permission denied for android"))
        assertEquals(R.string.mo_live_web_denied, http(403, "<html>blocked</html>"))
        assertEquals(R.string.mo_live_platform, http(403, "unsupported_platform"))
        assertEquals(R.string.mo_live_platform, http(400, "unsupported platform"))
        assertEquals(R.string.mo_live_auth, http(401))
        assertEquals(R.string.mo_live_auth, connectionMessage(LoginRequired()))
        assertEquals(R.string.mo_live_server, http(429))
        assertEquals(R.string.mo_live_server, http(503))
        assertEquals(R.string.mo_live_timeout, connectionMessage(java.net.SocketTimeoutException()))
        assertEquals(R.string.mo_live_network, connectionMessage(java.net.UnknownHostException()))
    }

    @Test fun setupOffersOnlyTheNextStep() {
        assertEquals(SetupStep.CHECK, setupStep(null, false, false, false, false, false))
        assertEquals(SetupStep.UNSUPPORTED, setupStep(false, true, true, true, false, false))
        assertEquals(SetupStep.SIGN_IN, setupStep(true, false, false, false, false, false))
        assertEquals(SetupStep.CONTROLS, setupStep(true, true, false, false, false, false))
        assertEquals(SetupStep.ENABLE, setupStep(true, true, true, false, false, false))
        assertEquals(SetupStep.START, setupStep(true, true, true, true, false, false))
        assertEquals(SetupStep.BUSY, setupStep(true, true, true, true, true, false))
        assertEquals(SetupStep.STOP, setupStep(null, false, false, false, true, true))
    }

    @Test fun timing() {
        val prefix = byteArrayOf(0,0,0,1,103,12,0,0,1,104,4)
        val slice = byteArrayOf(0,0,0,1,101,99,11)
        val input = ByteBuffer.wrap(prefix + slice)
        val sample = SkydiveFrames.timedSample(input, 3_950_123_456_789, 0L)
        val bytes = ByteArray(sample.remaining()).also { sample.get(it) }
        assertArrayEquals(prefix + byteArrayOf(0,0,0,1,6,5,40), bytes.copyOf(prefix.size+7))
        assertArrayEquals(slice, bytes.takeLast(slice.size).toByteArray())
        assertEquals(0, input.position())
        val time = ByteBuffer.wrap(bytes, prefix.size + 5 + 18, 8)
        assertEquals(3950123456L, time.int.toLong() and 0xffffffffL)
        assertEquals(789L, ((time.int.toLong() and 0xffffffffL) * 1000) shr 32)
    }
    @Test fun reusedBufferExposesOnlyThisFrame() {
        val storage = ByteBuffer.allocateDirect(4096)
        val prefix = byteArrayOf(0, 0, 1, 101)
        val large = ByteBuffer.wrap(prefix + ByteArray(1200) { 49 })
        SkydiveFrames.timedSample(large, 1050, 18, storage)
        val input = ByteBuffer.wrap(prefix + byteArrayOf(21, 7))
        val fresh = SkydiveFrames.timedSample(input, 2000, 0)
        val reused = SkydiveFrames.timedSample(input, 2000, 0, storage)
        assertEquals(fresh, reused)
        assertTrue(reused.isDirect)
        assertEquals(fresh.remaining(), reused.capacity())
    }
    @Test fun signaling() {
        val offer = SkydiveSignaling.offer("sdp", false)
        assertEquals("macos", offer.getJSONObject("session").getJSONObject("computer").getString("platform"))
        assertEquals("skydive", offer.getJSONObject("session").getString("type"))
        assertEquals(0, offer.getJSONObject("transport").getInt("dcid"))
        val ink = SkydiveSignaling.offer("sdp", true)
        fun drawing(o: JSONObject) = o.getJSONObject("session").getJSONObject("computer")
            .getJSONObject("drawing").getJSONArray("supported")
        assertEquals(0, drawing(offer).length())
        assertEquals("ink", drawing(ink).getString(0))
        val answer = JSONObject("""{"session":{"id":"a"},"transport":{"type":"webrtc","sdp":"v=0"}}""")
        assertEquals("a", SkydiveSignaling.parse(answer).id())
        answer.getJSONObject("transport").put("dcid", 1)
        assertThrows(java.io.IOException::class.java) { SkydiveSignaling.parse(answer) }
    }
}
