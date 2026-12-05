package com.capgo.videoplayer;

import static org.junit.Assert.assertEquals;

import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;
import org.junit.Test;

public class ResizeModeControlTest {

    private static final int FIT = AspectRatioFrameLayout.RESIZE_MODE_FIT;
    private static final int FILL = AspectRatioFrameLayout.RESIZE_MODE_FILL;
    private static final int ZOOM = AspectRatioFrameLayout.RESIZE_MODE_ZOOM;

    @Test
    public void cyclesFitFillZoom() {
        assertEquals(FILL, ResizeModeControl.next(FIT));
        assertEquals(ZOOM, ResizeModeControl.next(FILL));
        assertEquals(FIT, ResizeModeControl.next(ZOOM));
    }

    @Test
    public void iconFollowsMode() {
        assertEquals(R.drawable.ic_expand, ResizeModeControl.iconRes(FIT));
        assertEquals(R.drawable.ic_zoom, ResizeModeControl.iconRes(FILL));
        assertEquals(R.drawable.ic_fit, ResizeModeControl.iconRes(ZOOM));
    }

    @Test
    public void contentDescriptionNamesTheNextTapAction() {
        assertEquals(R.string.video_player_resize_to_fill, ResizeModeControl.contentDescriptionRes(FIT));
        assertEquals(R.string.video_player_resize_to_zoom, ResizeModeControl.contentDescriptionRes(FILL));
        assertEquals(R.string.video_player_resize_to_fit, ResizeModeControl.contentDescriptionRes(ZOOM));
    }

    @Test
    public void automaticFitsPortraitWindows() {
        // Pixel 9 Pro Fold cover screen and a regular phone, portrait.
        assertEquals(FIT, ResizeModeControl.automatic(411, 923));
        assertEquals(FIT, ResizeModeControl.automatic(393, 852));
    }

    @Test
    public void automaticFillsWideLandscapeWindows() {
        // Phone in landscape: wide enough that filling barely changes a 16:9 video.
        assertEquals(FILL, ResizeModeControl.automatic(923, 411));
        assertEquals(FILL, ResizeModeControl.automatic(852, 393));
    }

    @Test
    public void automaticKeepsAspectRatioOnNearSquareLandscapeWindows() {
        // Unfolded inner screen rotated to landscape and a tablet: filling would distort the video.
        assertEquals(FIT, ResizeModeControl.automatic(884, 841));
        assertEquals(FIT, ResizeModeControl.automatic(1280, 880));
    }

    @Test
    public void automaticFallsBackToFitWithoutASize() {
        assertEquals(FIT, ResizeModeControl.automatic(0, 0));
    }
}
