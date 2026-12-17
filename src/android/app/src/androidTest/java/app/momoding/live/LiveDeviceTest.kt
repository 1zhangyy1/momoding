package app.momoding.live

import android.content.ComponentName
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.util.Log
import com.openminis.app.deeplink.DeepLinkAction
import com.openminis.app.deeplink.DeepLinkHandler
import org.json.JSONObject
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.webrtc.EglBase

/** Offline checks. No permission requests, account access or media capture. */
class LiveDeviceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun bothLinksOpenSetupOnly() {
        for (scheme in listOf("minis", "momoding")) {
            assertEquals(DeepLinkAction.OpenSettingsScreen(ROUTE_SKYDIVE),
                DeepLinkHandler.parse(Uri.parse("$scheme://settings/skydive")))
        }
    }

    @Test fun serviceIsPrivateAndDeclaresBothCaptureTypes() {
        val info = context.packageManager.getServiceInfo(ComponentName(context, LiveService::class.java), 0)
        assertFalse(info.exported)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE, info.foregroundServiceType)
    }

    @Test fun cursorSurvivesWindowChangesAndHidesWithoutTarget() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val pointer = SkydivePointer(context)
            pointer.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(2200, android.view.View.MeasureSpec.EXACTLY))
            pointer.layout(0, 0, 1080, 2200)
            val icon = pointer.getChildAt(1) as android.widget.ImageView
            assertNotNull(icon.drawable)
            assertEquals(0f, icon.alpha, 0f)
            pointer.targetChanged(true)
            assertEquals(1f, icon.alpha, 0f)
            pointer.point(480f, 820f)
            pointer.targetChanged(false)
            assertEquals(0f, icon.alpha, 0f)
            pointer.targetChanged(true)
            assertEquals(1f, icon.alpha, 0f)
            assertEquals(480f, icon.x + icon.pivotX, 1f)
            assertEquals(820f, icon.y + icon.pivotY, 1f)
        }
    }

    @Test fun annotationsScaleAndClearOnWindowChange() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val layer = SkydiveInk(context)
            layer.layout(0, 0, 1080, 2400)
            val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            try {
                assertFalse(layer.add(JSONObject("""{"xy":[540,400],"size":6}"""), 540, 1200))
                assertTrue(layer.add(JSONObject("""{"xy":[100,400,300,400],"size":6}"""), 540, 1200))
                layer.draw(canvas)
                assertNotEquals(Color.TRANSPARENT, bitmap.getPixel(400, 800))
                layer.clear()
                bitmap.eraseColor(Color.TRANSPARENT)
                layer.draw(canvas)
                assertEquals(Color.TRANSPARENT, bitmap.getPixel(400, 800))
            } finally {
                bitmap.recycle()
            }
        }
    }

    @Test fun nativeEncoderProbeOnlyOffersH264() {
        SkydivePeer.initialize(context)
        val egl = EglBase.create()
        val available = try {
            val encoder = SkydiveVideo(egl.eglBaseContext, { 1L }, { _, _, _, _ -> }, { fail() })
            val codecs = encoder.supportedCodecs.map { it.name }
            Log.i("MomodingLive", "Hardware codecs offered: $codecs")
            assertTrue(codecs.all { it == "H264" })
            codecs.isNotEmpty()
        } finally {
            egl.release()
        }
        assertEquals(available, SkydivePeer.supportsVideo(context))
    }
}
