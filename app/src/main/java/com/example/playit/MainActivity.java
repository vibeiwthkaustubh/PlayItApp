package com.example.playit;

import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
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

import com.google.android.material.card.MaterialCardView;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MainActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://fakelivetv.onrender.com/";
    private static final String MEDIA_BASE_URL = "https://counterfeitlive.adjoetest.online";

    private PlayerView playerView;
    private ExoPlayer player;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private View bottomBar;
    private MaterialCardView badgeLive;
    private TextView tvLiveBadge;
    private TextView tvMovieTitle;
    private TextView tvCountdown;

    private boolean adsEnabled = true;
    private boolean isLandscape = false;
    private boolean isCurrentAd = false;

    private long liveAnchorOffsetMs = 0;
    private long liveAnchorTimeMs = 0;
    private long itemEndTimeMs = 0;

    private Runnable switchRunnable;
    private final Runnable hideHudRunnable = () -> {
        if (bottomBar != null) {
            bottomBar.setVisibility(View.GONE);
        }
    };

    private final Runnable syncRunnable = new Runnable() {
        @Override
        public void run() {
            if (player != null && player.getPlaybackState() == Player.STATE_READY && player.isPlaying() && liveAnchorTimeMs > 0) {
                long expectedMs = liveAnchorOffsetMs + (SystemClock.elapsedRealtime() - liveAnchorTimeMs);
                long actualMs = player.getCurrentPosition();
                long driftMs = expectedMs - actualMs;

                if (driftMs > 5000) {
                    Log.d("PlayIt", "Drift: +" + driftMs + "ms -> hard seek");
                    player.setPlaybackSpeed(1.0f);
                    player.seekTo(expectedMs + 1000);
                } else if (driftMs > 1500) {
                    Log.d("PlayIt", "Drift: +" + driftMs + "ms -> speed 1.25x");
                    player.setPlaybackSpeed(1.25f);
                } else if (driftMs > 250) {
                    Log.d("PlayIt", "Drift: +" + driftMs + "ms -> speed 1.1x");
                    player.setPlaybackSpeed(1.1f);
                } else if (driftMs < -250) {
                    Log.d("PlayIt", "Drift: " + driftMs + "ms -> speed 0.95x");
                    player.setPlaybackSpeed(0.95f);
                } else {
                    player.setPlaybackSpeed(1.0f);
                }
            }

            updateCountdownText();

            if (player != null) {
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        setContentView(R.layout.activity_main);

        adsEnabled = getIntent().getBooleanExtra("ADS_ENABLED", true);

        View hudOverlay = findViewById(R.id.hudOverlay);
        int padLeft = hudOverlay.getPaddingLeft();
        int padTop = hudOverlay.getPaddingTop();
        int padRight = hudOverlay.getPaddingRight();
        int padBottom = hudOverlay.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(hudOverlay, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            v.setPadding(
                    padLeft + bars.left,
                    padTop + bars.top,
                    padRight + bars.right,
                    padBottom + bars.bottom
            );
            return insets;
        });

        playerView = findViewById(R.id.playerView);
        bottomBar = findViewById(R.id.bottomBar);
        badgeLive = findViewById(R.id.badgeLive);
        tvLiveBadge = findViewById(R.id.tvLiveBadge);
        tvMovieTitle = findViewById(R.id.tvMovieTitle);
        tvCountdown = findViewById(R.id.tvCountdown);

        findViewById(R.id.btnFullscreen).setOnClickListener(v -> toggleFullscreen());

        playerView.setOnClickListener(v -> {
            if (bottomBar.getVisibility() == View.VISIBLE) {
                handler.removeCallbacks(hideHudRunnable);
                bottomBar.setVisibility(View.GONE);
            } else {
                showHudTemporarily();
            }
        });

        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                        15000,
                        30000,
                        1000,
                        1500
                )
                .build();

        player = new ExoPlayer.Builder(this)
                .setLoadControl(loadControl)
                .build();
        playerView.setPlayer(player);

        showHudTemporarily();
    }

    @Override
    protected void onStart() {
        super.onStart();
        fetchNow(adsEnabled);
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacksAndMessages(null);
        if (player != null) {
            player.pause();
        }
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
        showHudTemporarily();
    }

    private void showHudTemporarily() {
        bottomBar.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hideHudRunnable);
        handler.postDelayed(hideHudRunnable, 4000);
    }

    private void updateBroadcastHud(NowResponse data) {
        String title = data.item.title != null ? data.item.title : "Live Feed";
        String url = data.item.url != null ? data.item.url.toLowerCase(Locale.US) : "";

        isCurrentAd = url.contains("/ads") || title.toLowerCase(Locale.US).startsWith("ad");
        tvMovieTitle.setText(title);

        if (isCurrentAd) {
            badgeLive.setCardBackgroundColor(Color.parseColor("#D9FF00"));
            tvLiveBadge.setTextColor(Color.parseColor("#0A0A0C"));
            tvLiveBadge.setText("● LIVE • AD");
        } else {
            badgeLive.setCardBackgroundColor(Color.parseColor("#FF3B30"));
            tvLiveBadge.setTextColor(Color.WHITE);
            tvLiveBadge.setText("● LIVE");
        }

        updateCountdownText();
        showHudTemporarily();
    }

    private void updateCountdownText() {
        if (itemEndTimeMs <= 0) return;

        long remainingMs = Math.max(0, itemEndTimeMs - SystemClock.elapsedRealtime());
        long totalSeconds = remainingMs / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        String formatted = String.format(Locale.US, "%02d:%02d", minutes, seconds);

        if (isCurrentAd) {
            tvCountdown.setText("AD ENDS IN " + formatted);
        } else if (adsEnabled) {
            tvCountdown.setText("NEXT AD IN " + formatted);
        } else {
            tvCountdown.setText("NEXT MOVIE IN " + formatted);
        }
    }

    private void fetchNow(boolean ads) {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        LiveApi api = retrofit.create(LiveApi.class);
        long requestStartMs = SystemClock.elapsedRealtime();

        api.getNow(ads).enqueue(new Callback<NowResponse>() {
            @Override
            public void onResponse(@NonNull Call<NowResponse> call, @NonNull Response<NowResponse> response) {
                if (player == null) return;

                if (response.isSuccessful() && response.body() != null) {
                    long responseTimeMs = SystemClock.elapsedRealtime();
                    long halfRttMs = (responseTimeMs - requestStartMs) / 2;

                    NowResponse data = response.body();
                    liveAnchorOffsetMs = (long) (data.offsetSeconds * 1000) + halfRttMs;
                    liveAnchorTimeMs = responseTimeMs;
                    itemEndTimeMs = responseTimeMs + (long) (data.remainingSeconds * 1000) - halfRttMs;

                    Log.d("PlayIt", "Ads: " + ads
                            + " | Title: " + data.item.title
                            + " | Offset: " + data.offsetSeconds
                            + " | HalfRTT: " + halfRttMs + "ms");

                    updateBroadcastHud(data);
                    playMedia(data.item.url, liveAnchorOffsetMs);
                    scheduleNextSwitch(data.remainingSeconds, halfRttMs);
                    startDriftSync();
                } else {
                    Log.e("PlayIt", "Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<NowResponse> call, @NonNull Throwable t) {
                Log.e("PlayIt", "Network failed: " + t.getMessage());
            }
        });
    }

    private void playMedia(String relativeUrl, long startPositionMs) {
        String fullUrl = MEDIA_BASE_URL + relativeUrl;

        MediaItem mediaItem = MediaItem.fromUri(fullUrl);
        player.setPlaybackSpeed(1.0f);
        player.setMediaItem(mediaItem);
        player.seekTo(startPositionMs);
        player.prepare();
        player.play();
    }

    private void scheduleNextSwitch(double remainingSeconds, long halfRttMs) {
        if (switchRunnable != null) {
            handler.removeCallbacks(switchRunnable);
        }
        long delayMs = Math.max(500, (long) (remainingSeconds * 1000) - halfRttMs + 200);
        Log.d("PlayIt", "Next switch in " + (delayMs / 1000.0) + " seconds");
        switchRunnable = () -> fetchNow(adsEnabled);
        handler.postDelayed(switchRunnable, delayMs);
    }

    private void startDriftSync() {
        handler.removeCallbacks(syncRunnable);
        handler.postDelayed(syncRunnable, 1000);
    }

     @Override
     protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (player != null) {
            player.release();
            player = null;
        }
    }
}


