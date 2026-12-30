package com.capgo.videoplayer;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import app.capgo.nativesurface.core.NativeViewProvider;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.PlaybackParameters;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory;
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;
import com.google.android.exoplayer2.ui.StyledPlayerView;
import com.google.android.exoplayer2.upstream.DefaultDataSource;
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mode B {@link NativeViewProvider} ({@code video-player-view}) hosting a real Android ExoPlayer
 * {@link StyledPlayerView} (supporting Widevine DRM and native playback controls) via
 * {@code @capgo/capacitor-native-surface}.
 */
public final class VideoPlayerNativeViewProvider implements NativeViewProvider {

    public static final String VIEW_TYPE = "video-player-view";

    private static final VideoPlayerNativeViewProvider SHARED = new VideoPlayerNativeViewProvider();

    private static final class MountedEntry {

        final ExoPlayer player;
        final StyledPlayerView playerView;
        float volume;
        boolean muted;
        float rate;

        MountedEntry(ExoPlayer player, StyledPlayerView playerView, float volume, boolean muted, float rate) {
            this.player = player;
            this.playerView = playerView;
            this.volume = volume;
            this.muted = muted;
            this.rate = rate;
        }
    }

    private final ConcurrentHashMap<String, MountedEntry> activeViews = new ConcurrentHashMap<>();

    private VideoPlayerNativeViewProvider() {}

    @NonNull
    public static VideoPlayerNativeViewProvider getShared() {
        return SHARED;
    }

    @NonNull
    @Override
    public String getViewType() {
        return VIEW_TYPE;
    }

    @NonNull
    @Override
    public View createView(@NonNull Context context, @NonNull String surfaceId, @NonNull Map<String, String> options) {
        MountedEntry previous = activeViews.remove(surfaceId);
        if (previous != null) {
            releaseEntry(previous);
        }

        String url = options.get("url") != null ? options.get("url") : "";
        boolean autoplay = VideoPlayerSurfaceProducer.parseBool(options.get("autoplay"), true);
        String loopRaw = options.containsKey("loop") ? options.get("loop") : options.get("loopOnEnd");
        boolean loop = VideoPlayerSurfaceProducer.parseBool(loopRaw, false);
        boolean showControls = VideoPlayerSurfaceProducer.parseBool(options.get("showControls"), true);
        boolean muted = VideoPlayerSurfaceProducer.parseBool(options.get("muted"), false);
        float volume = VideoPlayerSurfaceProducer.clampVolume(VideoPlayerSurfaceProducer.parseFloat(options.get("volume"), 1.0f));
        float rate = VideoPlayerSurfaceProducer.clampRate(VideoPlayerSurfaceProducer.parseFloat(options.get("rate"), 1.0f));
        Map<String, String> headers = VideoPlayerSurfaceProducer.parseHeaders(options.get("headers"));
        String widevineLicenseUrl = options.get("widevineLicenseUrl");
        String resizeMode = options.containsKey("resizeMode") ? options.get("resizeMode") : options.get("videoGravity");

        ExoPlayer.Builder builder = new ExoPlayer.Builder(context);
        if (headers != null && !headers.isEmpty()) {
            DefaultHttpDataSource.Factory httpFactory = new DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setDefaultRequestProperties(headers);
            DefaultDataSource.Factory dataSourceFactory = new DefaultDataSource.Factory(context, httpFactory);
            builder.setMediaSourceFactory(new DefaultMediaSourceFactory(dataSourceFactory));
        }

        ExoPlayer exoPlayer = builder.build();
        exoPlayer.setRepeatMode(loop ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
        exoPlayer.setVolume(muted ? 0.0f : volume);
        exoPlayer.setPlaybackParameters(new PlaybackParameters(rate));

        StyledPlayerView playerView = new StyledPlayerView(context);
        playerView.setBackgroundColor(Color.BLACK);
        playerView.setUseController(showControls);
        playerView.setResizeMode(parseResizeMode(resizeMode));
        playerView.setPlayer(exoPlayer);

        if (!url.isEmpty()) {
            MediaItem item = VideoPlayerSurfaceProducer.buildMediaItem(url, widevineLicenseUrl);
            exoPlayer.setMediaItem(item);
            exoPlayer.prepare();
            exoPlayer.setPlayWhenReady(autoplay);
        }

        activeViews.put(surfaceId, new MountedEntry(exoPlayer, playerView, volume, muted, rate));
        return playerView;
    }

    @Override
    public void destroyView(@NonNull String surfaceId, @NonNull View view) {
        MountedEntry entry = activeViews.remove(surfaceId);
        if (entry != null) {
            releaseEntry(entry);
        } else if (view instanceof StyledPlayerView styledPlayerView) {
            Player existing = styledPlayerView.getPlayer();
            styledPlayerView.setPlayer(null);
            if (existing != null) {
                existing.stop();
                existing.release();
            }
        }
    }

    public boolean hasView(@Nullable String surfaceId) {
        return surfaceId != null && activeViews.containsKey(surfaceId);
    }

    public boolean isPlaying(@NonNull String surfaceId) {
        MountedEntry entry = activeViews.get(surfaceId);
        return entry != null && entry.player.isPlaying();
    }

    public boolean play(@NonNull String surfaceId) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return false;
        entry.player.setPlaybackParameters(new PlaybackParameters(entry.rate));
        entry.player.setPlayWhenReady(true);
        entry.player.play();
        return true;
    }

    public boolean pause(@NonNull String surfaceId) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return false;
        entry.player.setPlayWhenReady(false);
        entry.player.pause();
        return true;
    }

    public double getDuration(@NonNull String surfaceId) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return 0.0;
        long durationMs = entry.player.getDuration();
        return durationMs == C.TIME_UNSET || durationMs < 0 ? 0.0 : durationMs / 1000.0;
    }

    public double getCurrentTime(@NonNull String surfaceId) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return 0.0;
        return Math.max(0.0, entry.player.getCurrentPosition() / 1000.0);
    }

    public boolean setCurrentTime(@NonNull String surfaceId, double seconds) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return false;
        double safe = Double.isFinite(seconds) ? Math.max(0.0, seconds) : 0.0;
        entry.player.seekTo(Math.round(safe * 1000.0));
        return true;
    }

    public float getVolume(@NonNull String surfaceId) {
        MountedEntry entry = activeViews.get(surfaceId);
        return entry != null ? entry.volume : 0.0f;
    }

    public boolean setVolume(@NonNull String surfaceId, float volume) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return false;
        entry.volume = VideoPlayerSurfaceProducer.clampVolume(volume);
        if (!entry.muted) {
            entry.player.setVolume(entry.volume);
        }
        return true;
    }

    public boolean getMuted(@NonNull String surfaceId) {
        MountedEntry entry = activeViews.get(surfaceId);
        return entry != null && entry.muted;
    }

    public boolean setMuted(@NonNull String surfaceId, boolean muted) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return false;
        entry.muted = muted;
        entry.player.setVolume(muted ? 0.0f : entry.volume);
        return true;
    }

    public float getRate(@NonNull String surfaceId) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return 1.0f;
        return entry.player.getPlaybackParameters().speed;
    }

    public boolean setRate(@NonNull String surfaceId, float rate) {
        MountedEntry entry = activeViews.get(surfaceId);
        if (entry == null) return false;
        entry.rate = VideoPlayerSurfaceProducer.clampRate(rate);
        entry.player.setPlaybackParameters(new PlaybackParameters(entry.rate));
        return true;
    }

    public void pauseAll() {
        for (MountedEntry entry : activeViews.values()) {
            entry.player.setPlayWhenReady(false);
            entry.player.pause();
        }
    }

    private static void releaseEntry(@NonNull MountedEntry entry) {
        try {
            entry.playerView.setPlayer(null);
            entry.player.stop();
            entry.player.release();
        } catch (Throwable ignored) {}
    }

    private static int parseResizeMode(@Nullable String raw) {
        if (raw == null) return AspectRatioFrameLayout.RESIZE_MODE_FIT;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "cover", "zoom", "resizeaspectfill" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM;
            case "fill", "stretch", "resize" -> AspectRatioFrameLayout.RESIZE_MODE_FILL;
            default -> AspectRatioFrameLayout.RESIZE_MODE_FIT;
        };
    }
}
