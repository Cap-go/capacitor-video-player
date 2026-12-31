package com.capgo.videoplayer;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Surface;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import app.capgo.nativesurface.core.NativeSurfaceConfig;
import app.capgo.nativesurface.core.NativeSurfaceManager;
import app.capgo.nativesurface.core.NativeSurfaceProducer;
import app.capgo.nativesurface.core.SurfaceInputEvent;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.PlaybackParameters;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.audio.AudioAttributes;
import com.google.android.exoplayer2.video.VideoFrameMetadataListener;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import okhttp3.HttpUrl;
import org.json.JSONObject;

/**
 * Mode A GPU-to-Canvas inline video producer ({@code video-player}) for {@code @capgo/capacitor-native-surface}.
 * Binds {@link ExoPlayer} directly to the hardware MediaCodec {@code inputSurface} with zero pixel copy.
 */
public class VideoPlayerSurfaceProducer implements NativeSurfaceProducer {

    // Accessed only on the main looper, like the players themselves.
    private static final java.util.Set<VideoPlayerSurfaceProducer> activeProducers = new java.util.HashSet<>();

    static boolean pauseAll() {
        for (VideoPlayerSurfaceProducer producer : activeProducers) {
            if (producer.player != null) InlinePlayback.setPlaying(producer.player, false);
        }
        return !activeProducers.isEmpty();
    }

    private static final String TAG = "VideoPlayerSurface";
    public static final String PRODUCER_TYPE = "video-player";

    @Nullable
    private final Context initialContext;

    @Nullable
    private Handler mainHandler;

    private final AtomicBoolean running = new AtomicBoolean(false);

    @Nullable
    private volatile ExoPlayer player;

    @Nullable
    private volatile Surface inputSurface;

    @Nullable
    private volatile Function0<Unit> onFrameSubmitted;

    @NonNull
    private volatile String currentUrl = "";

    @Nullable
    private volatile Map<String, String> currentHeaders;

    @Nullable
    private volatile String currentWidevineLicenseUrl;

    private volatile float currentVolume = 1.0f;
    private volatile boolean isMuted = false;
    private volatile float currentRate = 1.0f;
    private volatile boolean loopOnEnd = false;

    public VideoPlayerSurfaceProducer(@Nullable Context context) {
        this.initialContext = context != null ? context.getApplicationContext() : null;
    }

    @NonNull
    @Override
    public String getProducerType() {
        return PRODUCER_TYPE;
    }

    @Override
    public void start(@NonNull NativeSurfaceConfig config, @NonNull Surface inputSurface, @NonNull Function0<Unit> onFrameSubmitted) {
        stop();

        Map<String, String> options = config.getOptions();
        this.inputSurface = inputSurface;
        this.onFrameSubmitted = onFrameSubmitted;
        this.currentUrl = options.get("url") != null ? options.get("url") : "";
        this.currentHeaders = parseHeaders(options.get("headers"));
        this.currentWidevineLicenseUrl = options.get("widevineLicenseUrl");
        this.currentVolume = clampVolume(parseFloat(options.get("volume"), 1.0f));
        this.isMuted = parseBool(options.get("muted"), false);
        this.currentRate = clampRate(parseFloat(options.get("rate"), 1.0f));
        String loopRaw = options.containsKey("loop") ? options.get("loop") : options.get("loopOnEnd");
        this.loopOnEnd = parseBool(loopRaw, false);
        final boolean autoplay = parseBool(options.get("autoplay"), true);

        this.running.set(true);

        runOnMainAsync(() -> {
            if (!running.get()) {
                return;
            }
            Context ctx = resolveContext();
            if (ctx == null) {
                Log.e(TAG, "Unable to resolve Android Context for VideoPlayerSurfaceProducer");
                return;
            }
            buildAndStartPlayerOnMain(ctx, inputSurface, onFrameSubmitted, currentUrl, currentHeaders, currentWidevineLicenseUrl, autoplay);
        });
    }

    @Override
    public void stop() {
        running.set(false);
        runOnMainSync(() -> {
            activeProducers.remove(this);
            ExoPlayer active = player;
            player = null;
            if (active != null) {
                try {
                    InlinePlayback.forget(active);
                    active.clearVideoFrameMetadataListener(frameMetadataListener);
                    active.clearVideoSurface();
                    active.stop();
                    active.release();
                } catch (Throwable t) {
                    Log.w(TAG, "Error releasing ExoPlayer", t);
                }
            }
            inputSurface = null;
            onFrameSubmitted = null;
        });
    }

    @Override
    public void handleInput(@NonNull SurfaceInputEvent event) {
        // Inline canvas playback leaves touch interactions to web controls overlaid on the canvas.
    }

    @Nullable
    @Override
    public Map<String, Object> handleCommand(@NonNull String command, @NonNull Map<String, String> payload) {
        return switch (command) {
            case "play" -> handlePlayCommand();
            case "pause" -> handlePauseCommand();
            case "seek" -> handleSeekCommand(payload);
            case "setVolume" -> handleSetVolumeCommand(payload);
            case "setMuted" -> handleSetMutedCommand(payload);
            case "setRate" -> handleSetRateCommand(payload);
            case "load" -> handleLoadCommand(payload);
            case "getState" -> handleGetStateCommand();
            default -> null;
        };
    }

    private final VideoFrameMetadataListener frameMetadataListener = (presentationTimeUs, releaseTimeNs, format, mediaFormat) -> {
        Function0<Unit> callback = onFrameSubmitted;
        if (running.get() && callback != null) {
            callback.invoke();
        }
    };

    private void buildAndStartPlayerOnMain(
        @NonNull Context ctx,
        @NonNull Surface targetSurface,
        @NonNull Function0<Unit> frameCallback,
        @NonNull String url,
        @Nullable Map<String, String> headers,
        @Nullable String widevineLicenseUrl,
        boolean autoplay
    ) {
        ExoPlayer.Builder builder = new ExoPlayer.Builder(ctx);
        if (headers != null && !headers.isEmpty()) {
            builder.setMediaSourceFactory(SurfaceMediaSource.create(ctx, url, headers));
        }

        ExoPlayer exoPlayer = builder.build();
        exoPlayer.setAudioAttributes(AudioAttributes.DEFAULT, !isMuted && currentVolume > 0.0f);
        exoPlayer.setVideoSurface(targetSurface);
        exoPlayer.setVideoFrameMetadataListener(frameMetadataListener);
        exoPlayer.setRepeatMode(loopOnEnd ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
        exoPlayer.setVolume(isMuted ? 0.0f : currentVolume);
        exoPlayer.setPlaybackParameters(new PlaybackParameters(currentRate));

        this.player = exoPlayer;
        activeProducers.add(this);
        this.onFrameSubmitted = frameCallback;

        if (!url.isEmpty()) {
            MediaItem item = buildMediaItem(url, widevineLicenseUrl);
            exoPlayer.setMediaItem(item);
            exoPlayer.prepare();
            InlinePlayback.setPlaying(exoPlayer, autoplay);
        }
    }

    private Map<String, Object> handlePlayCommand() {
        runOnMainAsync(() -> {
            ExoPlayer active = player;
            if (active != null && running.get()) {
                active.setPlaybackParameters(new PlaybackParameters(currentRate));
                InlinePlayback.setPlaying(active, true);
            }
        });
        Map<String, Object> res = new HashMap<>();
        res.put("playing", true);
        res.put("rate", (double) currentRate);
        return res;
    }

    private Map<String, Object> handlePauseCommand() {
        runOnMainAsync(() -> {
            ExoPlayer active = player;
            if (active != null && running.get()) {
                InlinePlayback.setPlaying(active, false);
            }
        });
        return Collections.singletonMap("playing", false);
    }

    private Map<String, Object> handleSeekCommand(@NonNull Map<String, String> payload) {
        String raw = payload.get("seconds");
        if (raw == null) raw = payload.get("time");
        if (raw == null) raw = payload.get("seektime");
        double seconds = Math.max(0.0, parseDouble(raw, 0.0));
        final long targetMs = Math.round(seconds * 1000.0);

        runOnMainAsync(() -> {
            ExoPlayer active = player;
            if (active != null && running.get()) {
                active.seekTo(targetMs);
            }
        });
        return Collections.singletonMap("seconds", seconds);
    }

    private Map<String, Object> handleSetVolumeCommand(@NonNull Map<String, String> payload) {
        float volume = clampVolume(parseFloat(payload.get("volume"), 1.0f));
        currentVolume = volume;
        runOnMainAsync(() -> {
            ExoPlayer active = player;
            if (active != null && running.get()) {
                InlinePlayback.setVolume(active, isMuted ? 0.0f : volume);
            }
        });
        return Collections.singletonMap("volume", (double) volume);
    }

    private Map<String, Object> handleSetMutedCommand(@NonNull Map<String, String> payload) {
        boolean muted = parseBool(payload.get("muted"), false);
        isMuted = muted;
        runOnMainAsync(() -> {
            ExoPlayer active = player;
            if (active != null && running.get()) {
                InlinePlayback.setVolume(active, muted ? 0.0f : currentVolume);
            }
        });
        return Collections.singletonMap("muted", muted);
    }

    private Map<String, Object> handleSetRateCommand(@NonNull Map<String, String> payload) {
        float rate = clampRate(parseFloat(payload.get("rate"), 1.0f));
        currentRate = rate;
        runOnMainAsync(() -> {
            ExoPlayer active = player;
            if (active != null && running.get()) {
                active.setPlaybackParameters(new PlaybackParameters(rate));
            }
        });
        return Collections.singletonMap("rate", (double) rate);
    }

    private synchronized Map<String, Object> handleLoadCommand(@NonNull Map<String, String> payload) {
        String url = payload.get("url") != null ? payload.get("url") : "";
        boolean autoplay = parseBool(payload.get("autoplay"), true);
        Map<String, String> nextHeaders = parseHeaders(payload.get("headers"));
        String nextWidevine = payload.get("widevineLicenseUrl");

        boolean rebuild = currentHeaders != null || nextHeaders != null;
        if (payload.containsKey("headers") || !SurfaceMediaSource.sameOrigin(HttpUrl.parse(currentUrl), HttpUrl.parse(url))) {
            currentHeaders = nextHeaders;
        }
        currentUrl = url;
        if (nextWidevine != null) {
            currentWidevineLicenseUrl = nextWidevine;
        }

        final Map<String, String> resolvedHeaders = currentHeaders;
        final String resolvedWidevine = currentWidevineLicenseUrl;

        runOnMainAsync(() -> {
            if (!running.get()) {
                return;
            }
            if (rebuild && inputSurface != null && onFrameSubmitted != null) {
                Context ctx = resolveContext();
                if (ctx != null) {
                    ExoPlayer previous = player;
                    player = null;
                    if (previous != null) {
                        InlinePlayback.forget(previous);
                        previous.clearVideoFrameMetadataListener(frameMetadataListener);
                        previous.clearVideoSurface();
                        previous.stop();
                        previous.release();
                    }
                    buildAndStartPlayerOnMain(ctx, inputSurface, onFrameSubmitted, url, resolvedHeaders, resolvedWidevine, autoplay);
                    return;
                }
            }
            ExoPlayer active = player;
            if (active != null && !url.isEmpty()) {
                MediaItem item = buildMediaItem(url, resolvedWidevine);
                active.setMediaItem(item);
                active.prepare();
                InlinePlayback.setPlaying(active, autoplay);
            }
        });

        Map<String, Object> res = new HashMap<>();
        res.put("url", url);
        res.put("loaded", !url.isEmpty());
        return res;
    }

    private Map<String, Object> handleGetStateCommand() {
        AtomicReference<Map<String, Object>> resultRef = new AtomicReference<>();
        runOnMainSync(() -> {
            Map<String, Object> state = new HashMap<>();
            ExoPlayer active = player;
            if (active == null) {
                state.put("playing", false);
                state.put("currentTime", 0.0);
                state.put("duration", 0.0);
                state.put("volume", (double) currentVolume);
                state.put("muted", isMuted);
                state.put("rate", (double) currentRate);
                state.put("url", currentUrl);
                state.put("ready", false);
            } else {
                long durationMs = active.getDuration();
                double durationSec = durationMs == C.TIME_UNSET || durationMs < 0 ? 0.0 : durationMs / 1000.0;
                double currentSec = Math.max(0.0, active.getCurrentPosition() / 1000.0);
                state.put("playing", active.isPlaying());
                state.put("currentTime", currentSec);
                state.put("duration", durationSec);
                state.put("volume", (double) currentVolume);
                state.put("muted", isMuted);
                state.put("rate", (double) active.getPlaybackParameters().speed);
                state.put("url", currentUrl);
                state.put("ready", active.getPlaybackState() == Player.STATE_READY);
            }
            resultRef.set(state);
        });
        Map<String, Object> state = resultRef.get();
        return state != null ? state : Collections.emptyMap();
    }

    @Nullable
    private Context resolveContext() {
        if (initialContext != null) {
            return initialContext;
        }
        return NativeSurfaceManager.getApplicationContext();
    }

    private synchronized Handler getMainHandler() {
        if (mainHandler == null) {
            mainHandler = new Handler(Looper.getMainLooper());
        }
        return mainHandler;
    }

    private void runOnMainAsync(@NonNull Runnable task) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
        } else {
            getMainHandler().post(task);
        }
    }

    private void runOnMainSync(@NonNull Runnable task) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        getMainHandler().post(() -> {
            try {
                task.run();
            } finally {
                latch.countDown();
            }
        });
        try {
            latch.await(1500, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static MediaItem buildMediaItem(@NonNull String url, @Nullable String widevineLicenseUrl) {
        Uri uri = Uri.parse(url);
        MediaItem.Builder builder = new MediaItem.Builder().setUri(uri);
        if (widevineLicenseUrl != null && !widevineLicenseUrl.isEmpty()) {
            MediaItem.DrmConfiguration drmConfig = new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                .setLicenseUri(widevineLicenseUrl)
                .build();
            builder.setDrmConfiguration(drmConfig);
        }
        return builder.build();
    }

    @Nullable
    static Map<String, String> parseHeaders(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            JSONObject obj = new JSONObject(raw);
            Map<String, String> headers = new HashMap<>();
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                headers.put(key, obj.optString(key, ""));
            }
            return headers;
        } catch (Throwable ignored) {
            return null;
        }
    }

    static boolean parseBool(@Nullable String raw, boolean defaultValue) {
        if (raw == null || raw.trim().isEmpty()) {
            return defaultValue;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        return "true".equals(normalized) || "1".equals(normalized) || "yes".equals(normalized);
    }

    static float parseFloat(@Nullable String raw, float defaultValue) {
        if (raw == null || raw.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            float parsed = Float.parseFloat(raw.trim());
            return Float.isFinite(parsed) ? parsed : defaultValue;
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    static double parseDouble(@Nullable String raw, double defaultValue) {
        if (raw == null || raw.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            double parsed = Double.parseDouble(raw.trim());
            return Double.isFinite(parsed) ? parsed : defaultValue;
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    static float clampVolume(float volume) {
        if (!Float.isFinite(volume)) return 1.0f;
        return Math.max(0.0f, Math.min(1.0f, volume));
    }

    static float clampRate(float rate) {
        if (!Float.isFinite(rate)) return 1.0f;
        return Math.max(0.1f, Math.min(4.0f, rate));
    }
}
