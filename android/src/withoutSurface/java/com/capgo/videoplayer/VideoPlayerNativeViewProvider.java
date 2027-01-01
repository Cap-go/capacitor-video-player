package com.capgo.videoplayer;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Built without Native Surface: no same-layer views exist, so {@link #hasView} is always false. */
final class VideoPlayerNativeViewProvider {

    private static final VideoPlayerNativeViewProvider SHARED = new VideoPlayerNativeViewProvider();

    private VideoPlayerNativeViewProvider() {}

    @NonNull
    static VideoPlayerNativeViewProvider getShared() {
        return SHARED;
    }

    boolean hasView(@Nullable String surfaceId) {
        return false;
    }

    boolean isPlaying(@NonNull String surfaceId) {
        return false;
    }

    boolean play(@NonNull String surfaceId) {
        return false;
    }

    boolean pause(@NonNull String surfaceId) {
        return false;
    }

    double getDuration(@NonNull String surfaceId) {
        return 0.0;
    }

    double getCurrentTime(@NonNull String surfaceId) {
        return 0.0;
    }

    boolean setCurrentTime(@NonNull String surfaceId, double seconds) {
        return false;
    }

    float getVolume(@NonNull String surfaceId) {
        return 0.0f;
    }

    boolean setVolume(@NonNull String surfaceId, float volume) {
        return false;
    }

    boolean getMuted(@NonNull String surfaceId) {
        return false;
    }

    boolean setMuted(@NonNull String surfaceId, boolean muted) {
        return false;
    }

    float getRate(@NonNull String surfaceId) {
        return 1.0f;
    }

    boolean setRate(@NonNull String surfaceId, float rate) {
        return false;
    }

    boolean pauseAll() {
        return false;
    }
}
