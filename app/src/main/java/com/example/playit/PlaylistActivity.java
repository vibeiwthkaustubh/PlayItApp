package com.example.playit;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import android.content.Intent;

public class PlaylistActivity extends AppCompatActivity {

    private static final String TAG = "PlayItPlaylist";

    private MaterialCardView tabWithAds;
    private MaterialCardView tabWithoutAds;
    private TextView tvTabWithAds;
    private TextView tvTabWithoutAds;

    private View loadingContainer;
    private View errorContainer;
    private TextView tvErrorMessage;
    private RecyclerView rvMovies;

    private MovieAdapter adapter;
    private boolean adsEnabled = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        setContentView(R.layout.activity_playlist);

        View mainView = findViewById(R.id.main);
        int padLeft = mainView.getPaddingLeft();
        int padTop = mainView.getPaddingTop();
        int padRight = mainView.getPaddingRight();
        int padBottom = mainView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    padLeft + systemBars.left,
                    padTop + systemBars.top,
                    padRight + systemBars.right,
                    padBottom + systemBars.bottom
            );
            return insets;
        });

        tabWithAds = findViewById(R.id.tabWithAds);
        tabWithoutAds = findViewById(R.id.tabWithoutAds);
        tvTabWithAds = findViewById(R.id.tvTabWithAds);
        tvTabWithoutAds = findViewById(R.id.tvTabWithoutAds);

        loadingContainer = findViewById(R.id.loadingContainer);
        errorContainer = findViewById(R.id.errorContainer);
        tvErrorMessage = findViewById(R.id.tvErrorMessage);
        rvMovies = findViewById(R.id.rvMovies);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnRetry).setOnClickListener(v -> fetchMovies());

        tabWithAds.setOnClickListener(v -> {
            adsEnabled = true;
            updateModeToggleUi();
        });

        tabWithoutAds.setOnClickListener(v -> {
            adsEnabled = false;
            updateModeToggleUi();
        });

        adapter = new MovieAdapter(this::openOnDemandPlayer);
        rvMovies.setLayoutManager(new LinearLayoutManager(this));
        rvMovies.setAdapter(adapter);

        updateModeToggleUi();
        fetchMovies();
    }

    private void updateModeToggleUi() {
        if (adsEnabled) {
            tabWithAds.setCardBackgroundColor(Color.parseColor("#D9FF00"));
            tabWithAds.setStrokeWidth(0);
            tvTabWithAds.setTextColor(Color.parseColor("#0A0A0C"));

            tabWithoutAds.setCardBackgroundColor(Color.parseColor("#16161C"));
            tabWithoutAds.setStrokeColor(Color.parseColor("#27272A"));
            tabWithoutAds.setStrokeWidth(2);
            tvTabWithoutAds.setTextColor(Color.parseColor("#8A8A96"));
        } else {
            tabWithoutAds.setCardBackgroundColor(Color.parseColor("#F4F3EE"));
            tabWithoutAds.setStrokeWidth(0);
            tvTabWithoutAds.setTextColor(Color.parseColor("#0A0A0C"));

            tabWithAds.setCardBackgroundColor(Color.parseColor("#16161C"));
            tabWithAds.setStrokeColor(Color.parseColor("#27272A"));
            tabWithAds.setStrokeWidth(2);
            tvTabWithAds.setTextColor(Color.parseColor("#8A8A96"));
        }
    }

    private void fetchMovies() {
        loadingContainer.setVisibility(View.VISIBLE);
        errorContainer.setVisibility(View.GONE);
        rvMovies.setVisibility(View.GONE);

        ApiClient.getApi().getMovies().enqueue(new Callback<List<PlaylistItem>>() {
            @Override
            public void onResponse(@NonNull Call<List<PlaylistItem>> call, @NonNull Response<List<PlaylistItem>> response) {
                if (isFinishing() || isDestroyed()) return;

                if (response.isSuccessful() && response.body() != null) {
                    adapter.setMovies(response.body());
                    loadingContainer.setVisibility(View.GONE);
                    rvMovies.setVisibility(View.VISIBLE);
                } else {
                    showError("Server error (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<PlaylistItem>> call, @NonNull Throwable t) {
                if (isFinishing() || isDestroyed()) return;
                Log.e(TAG, "Failed to fetch movies: " + t.getMessage());
                showError("Network error. Tap Retry.");
            }
        });
    }

    private void showError(String message) {
        loadingContainer.setVisibility(View.GONE);
        rvMovies.setVisibility(View.GONE);
        errorContainer.setVisibility(View.VISIBLE);
        tvErrorMessage.setText(message);
    }

    private void openOnDemandPlayer(PlaylistItem movie) {
        Intent intent = new Intent(this, OnDemandPlayerActivity.class);
        intent.putExtra(OnDemandPlayerActivity.EXTRA_MOVIE_ID, movie.id);
        intent.putExtra(OnDemandPlayerActivity.EXTRA_MOVIE_TITLE, movie.title);
        intent.putExtra(OnDemandPlayerActivity.EXTRA_ADS_ENABLED, adsEnabled);
        startActivity(intent);
    }
}