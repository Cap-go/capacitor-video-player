package com.capgo.videoplayer;

import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;

/**
 * Describes the resize button of the fullscreen player for each video resize mode.
 *
 * <p>The button cycles fit, fill (stretch) and zoom. Its icon shows the mode the next tap switches
 * to, so its accessibility label names that action and has to change with the mode.
 */
final class ResizeModeControl {

    /**
     * Narrowest landscape window (width / height) where the automatic mode stretches the video to fill it.
     * Below this the window is close to square (a foldable's inner screen, a tablet, split screen), and
     * filling it would visibly distort a 16:9 video, so the automatic mode keeps the aspect ratio.
     */
    static final float MIN_FILL_ASPECT_RATIO = 1.5f;

    private ResizeModeControl() {}

    /**
     * Mode applied automatically for a window of {@code widthDp} x {@code heightDp}, before the user
     * picks one with the resize button. Recomputed on every configuration change (rotation, fold, unfold).
     */
    static int automatic(int widthDp, int heightDp) {
        if (widthDp <= 0 || heightDp <= 0 || widthDp <= heightDp) {
            return AspectRatioFrameLayout.RESIZE_MODE_FIT;
        }
        float aspect = (float) widthDp / (float) heightDp;
        return aspect >= MIN_FILL_ASPECT_RATIO ? AspectRatioFrameLayout.RESIZE_MODE_FILL : AspectRatioFrameLayout.RESIZE_MODE_FIT;
    }

    /** Mode applied by the next tap on the resize button. */
    static int next(int mode) {
        if (mode == AspectRatioFrameLayout.RESIZE_MODE_FIT) {
            return AspectRatioFrameLayout.RESIZE_MODE_FILL;
        }
        if (mode == AspectRatioFrameLayout.RESIZE_MODE_FILL) {
            return AspectRatioFrameLayout.RESIZE_MODE_ZOOM;
        }
        return AspectRatioFrameLayout.RESIZE_MODE_FIT;
    }

    /** Icon shown on the resize button while {@code mode} is active. */
    static int iconRes(int mode) {
        if (mode == AspectRatioFrameLayout.RESIZE_MODE_FIT) {
            return R.drawable.ic_expand;
        }
        if (mode == AspectRatioFrameLayout.RESIZE_MODE_FILL) {
            return R.drawable.ic_zoom;
        }
        return R.drawable.ic_fit;
    }

    /** Content description naming what the next tap does while {@code mode} is active. */
    static int contentDescriptionRes(int mode) {
        int nextMode = next(mode);
        if (nextMode == AspectRatioFrameLayout.RESIZE_MODE_FILL) {
            return R.string.video_player_resize_to_fill;
        }
        if (nextMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM) {
            return R.string.video_player_resize_to_zoom;
        }
        return R.string.video_player_resize_to_fit;
    }
}
