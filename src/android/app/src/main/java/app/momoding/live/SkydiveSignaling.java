// Adapted from fundotinc/joyride 690d633 (MIT, see assets/skydive/LICENSE.txt).
package app.momoding.live;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.function.LongSupplier;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;


/** A single fresh, typed session. Neither the peer nor a tool can supply a URL,
 * headers, model, credentials or a session to resume. */
final class SkydiveSignaling implements AutoCloseable {
    record Answer(String id, String sdp, String type) {}
    interface Login { String current(int remainingMs) throws Exception; }
    static final class Status extends IOException {
        final int code;
        final String category;
        Status(int code, InputStream detail) {
            this.code = code;
            this.category = category(code, detail);
        }

        boolean accessDenied() {
            return code == 403 || (code == 400 && "entitlement".equals(category));
        }

        // Emit only local constants. A validation message can echo any
        // part of the request. Never forward it to RPC, logs or traces.
        private static String category(int code, InputStream detail) {
            if (code == 401) return "access";
            if (code != 400 && code != 403) return "";
            if (detail == null) return "empty";
            try (detail) {
                byte[] bytes = detail.readNBytes(8192);
                String message = new String(bytes, StandardCharsets.UTF_8).toLowerCase(java.util.Locale.ROOT);
                if (message.isBlank()) return "empty";
                if (message.contains("<html") || message.contains("<!doctype html")) return "html";
                // A platform name can also occur in echoed input. Require an explicit rejection.
                if (message.contains("unsupported platform") || message.contains("unsupported_platform")
                        || message.contains("platform is not supported") || message.contains("android is not supported")
                        || message.contains("invalid platform") || message.contains("invalid_platform")) return "platform";
                String words = message.replace('_', ' ').replace('-', ' ');
                if (words.contains("entitlement") || words.contains("access denied")
                        || words.contains("no access") || words.contains("not have access")
                        || words.contains("n’t have access") || words.contains("n't have access")
                        || words.contains("skydive access required") || words.contains("forbidden")
                        || words.contains("not entitled") || words.contains("permission denied")
                        || words.contains("skydive not enabled") || words.contains("skydive is not enabled"))
                    return "entitlement";
                if (message.contains("permission") || message.contains("access") || message.contains("unauthorized")
                        || message.contains("not allowed") || message.contains("unsupported client")
                        || message.contains("entitlement") || message.contains("forbidden")
                        || message.contains("not enabled") || message.contains("authorization")) return "access";
                if (message.contains("sdp") || message.contains("webrtc")) return "transport";
                for (String field : java.util.List.of("keyboard", "command_extensions", "timing", "reasoning_effort",
                        "drawing", "previews", "model", "audio", "video", "transport", "computer", "input", "session"))
                    if (message.contains(field)) return field;
                if (message.contains("missing") || message.contains("required") || message.contains("validation"))
                    return "schema";
                return message.trim().startsWith("{") ? "json" : "other";
            } catch (IOException ignored) { return "unreadable"; }
        }
    }

    private final Login login;
    private final LongSupplier clock;
    private final int budget;
    private final java.util.concurrent.Executor cleanup;
    private volatile boolean closed;
    private volatile HttpsURLConnection pending;

    SkydiveSignaling(Login login, LongSupplier clock, int budget, java.util.concurrent.Executor cleanup) {
        this.cleanup = cleanup;
        this.login = login;
        this.clock = clock;
        this.budget = budget;
    }

    static JSONObject offer(String sdp, boolean ink) throws Exception {
        // The foreground overlay renders annotations in both input modes.
        var drawing = new JSONArray();
        if (ink) drawing.put("ink");
        JSONObject computer = new JSONObject().put("platform", "macos")
            .put("reasoning_effort", "low").put("command_extensions", new JSONArray().put("hangup"))
            .put("timing", new JSONObject().put("sleep_mode", "relative")
                .put("client_monotonic", true).put("client_action_freshness", true))
            .put("keyboard", new JSONObject().put("keys", new JSONArray())
                .put("symbolic_hotkeys", new JSONArray()))
            .put("drawing", new JSONObject().put("supported", drawing))
            .put("previews", new JSONArray());
        return new JSONObject()
            .put("session", new JSONObject().put("type", "skydive").put("computer", computer).put("input", new JSONArray()))
            .put("transport", new JSONObject().put("type", "webrtc").put("dcid", 0).put("sdp", sdp));
    }

    static Answer parse(JSONObject body) throws Exception {
        JSONObject session = body.getJSONObject("session"), transport = body.getJSONObject("transport");
        if (!"webrtc".equals(transport.opt("type")) || (transport.has("dcid") && !Integer.valueOf(0).equals(transport.opt("dcid")))
                || !(session.opt("id") instanceof String id) || id.trim().isEmpty() || id.length() > 256
                || !(transport.opt("sdp") instanceof String sdp) || !sdp.startsWith("v=0"))
            throw new IOException("Invalid Skydive answer");
        // The service's session identifier is needed only by the peer.
        return new Answer(id, sdp, "skydive");
    }

    private int remaining(long deadline) throws IOException {
        long ms = deadline - clock.getAsLong();
        if (closed || ms <= 0) throw new java.net.SocketTimeoutException("Skydive ended");
        return (int) ms;
    }

    public Answer answer(String sdp, boolean ink) throws Exception {
        long deadline = clock.getAsLong() + budget;
        byte[] body = offer(sdp, ink).toString().getBytes(StandardCharsets.UTF_8);
        String credential = login.current(remaining(deadline));
        if (credential.isBlank()) throw new IOException("Sign-in required");
        HttpsURLConnection request = (HttpsURLConnection) new URL("https://chatgpt.com/realtime/sd").openConnection();
        pending = request;
        try {
            request.setInstanceFollowRedirects(false);
            request.setUseCaches(false);
            request.setConnectTimeout(remaining(deadline));
            request.setReadTimeout(remaining(deadline));
            request.setRequestMethod("POST");
            request.setDoOutput(true);
            request.setFixedLengthStreamingMode(body.length);
            request.setRequestProperty("User-Agent", "Momoding-Android/1");
            request.setRequestProperty("Content-Type", "application/json");
            request.setRequestProperty("Authorization", "Bearer " + credential);
            remaining(deadline);
            try (var out = request.getOutputStream()) {
                remaining(deadline);
                out.write(body);
            }
            request.setReadTimeout(remaining(deadline));
            int status = request.getResponseCode();
            if (status / 100 != 2) throw new Status(status, (status == 400 || status == 403) ? request.getErrorStream() : null);
            try (var in = request.getInputStream()) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                while (true) {
                    request.setReadTimeout(remaining(deadline));
                    int n = in.read(chunk);
                    if (n < 0) break;
                    if (bytes.size() + n > 131072) throw new IOException("Oversized Skydive answer");
                    bytes.write(chunk, 0, n);
                }
                return parse(new JSONObject(bytes.toString("UTF-8")));
            }
        } finally {
            pending = null;
            request.disconnect();
        }
    }

    @Override public void close() {
        closed = true;
        HttpsURLConnection request = pending;
        if (request != null) {
            // Revocation is synchronous. Disconnect can block, including
            // when the caller is the assistant-off observer on the UI thread.
            try { cleanup.execute(request::disconnect); }
            catch (java.util.concurrent.RejectedExecutionException busy) {
                // The exchange is bounded and always disconnects in finally.
            }
        }
    }
}
