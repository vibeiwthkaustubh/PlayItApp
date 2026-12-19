package com.example.playit;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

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

    private boolean adsEnabled = true;

    private long liveAnchorOffsetMs = 0;
    private long liveAnchorTimeMs = 0;

    private Runnable switchRunnable;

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
            if (player != null) {
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        adsEnabled = getIntent().getBooleanExtra("ADS_ENABLED", true);

        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                        15000, // minBufferMs
                        30000, // maxBufferMs
                        1000,  // bufferForPlaybackMs
                        1500   // bufferForPlaybackAfterRebufferMs
                )
                .build();

        playerView = findViewById(R.id.playerView);
        player = new ExoPlayer.Builder(this)
                .setLoadControl(loadControl)
                .build();
        playerView.setPlayer(player);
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

                    Log.d("PlayIt", "Ads: " + ads
                            + " | Title: " + data.item.title
                            + " | Offset: " + data.offsetSeconds
                            + " | HalfRTT: " + halfRttMs + "ms");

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