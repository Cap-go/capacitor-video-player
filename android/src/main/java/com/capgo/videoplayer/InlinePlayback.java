package com.capgo.videoplayer;

import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.audio.AudioAttributes;
import java.util.HashSet;
import java.util.Set;

// Both inline modes create, control and release their players on the main thread.
final class InlinePlayback {

    private static final Set<ExoPlayer> players = new HashSet<>();
    private static final Set<ExoPlayer> pausedByActivity = new HashSet<>();
    private static boolean backgrounded;

    private InlinePlayback() {}

    static void setPlaying(ExoPlayer player, boolean play) {
        players.add(player);
        if (play && backgrounded) pausedByActivity.add(player);
        else pausedByActivity.remove(player);
        player.setPlayWhenReady(play && !backgrounded);
    }

    static void forget(ExoPlayer player) {
        players.remove(player);
        pausedByActivity.remove(player);
    }

    static void onPause() {
        backgrounded = true;
        for (ExoPlayer player : players) {
            // Include buffering players so they cannot start playing in the background.
            int state = player.getPlaybackState();
            if (player.getPlayWhenReady() && (state == Player.STATE_READY || state == Player.STATE_BUFFERING)) {
                pausedByActivity.add(player);
                player.pause();
            }
        }
    }

    static void onResume() {
        backgrounded = false;
        for (ExoPlayer player : pausedByActivity) {
            player.play();
        }
        pausedByActivity.clear();
    }

    static void setVolume(ExoPlayer player, float volume) {
        boolean wasAudible = player.getVolume() > 0.0f;
        boolean audible = volume > 0.0f;
        if (wasAudible != audible) player.setAudioAttributes(AudioAttributes.DEFAULT, audible);
        player.setVolume(volume);
    }
}
