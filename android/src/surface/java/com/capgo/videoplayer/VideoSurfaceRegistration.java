package com.capgo.videoplayer;

import android.content.Context;
import app.capgo.nativesurface.core.NativeSurfaceProducerFactory;
import app.capgo.nativesurface.core.NativeSurfaceRegistry;
import app.capgo.nativesurface.plugin.CapacitorNativeSurfacePlugin;
import com.getcapacitor.Bridge;

final class VideoSurfaceRegistration {

    private VideoSurfaceRegistration() {}

    static void register(Context context, Bridge bridge) {
        // Apps turn this on with plugins.VideoPlayer.nativeSurface; they never register NativeSurface themselves.
        // Same as CapacitorNativeSurfacePlugin.ensureRegistered (Native Surface 9.1.0+), written out so it also
        // compiles when an app still links an older 9.0.x Native Surface.
        if (bridge != null && bridge.getPlugin("NativeSurface") == null) {
            bridge.registerPlugin(CapacitorNativeSurfacePlugin.class);
        }
        NativeSurfaceRegistry.registerProducer(
            VideoPlayerSurfaceProducer.PRODUCER_TYPE,
            (NativeSurfaceProducerFactory) () -> new VideoPlayerSurfaceProducer(context)
        );
        NativeSurfaceRegistry.registerViewProvider(VideoPlayerNativeViewProvider.getShared());
    }
}
