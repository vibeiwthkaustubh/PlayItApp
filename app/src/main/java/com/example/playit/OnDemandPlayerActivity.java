package com.example.playit;

import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OnDemandPlayerActivity extends AppCompatActivity {

    private static final String TAG = "PlayItOnDemand";

    public static final String EXTRA_MOVIE_ID = "MOVIE_ID";
    public static final String EXTRA_MOVIE_TITLE = "MOVIE_TITLE";
    public static final String EXTRA_ADS_ENABLED = "ADS_ENABLED";

    private PlayerView playerView;
    private ExoPlayer player;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private View loadingOverlay;
    private View errorOverlay;
    private TextView tvErrorMessage;
    private TextView tvMovieTitle;
    private View badgeAd;
    private TextView tvAdBadge;

    private int movieId = -1;
    private boolean adsEnabled = true;
    private boolean isLandscape = false;

    private PlaybackPlan playbackPlan;
    private final Set<Integer> playedBreakSeconds = new HashSet<>();
    private boolean isPlayingAd = false;
    private AdBreak activeAdBreak = null;
    private long savedMoviePositionMs = 0L;
    private boolean wasPlayingBeforeStop = false;

    private final Runnable playbackMonitorRunnable = new Runnable() {
        @Override
        public void run() {
            if (player != null && playbackPlan != null) {
                if (isPlayingAd) {
                    updateAdCountdown();
                } else if (player.isPlaying() && player.getPlaybackState() == Player.STATE_READY) {
                    checkForAdBreak(player.getCurrentPosition());
                }
            }
            if (player != null) {
                handler.postDelayed(this, 300);
            }
        }
    };

    private final Player.Listener playerListener = new Player.Listener() {
        @Override
        public void onPlaybackStateChanged(int playbackState) {
            if (playbackState == Player.STATE_ENDED && isPlayingAd) {
                resumeMovieAfterAd();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        setContentView(R.layout.activity_on_demand_player);

        movieId = getIntent().getIntExtra(EXTRA_MOVIE_ID, -1);
        String initialTitle = getIntent().getStringExtra(EXTRA_MOVIE_TITLE);
        adsEnabled = getIntent().getBooleanExtra(EXTRA_ADS_ENABLED, true);

        View topOverlay = findViewById(R.id.topOverlay);
        int padLeft = topOverlay.getPaddingLeft();
        int padTop = topOverlay.getPaddingTop();
        int padRight = topOverlay.getPaddingRight();
        int padBottom = topOverlay.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(topOverlay, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            v.setPadding(
                    padLeft + bars.left,
                    padTop + bars.top,
                    padRight + bars.right,
                    padBottom
            );
            return insets;
        });

        playerView = findViewById(R.id.playerView);
        loadingOverlay = findViewById(R.id.loadingOverlay);
        errorOverlay = findViewById(R.id.errorOverlay);
        tvErrorMessage = findViewById(R.id.tvErrorMessage);
        tvMovieTitle = findViewById(R.id.tvMovieTitle);
        badgeAd = findViewById(R.id.badgeAd);
        tvAdBadge = findViewById(R.id.tvAdBadge);

        if (initialTitle != null && !initialTitle.isEmpty()) {
            tvMovieTitle.setText(initialTitle);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnFullscreen).setOnClickListener(v -> toggleFullscreen());
        findViewById(R.id.btnRetry).setOnClickListener(v -> fetchPlaybackPlan());

        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(15000, 30000, 1000, 1500)
                .build();

        player = new ExoPlayer.Builder(this)
                .setLoadControl(loadControl)
                .build();
        player.addListener(playerListener);
        playerView.setPlayer(player);

        if (movieId == -1) {
            showError("Invalid movie ID.");
        } else {
            fetchPlaybackPlan();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (playbackPlan != null && player != null) {
            startMonitor();
            if (wasPlayingBeforeStop) {
                player.play();
            }
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacks(playbackMonitorRunnable);
        if (player != null) {
            wasPlayingBeforeStop = player.isPlaying();
            player.pause();
        }
    }

    private void fetchPlaybackPlan() {
        loadingOverlay.setVisibility(View.VISIBLE);
        errorOverlay.setVisibility(View.GONE);

        ApiClient.getApi().getPlaybackPlan(movieId, adsEnabled).enqueue(new Callback<PlaybackPlan>() {
            @Override
            public void onResponse(@NonNull Call<PlaybackPlan> call, @NonNull Response<PlaybackPlan> response) {
                if (isFinishing() || isDestroyed() || player == null) return;

                if (response.isSuccessful() && response.body() != null && response.body().movie != null) {
                    playbackPlan = response.body();
                    playedBreakSeconds.clear();
                    savedMoviePositionMs = 0L;
                    isPlayingAd = false;

                    if (playbackPlan.movie.title != null) {
                        tvMovieTitle.setText(playbackPlan.movie.title);
                    }

                    loadingOverlay.setVisibility(View.GONE);
                    startMoviePlayback(0L);
                    startMonitor();
                } else if (response.code() == 404) {
                    showError("Movie not found (404).");
                } else {
                    showError("Server error (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<PlaybackPlan> call, @NonNull Throwable t) {
                if (isFinishing() || isDestroyed()) return;
                Log.e(TAG, "Playback plan request failed: " + t.getMessage());
                showError("Network error. Tap Retry.");
            }
        });
    }

    private void startMoviePlayback(long positionMs) {
        isPlayingAd = false;
        activeAdBreak = null;

        badgeAd.setVisibility(View.GONE);
        playerView.setUseController(true);

        String fullUrl = ApiClient.MEDIA_BASE_URL + playbackPlan.movie.url;
        player.setPlaybackSpeed(1.0f);
        player.setMediaItem(MediaItem.fromUri(fullUrl));
        player.seekTo(positionMs);
        player.prepare();
        player.play();
    }

    private void checkForAdBreak(long currentPositionMs) {
        if (!playbackPlan.adsEnabled || playbackPlan.adBreaks == null || playbackPlan.adBreaks.isEmpty()) {
            return;
        }

        // Find the latest unplayed ad break at or before current playback position
        AdBreak breakToPlay = null;
        for (AdBreak adBreak : playbackPlan.adBreaks) {
            if (adBreak != null && adBreak.ad != null
                    && !playedBreakSeconds.contains(adBreak.atSecond)
                    && currentPositionMs >= adBreak.atSecond * 1000L) {
                breakToPlay = adBreak;
            }
        }

        if (breakToPlay != null) {
            // Mark all breaks up to currentPositionMs as played so seeking forward plays at most one ad
            for (AdBreak adBreak : playbackPlan.adBreaks) {
                if (adBreak != null && currentPositionMs >= adBreak.atSecond * 1000L) {
                    playedBreakSeconds.add(adBreak.atSecond);
                }
            }
            triggerAdBreak(breakToPlay, currentPositionMs);
        }
    }

    private void triggerAdBreak(AdBreak adBreak, long moviePosMs) {
        savedMoviePositionMs = moviePosMs;
        isPlayingAd = true;
        activeAdBreak = adBreak;

        Log.d(TAG, "Triggering ad at " + adBreak.atSecond + "s (saved movie pos: " + savedMoviePositionMs + "ms)");

        playerView.hideController();
        playerView.setUseController(false);
        badgeAd.setVisibility(View.VISIBLE);
        updateAdCountdown();

        String adUrl = ApiClient.MEDIA_BASE_URL + adBreak.ad.url;
        player.setPlaybackSpeed(1.0f);
        player.setMediaItem(MediaItem.fromUri(adUrl));
        player.seekTo(0L);
        player.prepare();
        player.play();
    }

    private void resumeMovieAfterAd() {
        Log.d(TAG, "Ad ended, resuming movie at " + savedMoviePositionMs + "ms");
        startMoviePlayback(savedMoviePositionMs);
    }

    private void updateAdCountdown() {
        if (player == null || activeAdBreak == null || activeAdBreak.ad == null) return;

        long durationMs = player.getDuration();
        if (durationMs <= 0) {
            durationMs = activeAdBreak.ad.durationSeconds * 1000L;
        }

        long remainingMs = Math.max(0L, durationMs - player.getCurrentPosition());
        long totalSeconds = (remainingMs + 999) / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;

        tvAdBadge.setText(String.format(Locale.US, "AD • %02d:%02d", minutes, seconds));
    }

    private void toggleFullscreen() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );

        isLandscape = !isLandscape;
        if (isLandscape) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
    }

    private void startMonitor() {
        handler.removeCallbacks(playbackMonitorRunnable);
        handler.postDelayed(playbackMonitorRunnable, 300);
    }

    private void showError(String message) {
        loadingOverlay.setVisibility(View.GONE);
        errorOverlay.setVisibility(View.VISIBLE);
        tvErrorMessage.setText(message);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (player != null) {
            player.removeListener(playerListener);
            player.release();
            player = null;
        }
    }
}