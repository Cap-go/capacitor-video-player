package com.capgo.videoplayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VideoPlayerSurfaceProducerTest {

    @Test
    public void producerAndProviderIdentifiersMatchSpec() {
        VideoPlayerSurfaceProducer producer = new VideoPlayerSurfaceProducer(null);
        assertEquals("video-player", producer.getProducerType());
        assertEquals("video-player-view", VideoPlayerNativeViewProvider.getShared().getViewType());
    }

    @Test
    public void parseBoolHandlesTruthyAndDefaults() {
        assertTrue(VideoPlayerSurfaceProducer.parseBool("true", false));
        assertTrue(VideoPlayerSurfaceProducer.parseBool("1", false));
        assertTrue(VideoPlayerSurfaceProducer.parseBool("yes", false));
        assertFalse(VideoPlayerSurfaceProducer.parseBool("false", true));
        assertFalse(VideoPlayerSurfaceProducer.parseBool("0", true));
        assertTrue(VideoPlayerSurfaceProducer.parseBool(null, true));
        assertFalse(VideoPlayerSurfaceProducer.parseBool("", false));
    }

    @Test
    public void clampVolumeAndRateStayInBounds() {
        assertEquals(0.0f, VideoPlayerSurfaceProducer.clampVolume(-0.5f), 0.0001f);
        assertEquals(0.5f, VideoPlayerSurfaceProducer.clampVolume(0.5f), 0.0001f);
        assertEquals(1.0f, VideoPlayerSurfaceProducer.clampVolume(2.0f), 0.0001f);
        assertEquals(1.0f, VideoPlayerSurfaceProducer.clampVolume(Float.NaN), 0.0001f);

        assertEquals(0.1f, VideoPlayerSurfaceProducer.clampRate(0.01f), 0.0001f);
        assertEquals(1.5f, VideoPlayerSurfaceProducer.clampRate(1.5f), 0.0001f);
        assertEquals(4.0f, VideoPlayerSurfaceProducer.clampRate(10.0f), 0.0001f);
        assertEquals(1.0f, VideoPlayerSurfaceProducer.clampRate(Float.POSITIVE_INFINITY), 0.0001f);
    }

    @Test
    public void parseHeadersHandlesInvalidInputSafely() {
        org.junit.Assert.assertEquals(java.util.Collections.emptyMap(), VideoPlayerSurfaceProducer.parseHeaders("{}"));
        assertNull(VideoPlayerSurfaceProducer.parseHeaders(null));
        assertNull(VideoPlayerSurfaceProducer.parseHeaders(""));
        assertNull(VideoPlayerSurfaceProducer.parseHeaders("not-json"));
    }
}
