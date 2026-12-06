package com.capgo.videoplayer;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.PictureInPictureParams;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.support.v4.media.session.MediaSessionCompat;
import android.util.Log;
import android.util.Rational;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.RequiresApi;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;
import androidx.mediarouter.app.MediaRouteButton;
import androidx.mediarouter.media.MediaControlIntent;
import androidx.mediarouter.media.MediaRouteSelector;
import androidx.mediarouter.media.MediaRouter;
import com.capgo.videoplayer.Notifications.NotificationCenter;
import com.getcapacitor.JSObject;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.DefaultLoadControl;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.Format;
import com.google.android.exoplayer2.LoadControl;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.MediaMetadata;
import com.google.android.exoplayer2.PlaybackParameters;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.Tracks;
import com.google.android.exoplayer2.audio.AudioAttributes;
import com.google.android.exoplayer2.ext.cast.CastPlayer;
import com.google.android.exoplayer2.ext.cast.DefaultMediaItemConverter;
import com.google.android.exoplayer2.ext.cast.MediaItemConverter;
import com.google.android.exoplayer2.ext.cast.SessionAvailabilityListener;
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.source.MergingMediaSource;
import com.google.android.exoplayer2.source.ProgressiveMediaSource;
import com.google.android.exoplayer2.source.SingleSampleMediaSource;
import com.google.android.exoplayer2.source.dash.DashMediaSource;
import com.google.android.exoplayer2.source.hls.HlsMediaSource;
import com.google.android.exoplayer2.source.smoothstreaming.SsMediaSource;
import com.google.android.exoplayer2.trackselection.AdaptiveTrackSelection;
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector;
import com.google.android.exoplayer2.trackselection.ExoTrackSelection;
import com.google.android.exoplayer2.trackselection.TrackSelector;
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;
import com.google.android.exoplayer2.ui.CaptionStyleCompat;
import com.google.android.exoplayer2.ui.DefaultTimeBar;
import com.google.android.exoplayer2.ui.PlayerControlView;
import com.google.android.exoplayer2.ui.StyledPlayerView;
import com.google.android.exoplayer2.ui.SubtitleView;
import com.google.android.exoplayer2.upstream.DataSource;
import com.google.android.exoplayer2.upstream.DefaultBandwidthMeter;
import com.google.android.exoplayer2.upstream.DefaultDataSourceFactory;
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource;
import com.google.android.exoplayer2.util.MimeTypes;
import com.google.android.exoplayer2.util.Util;
import com.google.android.gms.cast.MediaInfo;
import com.google.android.gms.cast.MediaQueueItem;
import com.google.android.gms.cast.MediaTrack;
import com.google.android.gms.cast.framework.CastButtonFactory;
import com.google.android.gms.cast.framework.CastContext;
import com.google.android.gms.cast.framework.CastState;
import com.google.android.gms.cast.framework.CastStateListener;
import com.google.android.gms.common.images.WebImage;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Formatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.json.JSONException;
import org.json.JSONObject;

public class FullscreenExoPlayerFragment extends Fragment {

    public String videoPath;
    public String chromecastUrl;
    public Float videoRate;
    public String playerId;
    public List<VideoSubtitleTrack> subtitleTracks;
    public List<VideoChapter> chapters = new ArrayList<>();
    public String subTitle;
    public String language;
    public JSObject subTitleOptions;
    public JSObject headers;
    public Boolean isTV;
    public Boolean isInternal;
    public Long videoId;
    public Boolean exitOnEnd;
    public Boolean loopOnEnd;
    public Boolean pipEnabled;
    public Boolean bkModeEnabled;
    public Boolean showControls;
    public String displayMode = "all";
    public String title;
    public String smallTitle;
    public String accentColor;
    public Boolean chromecast;
    public String artwork;
    public JSObject drmOptions;

    private static final String TAG = FullscreenExoPlayerFragment.class.getName();
    private static final Rational DEFAULT_PIP_ASPECT_RATIO = new Rational(16, 9);
    // Android PiP aspect ratio must stay within [100/239, 239/100].
    private static final Rational MIN_PIP_ASPECT_RATIO = new Rational(100, 239);
    private static final Rational MAX_PIP_ASPECT_RATIO = new Rational(239, 100);
    public static final long UNKNOWN_TIME = -1L;
    private final List<String> supportedFormat = Arrays.asList(new String[] {
        "mp4",
        "webm",
        "ogv",
        "3gp",
        "flv",
        "dash",
        "mpd",
        "m3u8",
        "ism",
        "ytube",
        ""
    });
    private Player.Listener listener;
    private StyledPlayerView styledPlayerView;
    private String vType = null;
    private static ExoPlayer player;
    private boolean playWhenReady = true;
    private boolean firstReadyToPlay = true;
    private boolean isEnded = false;
    private int currentWindow = 0;
    private long playbackPosition = 0;
    private Uri uri = null;
    private Uri sturi = null;
    private List<Uri> subtitleUris = new ArrayList<>();
    private List<String> subtitleLanguages = new ArrayList<>();
    private ProgressBar Pbar;
    private View view;
    private ImageButton closeBtn;
    private ImageButton chaptersBtn;
    private ImageButton pipBtn;
    private ImageButton resizeBtn;
    private ConstraintLayout constLayout;
    private LinearLayout linearLayout;
    private TextView header_tv;
    private TextView header_below;
    private static ImageView cast_image;
    private DefaultTimeBar exo_progress;
    private TextView exo_position;
    private TextView exo_duration;
    private TextView exo_label_separation;
    private TextView live_text;
    private Context context;
    private boolean isMuted = false;
    private float curVolume = (float) 0.5;
    private String stForeColor = "";
    private String stBackColor = "";
    private Integer stFontSize = 16;
    private boolean isInPictureInPictureMode = false;
    private DefaultTrackSelector trackSelector;
    // Current playback position (in milliseconds).
    private int mCurrentPosition;
    private int mDuration;
    private static final int videoStep = 10000;
    private boolean isCastSession = false;

    // Tag for the instance state bundle.
    private static final String PLAYBACK_TIME = "play_time";
    private static final String USER_RESIZE_MODE = "user_resize_mode";

    private PictureInPictureParams.Builder pictureInPictureParams;
    private MediaSessionCompat mediaSession;
    private MediaSessionConnector mediaSessionConnector;
    private PlayerControlView.VisibilityListener visibilityListener;
    private PackageManager packageManager;
    private Boolean isPIPModeEnabled = true;
    final Handler handler = new Handler();
    final Runnable mRunnable = new Runnable() {
        public void run() {
            checkPIPPermission();
        }
    };

    private Integer resizeStatus = AspectRatioFrameLayout.RESIZE_MODE_FIT;
    // Set once the user taps the resize button, so a fold, unfold or rotation keeps their choice.
    private boolean userSelectedResizeMode = false;
    private MediaRouteButton mediaRouteButton;
    private CastContext castContext;
    private CastPlayer castPlayer;
    private MediaRouter mRouter;
    private MediaRouter.Callback mCallback = new EmptyCallback();
    private MediaRouteSelector mSelector;
    private CastStateListener castStateListener = null;
    private Boolean playerReady = false;

    private boolean isChromecastEnabled() {
        return Boolean.TRUE.equals(chromecast);
    }

    /**
     * Create Fragment View
     * @param inflater
     * @param container
     * @param savedInstanceState
     * @return View
     */
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        context = container.getContext();
        packageManager = context.getPackageManager();
        view = inflater.inflate(R.layout.fragment_fs_exoplayer, container, false);
        constLayout = view.findViewById(R.id.fsExoPlayer);
        linearLayout = view.findViewById(R.id.linearLayout);
        styledPlayerView = view.findViewById(R.id.videoViewId);
        header_tv = view.findViewById(R.id.header_tv);
        header_below = view.findViewById(R.id.header_below);
        Pbar = view.findViewById(R.id.indeterminateBar);
        exo_progress = view.findViewById(R.id.exo_progress);
        exo_progress.setVisibility(View.GONE);
        exo_position = view.findViewById(R.id.exo_position);
        exo_position.setVisibility(View.GONE);
        exo_duration = view.findViewById(R.id.exo_duration);
        exo_duration.setVisibility(View.GONE);
        exo_label_separation = view.findViewById(R.id.exo_label_separation);
        exo_label_separation.setVisibility(View.GONE);
        live_text = view.findViewById(R.id.live_text);
        resizeBtn = view.findViewById(R.id.exo_resize);
        cast_image = view.findViewById(R.id.cast_image);
        mediaRouteButton = view.findViewById(R.id.media_route_button);
        styledPlayerView.setShowPreviousButton(false);
        styledPlayerView.setShowNextButton(false);
        styledPlayerView.setShowFastForwardButton(false);
        styledPlayerView.setShowRewindButton(false);

        Activity mAct = getActivity();
        if (displayMode.equals("landscape")) {
            mAct.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        }
        if (displayMode.equals("portrait")) {
            mAct.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
        if (!showControls) {
            styledPlayerView.setUseController(false);
        } else {
            styledPlayerView.setUseController(true);
        }

        if (!isChromecastEnabled()) {
            mediaRouteButton.setVisibility(View.GONE);
        } else {
            initializeCastService();
        }

        if (title != "") {
            header_tv.setText(title);
        }
        if (smallTitle != "") {
            header_below.setText(smallTitle);
        }
        if (accentColor != "") {
            Pbar.getIndeterminateDrawable().setColorFilter(Color.parseColor(accentColor), android.graphics.PorterDuff.Mode.MULTIPLY);
            exo_progress.setPlayedColor(Color.parseColor(accentColor));
            exo_progress.setScrubberColor(Color.parseColor(accentColor));
        }

        closeBtn = view.findViewById(R.id.exo_close);
        chaptersBtn = view.findViewById(R.id.exo_chapters);
        pipBtn = view.findViewById(R.id.exo_pip);
        styledPlayerView.requestFocus();
        linearLayout.setVisibility(View.INVISIBLE);
        styledPlayerView.setControllerShowTimeoutMs(3000);
        styledPlayerView.setControllerVisibilityListener(
            new StyledPlayerView.ControllerVisibilityListener() {
                @Override
                public void onVisibilityChanged(int visibility) {
                    linearLayout.setVisibility(visibility);
                }
            }
        );

        listener = new Player.Listener() {
            @Override
            public void onPlayerStateChanged(boolean playWhenReady, int state) {
                String stateString;
                Map<String, Object> info = new HashMap<String, Object>() {
                    {
                        put("fromPlayerId", playerId);
                        put("currentTime", String.valueOf(player.getCurrentPosition() / 1000));
                    }
                };

                switch (state) {
                    case ExoPlayer.STATE_IDLE:
                        stateString = "ExoPlayer.STATE_IDLE      -";
                        Toast.makeText(context, R.string.video_player_url_not_found, Toast.LENGTH_SHORT).show();
                        playerExit();
                        break;
                    case ExoPlayer.STATE_BUFFERING:
                        stateString = "ExoPlayer.STATE_BUFFERING -";
                        Pbar.setVisibility(View.VISIBLE);
                        break;
                    case ExoPlayer.STATE_READY:
                        stateString = "ExoPlayer.STATE_READY     -";
                        Pbar.setVisibility(View.GONE);
                        playerReady = true;
                        if (!showControls) {
                            styledPlayerView.setUseController(false);
                        } else {
                            styledPlayerView.setUseController(true);
                        }
                        linearLayout.setVisibility(View.INVISIBLE);
                        Log.v(TAG, "**** in ExoPlayer.STATE_READY firstReadyToPlay " + firstReadyToPlay);
                        updateSubtitleButtonVisibility(player.getCurrentTracks());
                        updateChaptersButtonVisibility();

                        if (firstReadyToPlay) {
                            firstReadyToPlay = false;
                            NotificationCenter.defaultCenter().postNotification("playerItemReady", info);
                            play();
                            Log.v(TAG, "**** in ExoPlayer.STATE_READY firstReadyToPlay player.isPlaying" + player.isPlaying());
                            player.seekTo(currentWindow, playbackPosition);

                            // We show progress bar, position and duration only when the video is not live
                            if (!player.isCurrentMediaItemLive()) {
                                exo_progress.setVisibility(View.VISIBLE);
                                exo_position.setVisibility(View.VISIBLE);
                                exo_duration.setVisibility(View.VISIBLE);
                                exo_label_separation.setVisibility(View.VISIBLE);
                                styledPlayerView.setShowFastForwardButton(true);
                                styledPlayerView.setShowRewindButton(true);
                            } else {
                                live_text.setVisibility(View.VISIBLE);
                            }
                        } else {
                            Log.v(TAG, "**** in ExoPlayer.STATE_READY isPlaying " + player.isPlaying());
                            if (player.isPlaying()) {
                                Log.v(TAG, "**** in ExoPlayer.STATE_READY going to notify playerItemPlay ");
                                NotificationCenter.defaultCenter().postNotification("playerItemPlay", info);
                                resizeBtn.setVisibility(View.VISIBLE);

                                if (pipEnabled) {
                                    pipBtn.setVisibility(View.VISIBLE);
                                }
                                updateChaptersButtonVisibility();
                            } else {
                                Log.v(TAG, "**** in ExoPlayer.STATE_READY going to notify playerItemPause ");
                                NotificationCenter.defaultCenter().postNotification("playerItemPause", info);
                            }
                        }
                        break;
                    case ExoPlayer.STATE_ENDED:
                        stateString = "ExoPlayer.STATE_ENDED     -";
                        Log.v(TAG, "**** in ExoPlayer.STATE_ENDED going to notify playerItemEnd ");

                        player.seekTo(0);
                        player.setVolume(curVolume);
                        player.setPlayWhenReady(false);
                        if (exitOnEnd) {
                            releasePlayer();
                            /*
                Activity mAct = getActivity();
                int mOrient = mAct.getRequestedOrientation();
                if (mOrient == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                  mAct.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                }
*/
                            NotificationCenter.defaultCenter().postNotification("playerItemEnd", info);
                        }
                        break;
                    default:
                        stateString = "UNKNOWN_STATE             -";
                        break;
                }
            }

            @Override
            public void onTracksChanged(Tracks tracks) {
                updateSubtitleButtonVisibility(tracks);
            }
        };

        if (isTV) {
            Toast.makeText(context, "Device is a TV ", Toast.LENGTH_SHORT).show();
        }

        stForeColor = subTitleOptions != null ? subTitleOptions.optString("foregroundColor", "rgba(255,255,255,1)") : "rgba(255,255,255,1)";
        stBackColor = subTitleOptions != null ? subTitleOptions.optString("backgroundColor", "rgba(0,0,0,1)") : "rgba(0,0,0,1)";
        stFontSize = 16;
        if (subTitleOptions != null && subTitleOptions.has("fontSize")) {
            int fontSizeCandidate = (int) Math.round(subTitleOptions.optDouble("fontSize", 16));
            if (fontSizeCandidate > 0) {
                stFontSize = fontSizeCandidate;
            }
        }

        if (!isInternal) {
            uri = Uri.parse(videoPath);
            subtitleUris = new ArrayList<>();
            subtitleLanguages = new ArrayList<>();
            if (subtitleTracks != null) {
                for (VideoSubtitleTrack track : subtitleTracks) {
                    if (track != null && track.url != null && !track.url.isEmpty()) {
                        subtitleUris.add(Uri.parse(track.url));
                        subtitleLanguages.add(track.language != null ? track.language : "");
                    }
                }
            }
            sturi = subtitleUris.isEmpty() ? null : subtitleUris.get(0);
            if (sturi == null && subTitle != null && !subTitle.isEmpty()) {
                sturi = Uri.parse(subTitle);
                subtitleUris.add(sturi);
                subtitleLanguages.add(language != null ? language : "en");
            }

            // get video type
            vType = getVideoType(uri);
            Log.v(TAG, "display url: " + uri);
            Log.v(TAG, "display subtitle urls: " + subtitleUris.size());
            Log.v(TAG, "display isTV: " + isTV);
            Log.v(TAG, "display vType: " + vType);
        }
        if (uri != null || isInternal) {
            // go fullscreen
            getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            if (savedInstanceState != null) {
                mCurrentPosition = savedInstanceState.getInt(PLAYBACK_TIME);
            }

            getActivity().runOnUiThread(
                new Runnable() {
                    @Override
                    public void run() {
                        // Set the onKey listener
                        view.setFocusableInTouchMode(true);
                        view.requestFocus();
                        view.setOnKeyListener(
                            new View.OnKeyListener() {
                                @Override
                                public boolean onKey(View v, int keyCode, KeyEvent event) {
                                    if (event.getAction() == KeyEvent.ACTION_UP) {
                                        long videoPosition = player.getCurrentPosition();
                                        Log.v(TAG, "$$$$ onKey " + keyCode + " $$$$");
                                        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_HOME) {
                                            Log.v(TAG, "$$$$ Going to backpress $$$$");
                                            backPressed();
                                        } else if (isTV) {
                                            switch (keyCode) {
                                                case KeyEvent.KEYCODE_DPAD_RIGHT:
                                                    fastForward(videoPosition, 1);
                                                    break;
                                                case KeyEvent.KEYCODE_DPAD_LEFT:
                                                    rewind(videoPosition, 1);
                                                    break;
                                                case KeyEvent.KEYCODE_DPAD_CENTER:
                                                    play_pause();
                                                    break;
                                                case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
                                                    fastForward(videoPosition, 2);
                                                    break;
                                                case KeyEvent.KEYCODE_MEDIA_REWIND:
                                                    rewind(videoPosition, 2);
                                                    break;
                                            }
                                        }
                                        return true;
                                    } else {
                                        return false;
                                    }
                                }
                            }
                        );

                        // initialize the player
                        initializePlayer();

                        closeBtn.setOnClickListener(
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View view) {
                                    playerExit();
                                }
                            }
                        );
                        chaptersBtn.setOnClickListener(
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View view) {
                                    showChapterPicker();
                                }
                            }
                        );
                        pipBtn.setOnClickListener(
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View view) {
                                    if (playerReady) {
                                        pictureInPictureMode();
                                    }
                                }
                            }
                        );
                        resizeBtn.setOnClickListener(
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View view) {
                                    resizePressed();
                                }
                            }
                        );
                    }
                }
            );
        } else {
            Log.d(TAG, "Video path wrong or type not supported");
            Toast.makeText(context, R.string.video_player_unsupported_source, Toast.LENGTH_SHORT).show();
        }
        // Keep a resize mode the user picked across fragment recreation; otherwise pick it automatically.
        if (savedInstanceState != null && savedInstanceState.containsKey(USER_RESIZE_MODE)) {
            userSelectedResizeMode = true;
            applyResizeMode(savedInstanceState.getInt(USER_RESIZE_MODE));
        }
        adjustAspectRatio();
        return view;
    }

    /**
     * Sets the cast image in playerView when it is connected to a cast device
     */
    private class setCastImage extends AsyncTask<Void, Void, Bitmap> {

        protected Bitmap doInBackground(Void... params) {
            final String image = artwork;
            if (image != "") {
                try {
                    URL url = new URL(image);
                    HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                    connection.setDoInput(true);
                    connection.connect();
                    InputStream input = connection.getInputStream();
                    Bitmap myBitmap = BitmapFactory.decodeStream(input);
                    return myBitmap;
                } catch (IOException e) {
                    e.printStackTrace();
                    return null;
                }
            } else {
                return null;
            }
        }

        @Override
        protected void onPostExecute(Bitmap result) {
            cast_image.setImageBitmap(result);
        }
    }

    /**
     * Show controller
     */
    public void showController() {
        styledPlayerView.showController();
    }

    /**
     * isControllerIsFullyVisible
     */
    public boolean isControllerIsFullyVisible() {
        return styledPlayerView.isControllerFullyVisible();
    }

    /**
     * Perform backPressed Action
     */
    private void backPressed() {
        if (isCastSession) {
            playerExit();
            return;
        }
        if (
            !isInPictureInPictureMode &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            isPIPModeEnabled &&
            pipEnabled &&
            playerReady // <- playerReady: this prevents a crash if the user presses back before the player is ready (when enters in pip mode and tries to get the aspect ratio)
        ) {
            pictureInPictureMode();
        } else {
            playerExit();
        }
    }

    private void resizePressed() {
        userSelectedResizeMode = true;
        applyResizeMode(ResizeModeControl.next(resizeStatus));
    }

    /**
     * Applies a resize mode and keeps the resize button icon and TalkBack label in sync with it.
     */
    private void applyResizeMode(int mode) {
        resizeStatus = mode;
        if (styledPlayerView != null) {
            styledPlayerView.setResizeMode(mode);
        }
        if (resizeBtn != null) {
            resizeBtn.setImageResource(ResizeModeControl.iconRes(mode));
            resizeBtn.setContentDescription(resizeBtn.getResources().getString(ResizeModeControl.contentDescriptionRes(mode)));
        }
    }

    public void playerExit() {
        Map<String, Object> info = new HashMap<String, Object>() {
            {
                put("dismiss", "1");
                put("currentTime", getCurrentTime());
            }
        };
        if (player != null) {
            player.seekTo(0);
            player.setVolume(curVolume);
        }
        releasePlayer();
        /* 
    Activity mAct = getActivity();
    int mOrient = mAct.getRequestedOrientation();
    if (mOrient == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
      mAct.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }
*/
        // We control if the user lock the screen when the player is in pip mode
        try {
            NotificationCenter.defaultCenter().postNotification("playerFullscreenDismiss", info);
        } catch (Exception e) {
            Log.e(TAG, "Error in posting notification");
        }
    }

    /**
     * Perform pictureInPictureMode Action
     */
    private void pictureInPictureMode() {
        Activity activity = getActivity();
        if (
            activity == null ||
            player == null ||
            !playerReady ||
            !pipEnabled ||
            !packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            return;
        }

        styledPlayerView.setUseController(false);
        styledPlayerView.setControllerAutoShow(false);
        linearLayout.setVisibility(View.INVISIBLE);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                pictureInPictureParams = new PictureInPictureParams.Builder().setAspectRatio(getPipAspectRatio());
                if (!activity.enterPictureInPictureMode(pictureInPictureParams.build())) {
                    Log.w(TAG, "pictureInPictureMode: enterPictureInPictureMode returned false");
                    restorePlayerUiAfterFailedPip();
                    return;
                }
            } else {
                activity.enterPictureInPictureMode();
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            Log.e(TAG, "pictureInPictureMode failed", exception);
            restorePlayerUiAfterFailedPip();
            Toast.makeText(context, R.string.video_player_pip_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }

        isInPictureInPictureMode = activity.isInPictureInPictureMode();
        applySubtitleAppearance(true);
        play();
        handler.postDelayed(mRunnable, 100);
    }

    private void restorePlayerUiAfterFailedPip() {
        linearLayout.setVisibility(View.INVISIBLE);
        if (showControls) {
            styledPlayerView.setUseController(true);
            styledPlayerView.setControllerAutoShow(true);
        }
    }

    private Rational getPipAspectRatio() {
        if (player == null) {
            return DEFAULT_PIP_ASPECT_RATIO;
        }

        Format videoFormat = player.getVideoFormat();
        if (videoFormat == null || videoFormat.width <= 0 || videoFormat.height <= 0) {
            return DEFAULT_PIP_ASPECT_RATIO;
        }

        Rational aspectRatio = new Rational(videoFormat.width, videoFormat.height);
        if (aspectRatio.floatValue() < MIN_PIP_ASPECT_RATIO.floatValue()) {
            return MIN_PIP_ASPECT_RATIO;
        }
        if (aspectRatio.floatValue() > MAX_PIP_ASPECT_RATIO.floatValue()) {
            return MAX_PIP_ASPECT_RATIO;
        }
        return aspectRatio;
    }

    public void handlePictureInPictureModeChanged(boolean inPictureInPictureMode) {
        isInPictureInPictureMode = inPictureInPictureMode;
        if (inPictureInPictureMode) {
            linearLayout.setVisibility(View.INVISIBLE);
            styledPlayerView.setUseController(false);
            applySubtitleAppearance(true);
            return;
        }

        isPIPModeEnabled = true;
        if (showControls) {
            styledPlayerView.setUseController(true);
        }
        applySubtitleAppearance(false);
    }

    private void checkPIPPermission() {
        isPIPModeEnabled = isInPictureInPictureMode;
        if (!isInPictureInPictureMode) {
            backPressed();
        }
    }

    /**
     * Perform onStart Action
     */
    @Override
    public void onStart() {
        super.onStart();
        //if (chromecast && castContext != null) mRouter.addCallback(mSelector, mCallback, MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY);

        if (styledPlayerView != null) {
            // If cast is playing then it doesn't start the local player once get backs from background
            if (isChromecastEnabled() && castContext != null && castPlayer != null && castPlayer.isCastSessionAvailable()) return;

            initializePlayer();
            if (player.getCurrentPosition() != 0) {
                firstReadyToPlay = false;
                play();
            }
        } else {
            getActivity().finishAndRemoveTask();
        }
    }

    /**
     * Perform onStop Action
     */
    @Override
    public void onStop() {
        super.onStop();
        Activity activity = getActivity();
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity.isInPictureInPictureMode()) {
            isInPictureInPictureMode = true;
            return;
        }

        if (isInPictureInPictureMode && activity != null) {
            isInPictureInPictureMode = false;
            linearLayout.setVisibility(View.VISIBLE);
            playerExit();
            activity.finishAndRemoveTask();
        }
    }

    /**
     * Perform onDestroy Action
     */
    @Override
    public void onDestroy() {
        super.onDestroy();
        if (isChromecastEnabled() && mRouter != null) mRouter.removeCallback(mCallback);
        releasePlayer();
    }

    /**
     * Perform onPause Action
     */
    @Override
    public void onPause() {
        super.onPause();
        if (isChromecastEnabled() && castContext != null && castStateListener != null) castContext.removeCastStateListener(
            castStateListener
        );
        boolean isAppBackground = false;
        if (bkModeEnabled) isAppBackground = isApplicationSentToBackground(context);

        if (!isInPictureInPictureMode) {
            if (isAppBackground) {
                if (player != null) {
                    if (player.isPlaying()) play();
                }
            } else {
                pause();
            }
        } else {
            if (linearLayout.getVisibility() == View.VISIBLE) {
                linearLayout.setVisibility(View.INVISIBLE);
            }
            if ((isInPictureInPictureMode || isAppBackground) && player != null) play();
        }
    }

    /**
     * Release the player
     */
    public void releasePlayer() {
        if (player != null) {
            playWhenReady = player.getPlayWhenReady();
            playbackPosition = player.getCurrentPosition();
            currentWindow = player.getCurrentWindowIndex();
            mediaSessionConnector.setPlayer(null);
            mediaSession.setActive(false);
            player.setRepeatMode(player.REPEAT_MODE_OFF);
            player.removeListener(listener);
            player.release();
            player = null;
            showSystemUI();
            resetVariables();
            if (isChromecastEnabled() && castPlayer != null) {
                castPlayer.release();
                castPlayer = null;
            }
        }
    }

    /**
     * Perform onResume Action
     */
    @Override
    public void onResume() {
        super.onResume();
        //if (chromecast && castContext != null) castContext.addCastStateListener(castStateListener);
        if (!isInPictureInPictureMode) {
            hideSystemUi();
            if (player == null) {
                initializePlayer();
            }
        } else {
            isInPictureInPictureMode = false;
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
            ) {
                if (!showControls) {
                    styledPlayerView.setUseController(false);
                } else {
                    styledPlayerView.setUseController(true);
                }
            }
            if (sturi != null) {
                applySubtitleAppearance(false);
                styledPlayerView.setShowSubtitleButton(true);
            } else {
                applySubtitleAppearance(false);
            }
        }
    }

    /**
     * Hide System UI
     */
    @SuppressLint("InlinedApi")
    private void hideSystemUi() {
        if (styledPlayerView != null) styledPlayerView.setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LOW_PROFILE |
                View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        );
    }

    /**
     * Leave the fullsreen mode and reset the status bar to visible
     */
    private void showSystemUI() {
        getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getActivity().getWindow().getDecorView().setSystemUiVisibility(View.VISIBLE);
    }

    /**
     * Initialize the player
     */
    private void initializePlayer() {
        if (player == null) {
            DefaultBandwidthMeter bandwidthMeter = new DefaultBandwidthMeter.Builder(context).build();
            ExoTrackSelection.Factory videoTrackSelectionFactory = new AdaptiveTrackSelection.Factory();
            trackSelector = new DefaultTrackSelector(context, videoTrackSelectionFactory);
            if (!subtitleUris.isEmpty()) {
                String preferred = languageForTrack(0);
                trackSelector.setParameters(
                    trackSelector.buildUponParameters().setPreferredTextLanguage(preferred).setSelectUndeterminedTextLanguage(true)
                );
            }
            LoadControl loadControl = new DefaultLoadControl();
            player = new ExoPlayer.Builder(context)
                .setSeekBackIncrementMs(10000)
                .setSeekForwardIncrementMs(10000)
                .setTrackSelector(trackSelector)
                .setLoadControl(loadControl)
                .setBandwidthMeter(bandwidthMeter)
                .build();
        }

        styledPlayerView.setPlayer(player);
        updateSubtitleButtonVisibility(player.getCurrentTracks());

        MediaSource mediaSource;
        if (!isInternal) {
            if (videoPath.substring(0, 21).equals("file:///android_asset") || videoPath.substring(0, 15).equals("content://media")) {
                mediaSource = buildAssetMediaSource(uri);
            } else {
                mediaSource = buildHttpMediaSource();
            }
        } else {
            Uri videoUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, videoId);
            mediaSource = buildInternalMediaSource(videoUri);
        }

        if (mediaSource != null) {
            player.setAudioAttributes(AudioAttributes.DEFAULT, true);
            player.addListener(listener);
            player.prepare(mediaSource, false, false);
            if (loopOnEnd) {
                player.setRepeatMode(player.REPEAT_MODE_ONE);
            } else {
                player.setRepeatMode(player.REPEAT_MODE_OFF);
            }
        }
        Map<String, Object> info = new HashMap<String, Object>() {
            {
                put("fromPlayerId", playerId);
            }
        };
        if (sturi != null) {
            applySubtitleAppearance(false);
            styledPlayerView.setShowSubtitleButton(true);
        } else {
            applySubtitleAppearance(false);
        }
        //Use Media Session Connector from the EXT library to enable MediaSession Controls in PIP.
        mediaSession = new MediaSessionCompat(context, "capacitorvideoplayer");
        mediaSessionConnector = new MediaSessionConnector(mediaSession);
        mediaSessionConnector.setPlayer(player);
        mediaSession.setActive(true);

        NotificationCenter.defaultCenter().postNotification("initializePlayer", info);
    }

    private boolean isActivePlayerReady() {
        if (isCastSession) {
            return castPlayer != null && castPlayer.getPlaybackState() == Player.STATE_READY;
        }
        return playerReady;
    }

    private void updateChaptersButtonVisibility() {
        if (chaptersBtn == null) {
            return;
        }
        boolean visible = chapters != null && !chapters.isEmpty() && isActivePlayerReady() && showControls;
        chaptersBtn.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void showChapterPicker() {
        if (chapters == null || chapters.isEmpty()) {
            return;
        }
        if (player == null && !(isCastSession && castPlayer != null)) {
            return;
        }

        CharSequence[] labels = new CharSequence[chapters.size()];
        for (int i = 0; i < chapters.size(); i++) {
            labels[i] = formatChapterLabel(chapters.get(i));
        }

        new AlertDialog.Builder(requireActivity())
            .setTitle(R.string.chapters)
            .setItems(labels, (dialog, which) -> seekToChapter(chapters.get(which)))
            .show();
    }

    private String formatChapterLabel(VideoChapter chapter) {
        long startMs = (long) (chapter.startTimeSeconds * 1000.0);
        StringBuilder builder = new StringBuilder();
        Formatter formatter = new Formatter(builder, Locale.getDefault());
        String timeLabel = Util.getStringForTime(builder, formatter, startMs);
        formatter.close();
        if (chapter.title.isEmpty()) {
            return timeLabel;
        }
        return chapter.title + " (" + timeLabel + ")";
    }

    private void seekToChapter(VideoChapter chapter) {
        if (chapter == null) {
            return;
        }
        long targetMs = (long) (chapter.startTimeSeconds * 1000.0);
        if (isCastSession && castPlayer != null) {
            castPlayer.seekTo(targetMs);
            castPlayer.setPlayWhenReady(true);
            return;
        }
        if (player == null) {
            return;
        }
        player.seekTo(targetMs);
        play();
    }

    private void updateSubtitleButtonVisibility(Tracks tracks) {
        if (styledPlayerView == null) return;
        boolean hasSidecar = !subtitleUris.isEmpty() || sturi != null;
        boolean hasText = hasSidecar || hasSupportedTextTrack(tracks);
        // CC button opens ExoPlayer's text-track picker when multiple languages exist.
        styledPlayerView.setShowSubtitleButton(hasText);
    }

    private boolean hasSupportedTextTrack(Tracks tracks) {
        if (tracks == null) return false;
        for (Tracks.Group group : tracks.getGroups()) {
            if (group.getType() != C.TRACK_TYPE_TEXT) continue;
            for (int i = 0; i < group.length; i++) {
                if (group.isTrackSupported(i)) return true;
            }
        }
        return false;
    }

    private void applySubtitleAppearance(boolean transparentBackground) {
        SubtitleView subtitleView = styledPlayerView.getSubtitleView();
        boolean hasSidecar = sturi != null;
        boolean hasColorOverride = SubtitleOptionOverrides.hasColor(subTitleOptions);
        boolean hasBackgroundColorOverride = SubtitleOptionOverrides.hasBackgroundColor(subTitleOptions);
        boolean hasAnyOptions = SubtitleOptionOverrides.hasAny(subTitleOptions);
        boolean shouldApplyCaptionStyle = hasColorOverride || hasSidecar || (transparentBackground && hasAnyOptions);

        if (hasColorOverride) {
            subtitleView.setApplyEmbeddedStyles(false);
            subtitleView.setApplyEmbeddedFontSizes(false);
        } else if (SubtitleOptionOverrides.hasFontSize(subTitleOptions)) {
            subtitleView.setApplyEmbeddedStyles(true);
            subtitleView.setApplyEmbeddedFontSizes(false);
        }

        if (shouldApplyCaptionStyle) {
            int foreground = Color.WHITE;
            if (hasColorOverride) {
                Integer parsedForeground = SubtitleOptionOverrides.parseRgbaColor(stForeColor);
                if (parsedForeground != null) {
                    foreground = parsedForeground;
                }
            }
            int background;
            if (transparentBackground && !hasBackgroundColorOverride) {
                background = Color.TRANSPARENT;
            } else {
                background = Color.BLACK;
                if (hasBackgroundColorOverride) {
                    Integer parsedBackground = SubtitleOptionOverrides.parseRgbaColor(stBackColor);
                    if (parsedBackground != null) {
                        background = parsedBackground;
                    }
                }
            }
            subtitleView.setStyle(
                new CaptionStyleCompat(foreground, background, Color.TRANSPARENT, CaptionStyleCompat.EDGE_TYPE_NONE, Color.WHITE, null)
            );
        } else {
            subtitleView.setUserDefaultStyle();
        }
        if (SubtitleOptionOverrides.shouldUseFixedTextSize(subTitleOptions, hasSidecar)) {
            subtitleView.setFixedTextSize(TypedValue.COMPLEX_UNIT_DIP, stFontSize);
        } else {
            subtitleView.setUserDefaultTextSize();
        }
    }

    /**
     * Build the Asset MediaSource
     */
    private MediaSource buildAssetMediaSource(Uri uri) {
        MediaSource mediaSource = null;
        DataSource.Factory dataSourceFactory = new DefaultDataSourceFactory(context, "jeep-exoplayer-plugin");
        mediaSource = new ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(uri));
        // Get the subtitles if any
        if (!subtitleUris.isEmpty()) {
            mediaSource = getSubTitles(mediaSource, subtitleUris, dataSourceFactory);
        }
        return mediaSource;
    }

    /**
     * Build the Internal MediaSource
     */
    private MediaSource buildInternalMediaSource(Uri uri) {
        DataSource.Factory dataSourceFactory = new DefaultDataSourceFactory(context, "jeep-exoplayer-plugin");
        return new ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(uri));
    }

    /**
     * Build the Http MediaSource
     * @return MediaSource
     */
    private MediaSource buildHttpMediaSource() {
        MediaSource mediaSource = null;

        DefaultHttpDataSource.Factory httpDataSourceFactory = new DefaultHttpDataSource.Factory();
        httpDataSourceFactory.setUserAgent("jeep-exoplayer-plugin");
        httpDataSourceFactory.setConnectTimeoutMs(DefaultHttpDataSource.DEFAULT_CONNECT_TIMEOUT_MILLIS);
        httpDataSourceFactory.setReadTimeoutMs(600000);
        httpDataSourceFactory.setAllowCrossProtocolRedirects(true);

        // If headers is not null and has data we pass them to the HttpDataSourceFactory
        if (headers != null && headers.length() > 0) {
            // We map the headers(JSObject) to a Map<String, String>
            Map<String, String> headersMap = new HashMap<String, String>();
            for (int i = 0; i < headers.names().length(); i++) {
                try {
                    headersMap.put(headers.names().getString(i), headers.get(headers.names().getString(i)).toString());
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
            httpDataSourceFactory.setDefaultRequestProperties(headersMap);
        }

        DataSource.Factory dataSourceFactory = new DefaultDataSourceFactory(context, httpDataSourceFactory);

        // Build the MediaItem, applying Widevine DRM configuration if provided
        MediaItem mediaItem = buildMediaItem(uri);

        if (
            vType.equals("mp4") ||
            vType.equals("webm") ||
            vType.equals("ogv") ||
            vType.equals("3gp") ||
            vType.equals("flv") ||
            vType.equals("ytube") ||
            vType.equals("")
        ) {
            mediaSource = new ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem);
        } else if (vType.equals("dash") || vType.equals("mpd")) {
            /* adaptive streaming Dash stream */
            DashMediaSource.Factory mediaSourceFactory = new DashMediaSource.Factory(dataSourceFactory);
            mediaSource = mediaSourceFactory.createMediaSource(mediaItem);
        } else if (vType.equals("m3u8")) {
            mediaSource = new HlsMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem);
        } else if (vType.equals("ism")) {
            mediaSource = new SsMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem);
        }
        // Get the subtitles if any
        if (!subtitleUris.isEmpty()) {
            mediaSource = getSubTitles(mediaSource, subtitleUris, dataSourceFactory);
        }
        return mediaSource;
    }

    /**
     * Build a MediaItem for the given URI, applying Widevine DRM configuration if provided
     * @param uri the media URI
     * @return MediaItem
     */
    private MediaItem buildMediaItem(Uri uri) {
        String widevineLicenseUrl = null;
        if (drmOptions != null) {
            JSObject widevineOptions = drmOptions.getJSObject("widevine");
            if (widevineOptions != null && widevineOptions.has("certificateUrl")) {
                widevineLicenseUrl = widevineOptions.getString("certificateUrl");
            }
        }
        if (widevineLicenseUrl != null && !widevineLicenseUrl.isEmpty()) {
            MediaItem.DrmConfiguration drmConfig = new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                .setLicenseUri(widevineLicenseUrl)
                .build();
            return new MediaItem.Builder().setUri(uri).setDrmConfiguration(drmConfig).build();
        }
        return MediaItem.fromUri(uri);
    }

    /**
     * Save instance state
     */
    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        // Save the current playback position (in milliseconds) to the
        // instance state bundle.
        if (player != null) {
            outState.putInt(PLAYBACK_TIME, (int) player.getCurrentPosition());
        }
        if (userSelectedResizeMode && resizeStatus != null) {
            outState.putInt(USER_RESIZE_MODE, resizeStatus);
        }
    }

    private MediaSource getSubTitles(MediaSource mediaSource, List<Uri> subtitleUris, DataSource.Factory dataSourceFactory) {
        if (subtitleUris == null || subtitleUris.isEmpty()) {
            return mediaSource;
        }

        MediaSource[] mediaSources = new MediaSource[subtitleUris.size() + 1];
        mediaSources[0] = mediaSource;

        for (int i = 0; i < subtitleUris.size(); i++) {
            Uri trackUri = subtitleUris.get(i);
            String mimeType = getMimeType(trackUri);
            MediaItem.SubtitleConfiguration subConfig = buildSubtitleConfiguration(trackUri, mimeType, i);
            mediaSources[i + 1] = new SingleSampleMediaSource.Factory(dataSourceFactory).createMediaSource(subConfig, C.TIME_UNSET);
        }

        return new MergingMediaSource(mediaSources);
    }

    private String getMimeType(Uri sturi) {
        String lastSegment = sturi.getLastPathSegment();
        String extension = lastSegment.substring(lastSegment.lastIndexOf(".") + 1);
        String mimeType = "";
        if (extension.equals("vtt")) {
            mimeType = MimeTypes.TEXT_VTT;
        } else if (extension.equals("srt")) {
            mimeType = MimeTypes.APPLICATION_SUBRIP;
        } else if (extension.equals("ssa") || extension.equals("ass")) {
            mimeType = MimeTypes.TEXT_SSA;
        } else if (extension.equals("ttml") || extension.equals("dfxp") || extension.equals("xml")) {
            mimeType = MimeTypes.APPLICATION_TTML;
        }
        return mimeType;
    }

    /**
     * Fast Forward TV
     */
    private void fastForward(long position, int times) {
        if (position < mDuration - videoStep) {
            if (player.isPlaying()) {
                player.setPlayWhenReady(false);
            }
            player.seekTo(position + (long) times * videoStep);
            play();
        }
    }

    /**
     * Rewind TV
     */
    private void rewind(long position, int times) {
        if (position > videoStep) {
            if (player.isPlaying()) {
                player.setPlayWhenReady(false);
            }
            player.seekTo(position - (long) times * videoStep);
            play();
        }
    }

    /**
     * Play Pause TV
     */
    private void play_pause() {
        player.setPlayWhenReady(!player.isPlaying());
    }

    /**
     * Check if the player is playing
     * @return boolean
     */
    public boolean isPlaying() {
        return player.isPlaying();
    }

    /**
     * Start the player
     */
    public void play() {
        PlaybackParameters param = new PlaybackParameters(videoRate);
        player.setPlaybackParameters(param);

        /* If the user start the cast before the player is ready and playing, then the video will start
          in the device and chromecast at the same time. This is to avoid that behaviour.*/
        if (!isCastSession) player.setPlayWhenReady(true);
    }

    /**
     * Pause the player
     */
    public void pause() {
        if (player != null) player.setPlayWhenReady(false);
    }

    /**
     * Get the player duration
     * @return int in seconds
     */
    public int getDuration() {
        return player.getDuration() == UNKNOWN_TIME ? 0 : (int) (player.getDuration() / 1000);
    }

    /**
     * Get the player current position
     * @return int in seconds
     */
    public int getCurrentTime() {
        return player.getCurrentPosition() == UNKNOWN_TIME ? 0 : (int) (player.getCurrentPosition() / 1000);
    }

    /**
     * Set the player current position
     * @param timeSecond int
     */
    public void setCurrentTime(int timeSecond) {
        if (isInPictureInPictureMode) {
            styledPlayerView.setUseController(false);
            linearLayout.setVisibility(View.INVISIBLE);
        }
        long seekPosition =
            player.getCurrentPosition() == UNKNOWN_TIME ? 0 : Math.min(Math.max(0, timeSecond * 1000), player.getDuration());
        player.seekTo(seekPosition);
    }

    /**
     * Return the player volume
     * @return float
     */
    public float getVolume() {
        return player.getVolume();
    }

    /**
     * Set the player volume
     * @param _volume float range 0,1
     */
    public void setVolume(float _volume) {
        float volume = Math.min(Math.max(0, _volume), 1L);
        player.setVolume(volume);
    }

    /**
     * Return the player rate
     * @return float
     */
    public float getRate() {
        return videoRate;
    }

    /**
     * Set the player rate
     * @param _rate float range [0.25f, 0.5f, 0.75f, 1f, 2f, 4f]
     */
    public void setRate(float _rate) {
        videoRate = _rate;
        PlaybackParameters param = new PlaybackParameters(videoRate);
        player.setPlaybackParameters(param);
    }

    /**
     * Switch Off/On the player volume
     * @param _isMuted boolean
     */
    public void setMuted(boolean _isMuted) {
        isMuted = _isMuted;
        if (isMuted) {
            curVolume = player.getVolume();
            player.setVolume(0L);
        } else {
            player.setVolume(curVolume);
        }
    }

    /**
     * Check if the player is muted
     * @return boolean
     */
    public boolean getMuted() {
        return isMuted;
    }

    /**
     * Apply white color to MediaRouteButton
     * @param button
     */
    private void mediaRouteButtonColorWhite(MediaRouteButton button) {
        if (button == null) return;
        Context castContext = new ContextThemeWrapper(getContext(), androidx.mediarouter.R.style.Theme_MediaRouter);

        TypedArray a = castContext.obtainStyledAttributes(
            null,
            androidx.mediarouter.R.styleable.MediaRouteButton,
            androidx.mediarouter.R.attr.mediaRouteButtonStyle,
            0
        );
        Drawable drawable = a.getDrawable(androidx.mediarouter.R.styleable.MediaRouteButton_externalRouteEnabledDrawable);
        a.recycle();
        DrawableCompat.setTint(drawable, getContext().getResources().getColor(R.color.white));
        drawable.setState(button.getDrawableState());
        button.setRemoteIndicatorDrawable(drawable);
    }

    /**
     * Get video Type from Uri
     * @param uri
     * @return video type
     */
    private String getVideoType(Uri uri) {
        // Check host for YouTube-related domains
        String host = uri.getHost();
        if (host != null) {
            String hostLower = host.toLowerCase(Locale.US);
            if (
                hostLower.equals("youtube.com") ||
                hostLower.endsWith(".youtube.com") ||
                hostLower.equals("youtu.be") ||
                hostLower.endsWith(".youtu.be")
            ) {
                return "ytube";
            }
        }

        // Check URL path for HLS/DASH manifest patterns common in YouTube CDN URLs
        String path = uri.getPath();
        if (path != null) {
            String pathLower = path.toLowerCase(Locale.US);
            if (pathLower.contains("/hls_playlist") || pathLower.contains("/hls_manifest")) {
                return "m3u8";
            }
            if (pathLower.contains("/dash_playlist") || pathLower.contains("/dash_manifest")) {
                return "mpd";
            }
        }

        // Check the mime query parameter present in YouTube CDN stream URLs
        // e.g. mime=application%2Fx-mpegURL or mime=video%2Fmp4
        String mimeParam = uri.getQueryParameter("mime");
        if (mimeParam != null) {
            String mimeLower = mimeParam.toLowerCase(Locale.US);
            if (mimeLower.contains("mpegurl") || mimeLower.contains("m3u8")) {
                return "m3u8";
            }
            if (mimeLower.contains("dash+xml")) {
                return "mpd";
            }
            if (mimeLower.contains("mp4") || mimeLower.contains("webm") || mimeLower.contains("ogg") || mimeLower.contains("3gp")) {
                return ""; // empty string signals progressive format in this codebase
            }
        }

        // Fall back to path-segment based detection
        String ret = null;
        Object obj = uri.getLastPathSegment();
        String lastSegment = obj == null ? "" : uri.getLastPathSegment();
        for (String type : supportedFormat) {
            if (ret != null) break;
            if (lastSegment.length() > 0 && lastSegment.contains(type)) ret = type;
            if (ret == null) {
                List<String> segments = uri.getPathSegments();
                if (segments.size() > 0) {
                    String segment;
                    if (segments.get(segments.size() - 1).equals("manifest")) {
                        segment = segments.get(segments.size() - 2);
                    } else {
                        segment = segments.get(segments.size() - 1);
                    }
                    for (String sType : supportedFormat) {
                        if (segment.contains(sType)) {
                            ret = sType;
                            break;
                        }
                    }
                }
            }
        }
        ret = ret != null ? ret : "";
        return ret;
    }

    /**
     * Reset Variables for multiple runs
     */
    private void resetVariables() {
        vType = null;
        styledPlayerView = null;
        playWhenReady = true;
        firstReadyToPlay = true;
        isEnded = false;
        currentWindow = 0;
        playbackPosition = 0;
        uri = null;
        isMuted = false;
        curVolume = (float) 0.5;
        mCurrentPosition = 0;
    }

    /**
     * Check if the application has been sent to the background
     * @param context
     * @return boolean
     */
    public boolean isApplicationSentToBackground(final Context context) {
        int pid = android.os.Process.myPid();
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningAppProcessInfo> procInfos = am.getRunningAppProcesses();
        if (procInfos != null) {
            for (ActivityManager.RunningAppProcessInfo appProcess : procInfos) {
                if (appProcess.pid == pid) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Function to initialize the cast service and everything related to it
     * @return void
     */
    private void initializeCastService() {
        Executor executor = Executors.newSingleThreadExecutor();
        Task<CastContext> task = CastContext.getSharedInstance(context, executor);

        task.addOnCompleteListener(
            new OnCompleteListener<CastContext>() {
                @Override
                public void onComplete(Task<CastContext> task) {
                    if (task.isSuccessful()) {
                        castContext = task.getResult();
                        castPlayer = new CastPlayer(castContext, new SubtitleMediaItemConverter());
                        mRouter = MediaRouter.getInstance(context);
                        mSelector = new MediaRouteSelector.Builder()
                            .addControlCategories(
                                Arrays.asList(MediaControlIntent.CATEGORY_LIVE_AUDIO, MediaControlIntent.CATEGORY_LIVE_VIDEO)
                            )
                            .build();

                        mediaRouteButtonColorWhite(mediaRouteButton);
                        if (
                            castContext != null && castContext.getCastState() != CastState.NO_DEVICES_AVAILABLE
                        ) mediaRouteButton.setVisibility(View.VISIBLE);

                        castStateListener = (state) -> {
                            if (state == CastState.NO_DEVICES_AVAILABLE) {
                                mediaRouteButton.setVisibility(View.GONE);
                            } else {
                                if (mediaRouteButton.getVisibility() == View.GONE) {
                                    mediaRouteButton.setVisibility(View.VISIBLE);
                                }
                            }
                        };
                        CastButtonFactory.setUpMediaRouteButton(context, mediaRouteButton);

                        if (hasArtwork()) {
                            new setCastImage().execute();
                        }

                        castPlayer.setSessionAvailabilityListener(
                            new SessionAvailabilityListener() {
                                @Override
                                public void onCastSessionAvailable() {
                                    Uri castUri = getCastUri();
                                    if (!isNetworkUri(castUri)) {
                                        Toast.makeText(
                                            context,
                                            "Chromecast requires a network-reachable media URL",
                                            Toast.LENGTH_SHORT
                                        ).show();
                                        castContext.getSessionManager().endCurrentSession(false);
                                        return;
                                    }
                                    isCastSession = true;
                                    final Long videoPosition = player.getCurrentPosition();
                                    final boolean shouldPlay = player.getPlayWhenReady();
                                    if (pipEnabled) {
                                        pipBtn.setVisibility(View.GONE);
                                    }
                                    resizeBtn.setVisibility(View.GONE);
                                    player.setPlayWhenReady(false);
                                    cast_image.setVisibility(View.VISIBLE);
                                    styledPlayerView.setPlayer(castPlayer);
                                    castPlayer.setMediaItem(buildCastMediaItem(castUri), videoPosition);
                                    castPlayer.setPlayWhenReady(shouldPlay);
                                    castPlayer.prepare();
                                    styledPlayerView.setControllerShowTimeoutMs(0);
                                    styledPlayerView.setControllerHideOnTouch(false);
                                    //We perform a click because for some weird reason, the layout is black until the user clicks on it
                                    styledPlayerView.performClick();
                                }

                                @Override
                                public void onCastSessionUnavailable() {
                                    if (!isCastSession) return;
                                    isCastSession = false;
                                    final Long videoPosition = castPlayer.getCurrentPosition();
                                    final boolean shouldPlay = castPlayer.getPlayWhenReady();
                                    if (pipEnabled) {
                                        pipBtn.setVisibility(View.VISIBLE);
                                    }
                                    resizeBtn.setVisibility(View.VISIBLE);
                                    cast_image.setVisibility(View.GONE);
                                    castPlayer.stop();
                                    castPlayer.clearMediaItems();
                                    styledPlayerView.setPlayer(player);
                                    player.seekTo(videoPosition);
                                    player.setPlayWhenReady(shouldPlay);
                                    styledPlayerView.setControllerShowTimeoutMs(3000);
                                    styledPlayerView.setControllerHideOnTouch(true);
                                }
                            }
                        );

                        castPlayer.addListener(
                            new Player.Listener() {
                                @Override
                                public void onPlayerStateChanged(boolean playWhenReady, int state) {
                                    Map<String, Object> info = new HashMap<String, Object>() {
                                        {
                                            put("fromPlayerId", playerId);
                                            put("currentTime", String.valueOf(castPlayer.getCurrentPosition() / 1000));
                                        }
                                    };
                                    switch (state) {
                                        case CastPlayer.STATE_READY:
                                            updateChaptersButtonVisibility();
                                            if (castPlayer.isPlaying()) {
                                                NotificationCenter.defaultCenter().postNotification("playerItemPlay", info);
                                            } else {
                                                NotificationCenter.defaultCenter().postNotification("playerItemPause", info);
                                            }
                                            break;
                                        default:
                                            break;
                                    }
                                }
                            }
                        );

                        castContext.addCastStateListener(castStateListener);
                        mRouter.addCallback(mSelector, mCallback, MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY);
                    } else {
                        Exception e = task.getException();
                        Log.e(TAG, "Failed to initialize Chromecast", e);
                        if (mediaRouteButton != null) {
                            mediaRouteButton.setVisibility(View.GONE);
                        }
                    }
                }
            }
        );
    }

    private final class EmptyCallback extends MediaRouter.Callback {}

    private Uri getCastUri() {
        if (chromecastUrl != null && !chromecastUrl.isEmpty()) {
            return Uri.parse(chromecastUrl);
        }
        return uri != null ? uri : Uri.parse(videoPath);
    }

    private boolean isNetworkUri(Uri mediaUri) {
        String scheme = mediaUri.getScheme();
        return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
    }

    private MediaItem buildCastMediaItem(Uri castUri) {
        MediaItem.Builder builder = buildMediaItem(castUri).buildUpon().setMediaMetadata(buildCastMediaMetadata());
        String mimeType = getMediaItemMimeType(castUri);
        if (mimeType != null) {
            builder.setMimeType(mimeType);
        }
        List<MediaItem.SubtitleConfiguration> castSubtitles = buildSubtitleConfigurationsForCast();
        if (!castSubtitles.isEmpty()) {
            builder.setSubtitleConfigurations(castSubtitles);
        }
        return builder.build();
    }

    private MediaMetadata buildCastMediaMetadata() {
        MediaMetadata.Builder metadataBuilder = new MediaMetadata.Builder().setTitle(title).setSubtitle(smallTitle);
        if (hasArtwork()) {
            metadataBuilder.setMediaType(MediaMetadata.MEDIA_TYPE_MOVIE).setArtworkUri(Uri.parse(artwork));
        }
        return metadataBuilder.build();
    }

    private boolean hasArtwork() {
        return artwork != null && !artwork.isEmpty();
    }

    private List<MediaItem.SubtitleConfiguration> buildSubtitleConfigurationsForCast() {
        List<MediaItem.SubtitleConfiguration> configurations = new ArrayList<>();
        for (int i = 0; i < subtitleUris.size(); i++) {
            Uri trackUri = subtitleUris.get(i);
            if (trackUri != null && isNetworkUri(trackUri)) {
                configurations.add(buildSubtitleConfiguration(trackUri, getMimeType(trackUri), i));
            }
        }
        return configurations;
    }

    private String languageForTrack(int index) {
        // subtitleLanguages is built in lockstep with subtitleUris — never re-index raw subtitleTracks.
        if (index >= 0 && index < subtitleLanguages.size()) {
            String trackLanguage = subtitleLanguages.get(index);
            if (trackLanguage != null && !trackLanguage.isEmpty()) {
                return trackLanguage;
            }
        }
        if (language != null && !language.isEmpty()) {
            return language;
        }
        return "en";
    }

    private MediaItem.SubtitleConfiguration buildSubtitleConfiguration(Uri subtitleUri, String mimeType, int index) {
        String trackLanguage = languageForTrack(index);
        String languageLabel = Locale.forLanguageTag(trackLanguage).getDisplayLanguage();
        if (languageLabel == null || languageLabel.isEmpty()) {
            languageLabel = trackLanguage;
        }
        int selectionFlags = index == 0 ? C.SELECTION_FLAG_DEFAULT : 0;
        return new MediaItem.SubtitleConfiguration.Builder(subtitleUri)
            .setMimeType(mimeType)
            .setUri(subtitleUri)
            .setId(subtitleUri.toString())
            .setLabel(languageLabel)
            .setRoleFlags(C.ROLE_FLAG_CAPTION)
            .setSelectionFlags(selectionFlags)
            .setLanguage(trackLanguage)
            .build();
    }

    private String getMediaItemMimeType(Uri mediaUri) {
        String mediaType = vType != null ? vType : getVideoType(mediaUri);
        switch (mediaType) {
            case "dash":
            case "mpd":
                return MimeTypes.APPLICATION_MPD;
            case "m3u8":
                return MimeTypes.APPLICATION_M3U8;
            case "ism":
                return MimeTypes.APPLICATION_SS;
            case "webm":
                return MimeTypes.VIDEO_WEBM;
            case "ogv":
                return "video/ogg";
            case "3gp":
                return "video/3gpp";
            case "flv":
                return "video/x-flv";
            case "mp4":
                return MimeTypes.VIDEO_MP4;
            case "ytube":
            case "":
            default:
                return null;
        }
    }

    private final class SubtitleMediaItemConverter implements MediaItemConverter {

        private static final String KEY_MEDIA_ITEM = "mediaItem";
        private static final String KEY_PLAYER_CONFIG = "exoPlayerConfig";
        private static final String KEY_WIDEVINE_LICENSE_URL = "laurl";
        private static final String KEY_MEDIA_ID = "mediaId";
        private static final String KEY_URI = "uri";
        private static final String KEY_TITLE = "title";
        private static final String KEY_MIME_TYPE = "mimeType";
        private static final String KEY_DRM_CONFIGURATION = "drmConfiguration";
        private static final String KEY_UUID = "uuid";
        private static final String KEY_LICENSE_URI = "licenseUri";
        private static final String KEY_REQUEST_HEADERS = "requestHeaders";

        private final DefaultMediaItemConverter defaultConverter = new DefaultMediaItemConverter();

        @Override
        public MediaQueueItem toMediaQueueItem(MediaItem mediaItem) {
            MediaItem.LocalConfiguration localConfiguration = mediaItem.localConfiguration;
            if (localConfiguration == null) {
                throw new IllegalArgumentException("The item must specify its local configuration");
            }

            MediaInfo.Builder mediaInfoBuilder = new MediaInfo.Builder(getContentId(mediaItem, localConfiguration))
                .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
                .setContentUrl(localConfiguration.uri.toString())
                .setMetadata(buildCastMediaInfoMetadata(mediaItem))
                .setCustomData(buildCastCustomData(mediaItem));

            if (localConfiguration.mimeType != null) {
                mediaInfoBuilder.setContentType(localConfiguration.mimeType);
            }

            ArrayList<Long> activeTrackIds = new ArrayList<>();
            List<MediaTrack> mediaTracks = buildCastSubtitleTracks(localConfiguration.subtitleConfigurations, activeTrackIds);
            if (!mediaTracks.isEmpty()) {
                mediaInfoBuilder.setMediaTracks(mediaTracks);
            }

            MediaQueueItem.Builder mediaQueueItemBuilder = new MediaQueueItem.Builder(mediaInfoBuilder.build());
            if (!activeTrackIds.isEmpty()) {
                mediaQueueItemBuilder.setActiveTrackIds(toLongArray(activeTrackIds));
            }
            return mediaQueueItemBuilder.build();
        }

        @Override
        public MediaItem toMediaItem(MediaQueueItem mediaQueueItem) {
            return defaultConverter.toMediaItem(mediaQueueItem);
        }

        private String getContentId(MediaItem mediaItem, MediaItem.LocalConfiguration localConfiguration) {
            return mediaItem.mediaId.equals(MediaItem.DEFAULT_MEDIA_ID) ? localConfiguration.uri.toString() : mediaItem.mediaId;
        }

        private com.google.android.gms.cast.MediaMetadata buildCastMediaInfoMetadata(MediaItem mediaItem) {
            MediaItem.LocalConfiguration localConfiguration = mediaItem.localConfiguration;
            String mimeType = localConfiguration != null ? localConfiguration.mimeType : null;
            com.google.android.gms.cast.MediaMetadata metadata = new com.google.android.gms.cast.MediaMetadata(
                mimeType != null && MimeTypes.isAudio(mimeType)
                    ? com.google.android.gms.cast.MediaMetadata.MEDIA_TYPE_MUSIC_TRACK
                    : com.google.android.gms.cast.MediaMetadata.MEDIA_TYPE_MOVIE
            );

            if (mediaItem.mediaMetadata.title != null) {
                metadata.putString(com.google.android.gms.cast.MediaMetadata.KEY_TITLE, mediaItem.mediaMetadata.title.toString());
            }
            if (mediaItem.mediaMetadata.subtitle != null) {
                metadata.putString(com.google.android.gms.cast.MediaMetadata.KEY_SUBTITLE, mediaItem.mediaMetadata.subtitle.toString());
            }
            if (mediaItem.mediaMetadata.artworkUri != null) {
                metadata.addImage(new WebImage(mediaItem.mediaMetadata.artworkUri));
            }
            return metadata;
        }

        private List<MediaTrack> buildCastSubtitleTracks(
            List<MediaItem.SubtitleConfiguration> subtitleConfigurations,
            ArrayList<Long> activeTrackIds
        ) {
            ArrayList<MediaTrack> mediaTracks = new ArrayList<>();
            for (int i = 0; i < subtitleConfigurations.size(); i++) {
                MediaItem.SubtitleConfiguration subtitleConfiguration = subtitleConfigurations.get(i);
                if (subtitleConfiguration.uri == null) {
                    continue;
                }
                long trackId = i + 1L;
                MediaTrack.Builder trackBuilder = new MediaTrack.Builder(trackId, MediaTrack.TYPE_TEXT)
                    .setContentId(subtitleConfiguration.uri.toString())
                    .setSubtype(MediaTrack.SUBTYPE_SUBTITLES);
                if (subtitleConfiguration.mimeType != null) {
                    trackBuilder.setContentType(subtitleConfiguration.mimeType);
                }
                if (subtitleConfiguration.label != null) {
                    trackBuilder.setName(subtitleConfiguration.label.toString());
                }
                if (subtitleConfiguration.language != null) {
                    trackBuilder.setLanguage(subtitleConfiguration.language);
                }
                mediaTracks.add(trackBuilder.build());
                if ((subtitleConfiguration.selectionFlags & C.SELECTION_FLAG_DEFAULT) != 0) {
                    activeTrackIds.add(trackId);
                }
            }
            return mediaTracks;
        }

        private long[] toLongArray(List<Long> values) {
            long[] result = new long[values.size()];
            for (int i = 0; i < values.size(); i++) {
                result[i] = values.get(i);
            }
            return result;
        }

        private JSONObject buildCastCustomData(MediaItem mediaItem) {
            try {
                JSONObject customData = new JSONObject();
                customData.put(KEY_MEDIA_ITEM, buildMediaItemJson(mediaItem));
                JSONObject playerConfig = buildPlayerConfigJson(mediaItem);
                if (playerConfig != null) {
                    customData.put(KEY_PLAYER_CONFIG, playerConfig);
                }
                MediaItem.LocalConfiguration localConfiguration = mediaItem.localConfiguration;
                MediaItem.DrmConfiguration drmConfiguration = localConfiguration != null ? localConfiguration.drmConfiguration : null;
                if (drmConfiguration != null && C.WIDEVINE_UUID.equals(drmConfiguration.scheme) && drmConfiguration.licenseUri != null) {
                    customData.put(KEY_WIDEVINE_LICENSE_URL, drmConfiguration.licenseUri.toString());
                }
                return customData;
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
        }

        private JSONObject buildMediaItemJson(MediaItem mediaItem) throws JSONException {
            MediaItem.LocalConfiguration localConfiguration = mediaItem.localConfiguration;
            JSONObject json = new JSONObject();
            json.put(KEY_MEDIA_ID, mediaItem.mediaId);
            if (mediaItem.mediaMetadata.title != null) {
                json.put(KEY_TITLE, mediaItem.mediaMetadata.title.toString());
            }
            json.put(KEY_URI, localConfiguration.uri.toString());
            if (localConfiguration.mimeType != null) {
                json.put(KEY_MIME_TYPE, localConfiguration.mimeType);
            }
            if (localConfiguration.drmConfiguration != null) {
                json.put(KEY_DRM_CONFIGURATION, buildDrmConfigurationJson(localConfiguration.drmConfiguration));
            }
            return json;
        }

        private JSONObject buildDrmConfigurationJson(MediaItem.DrmConfiguration drmConfiguration) throws JSONException {
            JSONObject json = new JSONObject();
            json.put(KEY_UUID, drmConfiguration.scheme.toString());
            json.put(KEY_LICENSE_URI, drmConfiguration.licenseUri.toString());
            json.put(KEY_REQUEST_HEADERS, new JSONObject(drmConfiguration.licenseRequestHeaders));
            return json;
        }

        private JSONObject buildPlayerConfigJson(MediaItem mediaItem) throws JSONException {
            MediaItem.LocalConfiguration localConfiguration = mediaItem.localConfiguration;
            if (localConfiguration == null || localConfiguration.drmConfiguration == null) {
                return null;
            }

            MediaItem.DrmConfiguration drmConfiguration = localConfiguration.drmConfiguration;
            String protectionSystem;
            if (C.WIDEVINE_UUID.equals(drmConfiguration.scheme)) {
                protectionSystem = "widevine";
            } else if (C.PLAYREADY_UUID.equals(drmConfiguration.scheme)) {
                protectionSystem = "playready";
            } else {
                return null;
            }

            JSONObject json = new JSONObject();
            json.put("withCredentials", false);
            json.put("protectionSystem", protectionSystem);
            if (drmConfiguration.licenseUri != null) {
                json.put("licenseUrl", drmConfiguration.licenseUri.toString());
            }
            if (!drmConfiguration.licenseRequestHeaders.isEmpty()) {
                json.put("headers", new JSONObject(drmConfiguration.licenseRequestHeaders));
            }
            return json;
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Activity activity = getActivity();
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            handlePictureInPictureModeChanged(activity.isInPictureInPictureMode());
        }
        adjustAspectRatio(newConfig);
    }

    private void adjustAspectRatio() {
        adjustAspectRatio(getResources().getConfiguration());
    }

    /**
     * Picks the automatic resize mode from the current window size. It runs again on every fold,
     * unfold and rotation, and never overrides a mode the user picked with the resize button.
     */
    private void adjustAspectRatio(Configuration config) {
        if (userSelectedResizeMode || config == null) {
            return;
        }
        int width = config.screenWidthDp;
        int height = config.screenHeightDp;
        // screenWidthDp/screenHeightDp exclude the system bars, while the fullscreen player can draw
        // under them (edge-to-edge hosts before Android 15). Use the whole window when it is known.
        // Only the ratio matters, so the pixel bounds are passed as is: rounding each side to dp
        // separately could flip the FIT/FILL decision near the threshold.
        Activity activity = getActivity();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && activity != null) {
            android.graphics.Rect bounds = activity.getWindowManager().getCurrentWindowMetrics().getBounds();
            if (bounds.width() > 0 && bounds.height() > 0) {
                width = bounds.width();
                height = bounds.height();
            }
        }
        applyResizeMode(ResizeModeControl.automatic(width, height));
    }
}
