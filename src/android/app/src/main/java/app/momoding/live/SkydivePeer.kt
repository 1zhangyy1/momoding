// Adapted from fundotinc/joyride 690d633 (MIT, see assets/skydive/LICENSE.txt).
package app.momoding.live

import android.content.*
import android.media.projection.MediaProjection
import android.os.*
import android.util.Log
import com.openminis.app.R
import kotlinx.coroutines.*
import org.webrtc.audio.JavaAudioDeviceModule
import org.json.JSONObject
import org.webrtc.*
import org.webrtc.PeerConnection.*
import org.webrtc.RtpTransceiver.RtpTransceiverDirection.*
import java.nio.ByteBuffer
import java.util.concurrent.Executors

internal class LoginRequired : Exception()

/** Do not display server bodies, account identifiers or exception messages. */
internal fun connectionMessage(error: Exception): Int = when (error) {
    is LoginRequired -> R.string.mo_live_auth
    is SkydiveSignaling.Status -> when {
        error.code == 401 -> R.string.mo_live_auth
        error.category == "platform" -> R.string.mo_live_platform
        error.category == "entitlement" -> R.string.mo_live_entitlement
        error.category == "html" && error.code == 403 -> R.string.mo_live_web_denied
        error.code == 408 || error.code == 504 -> R.string.mo_live_timeout
        error.code == 429 || error.code in 500..599 -> R.string.mo_live_server
        error.code in 400..499 -> R.string.mo_live_request
        else -> R.string.mo_live_network
    }
    is java.net.SocketTimeoutException, is TimeoutCancellationException -> R.string.mo_live_timeout
    is java.io.IOException -> R.string.mo_live_network
    else -> R.string.mo_live_failure
}

internal open class PeerEvents : Observer {
    val gathered = CompletableDeferred<Unit>()
    override fun onIceGatheringChange(state: IceGatheringState) {
        if (state == IceGatheringState.COMPLETE) gathered.complete(Unit)
    }
    override fun onIceConnectionChange(state: IceConnectionState) {}
    override fun onIceConnectionReceivingChange(value: Boolean) {}
    override fun onIceCandidate(candidate: IceCandidate) {}
    override fun onIceCandidatesRemoved(candidates: Array<IceCandidate>) {}
    override fun onSignalingChange(state: SignalingState) {}
    override fun onAddStream(stream: MediaStream) {}
    override fun onRemoveStream(stream: MediaStream) {}
    override fun onDataChannel(channel: DataChannel) {}
    override fun onRenegotiationNeeded() {}
}

internal class Description : SdpObserver {
    private val result = CompletableDeferred<SessionDescription?>()
    override fun onCreateSuccess(value: SessionDescription) { result.complete(value) }
    override fun onSetSuccess() { result.complete(null) }
    override fun onCreateFailure(message: String) { result.completeExceptionally(IllegalStateException()) }
    override fun onSetFailure(message: String) = onCreateFailure(message)
    suspend fun await() = withTimeout(10_000) { result.await() }
}

internal class SkydivePeer(private val owner: LiveService,
    private val permission: Intent?, private var size: Pair<Int, Int>) : AutoCloseable {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "Skydive-WebRTC") }.asCoroutineDispatcher()
    private val scope = CoroutineScope(worker + SupervisorJob())

    private val ink = true
    private var egl: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var pc: PeerConnection? = null
    private var video: VideoSource? = null
    private var track: VideoTrack? = null
    private var audio: AudioSource? = null
    private var mic: AudioTrack? = null
    private var texture: SurfaceTextureHelper? = null
    private var capture: ScreenCapturerAndroid? = null
    @Volatile private var channel: DataChannel? = null
    @Volatile private var exchange: SkydiveSignaling? = null
    @Volatile private var closed = false
    @Volatile private var live = false
    private val calls = SkydiveCalls(owner, ::send, ::activate, { outcome ->
        when (outcome) {
            SkydiveCalls.Outcome.FINISHED -> finish(null)
            SkydiveCalls.Outcome.FAILED -> finish(owner.getString(R.string.mo_live_protocol))
            SkydiveCalls.Outcome.PLATFORM -> finish(owner.getString(R.string.mo_live_protocol_platform))
            SkydiveCalls.Outcome.SERVICE -> finish(owner.getString(R.string.mo_live_denied))
            SkydiveCalls.Outcome.ACCESS_DENIED -> finish(owner.getString(R.string.mo_live_denied))
        }
    }, owner::dispatch)
    private fun finish(reason: String?) {
        main.post { if (!closed) owner.end(reason) }
    }
    private fun send(text: String) {
        if (closed) return
        scope.launch {
            if (!closed && channel?.send(DataChannel.Buffer(ByteBuffer.wrap(text.toByteArray()), false)) != true)
                finish(owner.getString(R.string.mo_live_channel))
        }
    }

    fun interrupt() = calls.post("interrupt")

    private val events = object : PeerEvents() {
        override fun onConnectionChange(state: PeerConnectionState) {
            if (!closed) Log.i("MomodingLive", "WebRTC $state")
            if (state == PeerConnectionState.FAILED || state == PeerConnectionState.DISCONNECTED ||
                state == PeerConnectionState.CLOSED) finish(owner.getString(R.string.mo_live_link_lost))
        }
    }
    private val listener = object : DataChannel.Observer {
        override fun onBufferedAmountChange(previous: Long) {}
        override fun onStateChange() {
            scope.launch { if (!closed && channel?.state() == DataChannel.State.CLOSED) finish(owner.getString(R.string.mo_live_channel)) }
        }
        override fun onMessage(buffer: DataChannel.Buffer) {
            if (buffer.binary || buffer.data.remaining() > 65536) return finish(owner.getString(R.string.mo_live_protocol))
            val data = Charsets.UTF_8.decode(buffer.data).toString()
            val kind = when (runCatching { JSONObject(data).optString("type") }.getOrNull()) {
                "session.created" -> "created"
                "error" -> "error"
                "closed" -> "closed"
                "computer.commands" -> "commands"
                "computer.label.updated" -> "label"
                "computer.safety.started", "computer.safety.finished" -> "safety"
                "telemetry.frame", "input.accepted" -> null
                else -> "other"
            }
            if (kind != null) Log.i("MomodingLive", "Session event: $kind")
            calls.post("event", data)
        }
    }

    fun start() {
        scope.launch {
            var stage = "WebRTC"
            try {
                initialize(owner)
                val context = EglBase.create().also { egl = it }.eglBaseContext
                val encoder = SkydiveVideo(context, { owner.generation }, { epoch, stamp, w, h ->
                    if (live && !closed) main.post {
                        if (!closed && owner.frame(epoch, w, h)) calls.post("frame", JSONObject()
                            .put("input_window", epoch).put("frame_id", stamp).put("input_video_capture_ntp_ms", stamp)
                            .put("width", w).put("height", h))
                    }
                }, { finish(owner.getString(R.string.mo_live_encoding)) })
                stage = "H.264"
                check(encoder.supportedCodecs.isNotEmpty())
                val builder = PeerConnectionFactory.builder().setVideoEncoderFactory(encoder)
                    .setVideoDecoderFactory(HardwareVideoDecoderFactory(context))
                val device = JavaAudioDeviceModule.builder(owner.applicationContext).createAudioDeviceModule()
                val f = try {
                    builder.setAudioDeviceModule(device)
                    builder.createPeerConnectionFactory()
                } finally {
                    device.release()
                }
                factory = f
                val peer = checkNotNull(f.createPeerConnection(RTCConfiguration(emptyList()).apply {
                    sdpSemantics = SdpSemantics.UNIFIED_PLAN
                    bundlePolicy = BundlePolicy.MAXBUNDLE
                    tcpCandidatePolicy = TcpCandidatePolicy.DISABLED
                }, events))
                pc = peer
                peer.setAudioPlayout(false)
                peer.setAudioRecording(false)
                val audioSource = f.createAudioSource(MediaConstraints()).also { audio = it }
                mic = f.createAudioTrack("mic", audioSource).apply { setEnabled(false) }
                peer.addTransceiver(mic, RtpTransceiver.RtpTransceiverInit(SEND_RECV))
                val source = f.createVideoSource(true).also { video = it }
                source.adaptOutputFormat(size.first, size.second, SkydiveVideo.MAX_FPS)
                track = f.createVideoTrack("screen", source)
                val sender = peer.addTransceiver(track, RtpTransceiver.RtpTransceiverInit(SEND_ONLY)).sender
                SkydiveVideo.configure(sender)
                channel = peer.createDataChannel("", DataChannel.Init().apply { negotiated = true; id = 0 })
                channel!!.registerObserver(listener)
                stage = "Offer"
                val offer = Description().also { peer.createOffer(it, MediaConstraints()) }.await()!!
                Description().also { peer.setLocalDescription(it, offer) }.await()
                withTimeout(5000) { events.gathered.await() }
                val sdp = peer.localDescription.description
                check(sdp.contains("H264/"))
                if (closed) return@launch
                stage = "Sign-in or signaling"
                val answer = withContext(Dispatchers.IO) {
                    var refresh = false
                    val signal = SkydiveSignaling({ owner.access(refresh) }, SystemClock::elapsedRealtime,
                        owner.handshake, Dispatchers.IO.asExecutor()).also { exchange = it }
                    if (closed) error("Stopped")
                    try { signal.answer(sdp, ink) }
                    catch (e: SkydiveSignaling.Status) {
                        if (e.code != 401 || closed) throw e
                        refresh = true
                        signal.answer(sdp, ink)
                    }
                }
                if (closed) return@launch
                Log.i("MomodingLive", "Signaling accepted")
                stage = "Answer"
                calls.post("start", JSONObject().put("id", answer.id()).put("task", "").put("ink", ink))
                Description().also { peer.setRemoteDescription(it,
                    SessionDescription(SessionDescription.Type.ANSWER, answer.sdp())) }.await()
            } catch (e: Exception) {
                if (closed) return@launch
                val status = e as? SkydiveSignaling.Status
                Log.w("MomodingLive", "$stage failed: " + (status?.let { "${it.code} ${it.category}" } ?: e.javaClass.simpleName))
                val message = if (stage == "H.264") R.string.mo_live_encoder else connectionMessage(e)
                finish(if (status == null) owner.getString(message) else owner.getString(message, status.code))
            }
        }
    }

    // Serialize with activation and shutdown. Resize the existing projection
    // rather than consuming the single-use screen sharing grant again.
    fun resize(next: Pair<Int, Int>) {
        scope.launch {
            if (closed || next == size) return@launch
            size = next
            try {
                video?.adaptOutputFormat(next.first, next.second, SkydiveVideo.MAX_FPS)
                capture?.changeCaptureFormat(next.first, next.second, SkydiveVideo.MAX_FPS)
            } catch (_: Exception) { finish(owner.getString(R.string.mo_live_resize)) }
        }
    }

    private fun activate() {
        if (closed) return
        if (permission == null) {
            Log.i("MomodingLive", "Connection verified without capture")
            return finish(owner.getString(R.string.mo_live_verified))
        }
        scope.launch {
            try {
                if (closed || capture != null) return@launch
                val capturer = ScreenCapturerAndroid(permission, object : MediaProjection.Callback() {
                    override fun onStop() = finish(null)
                    override fun onCapturedContentResize(width: Int, height: Int) {
                        main.post { if (!closed) owner.observe() }
                    }
                })
                val helper = SurfaceTextureHelper.create("Skydive-screen", egl!!.eglBaseContext)
                texture = helper
                val sink = video!!.capturerObserver
                capturer.initialize(helper, owner, object : CapturerObserver by sink {
                    override fun onFrameCaptured(frame: VideoFrame) {
                        if (live && !closed && owner.generation >= 0) sink.onFrameCaptured(frame)
                    }
                })
                capture = capturer
                live = true
                capturer.startCapture(size.first, size.second, SkydiveVideo.MAX_FPS)
                if (!closed) {
                    pc!!.setAudioRecording(true)
                    mic!!.setEnabled(true)
                }
                main.post { if (!closed) owner.connected() }
            } catch (_: Exception) { finish(owner.getString(R.string.mo_live_capture)) }
        }
    }

    override fun close() {
        closed = true
        live = false
        exchange?.close()
        calls.close()
        scope.launch {
            mic?.setEnabled(false)
            pc?.setAudioRecording(false)
            runCatching { capture?.stopCapture() }
            capture?.dispose()
            channel?.unregisterObserver()
            channel?.dispose()
            channel = null
            pc?.dispose()
            track?.dispose()
            mic?.dispose()
            audio?.dispose()
            video?.dispose()
            texture?.dispose()
            factory?.dispose()
            egl?.release()
            worker.close()
        }
    }

    companion object {
        private var initialized = false
        /** Run before prompting for capture permissions. No microphone or projection is opened. */
        fun supportsVideo(context: Context): Boolean {
            initialize(context)
            val egl = EglBase.create()
            try {
                return SkydiveVideo(egl.eglBaseContext, { -1L }, { _, _, _, _ -> }, {})
                    .supportedCodecs.isNotEmpty()
            } finally {
                egl.release()
            }
        }

        @Synchronized internal fun initialize(context: Context) {
            if (initialized) return
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                .setEnableInternalTracer(false).createInitializationOptions())
            initialized = true
        }
    }
}
