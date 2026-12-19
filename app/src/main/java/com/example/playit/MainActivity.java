package com.example.playit;

import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.common.MediaItem;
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

        playerView = findViewById(R.id.playerView);
        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);

        fetchNow(true);
    }

    private void fetchNow(boolean ads) {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        LiveApi api = retrofit.create(LiveApi.class);

        api.getNow(ads).enqueue(new Callback<NowResponse>() {
            @Override
            public void onResponse(@NonNull Call<NowResponse> call, @NonNull Response<NowResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    NowResponse data = response.body();
                    Log.d("PlayIt", "Title: " + data.item.title
                            + " | URL: " + data.item.url
                            + " | Offset: " + data.offsetSeconds);

                    playMedia(data.item.url, data.offsetSeconds);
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

    private void playMedia(String relativeUrl, double offsetSeconds) {
        String fullUrl = MEDIA_BASE_URL + relativeUrl;
        long startPositionMs = (long) (offsetSeconds * 1000);

        MediaItem mediaItem = MediaItem.fromUri(fullUrl);
        player.setMediaItem(mediaItem);
        player.seekTo(startPositionMs);
        player.prepare();
        player.play();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) {
            player.release();
            player = null;
        }
    }
}