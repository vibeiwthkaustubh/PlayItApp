package com.example.playit;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;

import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    private static final String[] FUN_PROMPTS = {
            "✦ Popcorn ready? Pick your stream below.",
            "✦ Lights down, volume up. Showtime.",
            "✦ Just one movie... or maybe two.",
            "✦ Live clock or on-demand—your call.",
            "✦ Snacks secured. Let's roll."
    };

    private SessionManager sessionManager;
    private GoogleAuthHelper authHelper;

    private ImageView ivProfilePic;
    private TextView tvAvatarInitial;
    private TextView tvAccountTitle;
    private TextView tvAccountSubtitle;
    private TextView tvHeroGreeting;
    private TextView tvFunPrompt;
    private View btnGoogleSignIn;
    private View btnSignOut;

    private int promptIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        setContentView(R.layout.activity_home);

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

        sessionManager = new SessionManager(this);
        authHelper = new GoogleAuthHelper(this);

        ivProfilePic = findViewById(R.id.ivProfilePic);
        tvAvatarInitial = findViewById(R.id.tvAvatarInitial);
        tvAccountTitle = findViewById(R.id.tvAccountTitle);
        tvAccountSubtitle = findViewById(R.id.tvAccountSubtitle);
        tvHeroGreeting = findViewById(R.id.tvHeroGreeting);
        tvFunPrompt = findViewById(R.id.tvFunPrompt);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        btnSignOut = findViewById(R.id.btnSignOut);

        findViewById(R.id.cardWithoutAds).setOnClickListener(v -> openLivePlayer(false));
        findViewById(R.id.cardWithAds).setOnClickListener(v -> openLivePlayer(true));
        findViewById(R.id.cardPlaylist).setOnClickListener(v -> openPlaylist());

        tvFunPrompt.setOnClickListener(v -> cycleFunPrompt());

        btnGoogleSignIn.setOnClickListener(v ->
                authHelper.launchButtonSignIn(this, authCallback)
        );

        btnSignOut.setOnClickListener(v ->
                authHelper.signOut(this, () -> {
                    Toast.makeText(this, "Signed out", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, WelcomeActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
        );

        updateAccountUi();
    }

    private final GoogleAuthHelper.AuthCallback authCallback = new GoogleAuthHelper.AuthCallback() {
        @Override
        public void onSuccess(String email, String displayName, String photoUri) {
            updateAccountUi();
            String first = extractFirstName(displayName, email);
            Toast.makeText(HomeActivity.this, "Welcome, " + first + "!", Toast.LENGTH_SHORT).show();
        }

        @Override
        public void onError(String message) {
            Toast.makeText(HomeActivity.this, message, Toast.LENGTH_SHORT).show();
        }
    };

    private void cycleFunPrompt() {
        promptIndex = (promptIndex + 1) % FUN_PROMPTS.length;
        tvFunPrompt.setText(FUN_PROMPTS[promptIndex]);
        tvFunPrompt.animate()
                .scaleX(1.04f)
                .scaleY(1.04f)
                .setDuration(90)
                .withEndAction(() -> tvFunPrompt.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(90)
                        .start())
                .start();
    }

    private void updateAccountUi() {
        if (sessionManager.isLoggedIn()) {
            String fullName = sessionManager.getDisplayName();
            String email = sessionManager.getEmail();
            String photoUri = sessionManager.getPhotoUri();
            String firstName = extractFirstName(fullName, email);

            tvAccountTitle.setText(!fullName.isEmpty() ? fullName : firstName);
            tvAccountSubtitle.setText(email);
            tvHeroGreeting.setText("HI " + firstName.toUpperCase(Locale.US) + ",\nREADY TO WATCH?");

            String initial = firstName.isEmpty() ? "P" : firstName.substring(0, 1).toUpperCase(Locale.US);
            tvAvatarInitial.setText(initial);

            if (photoUri != null && !photoUri.isEmpty()) {
                ivProfilePic.setVisibility(View.VISIBLE);
                Glide.with(this)
                        .load(photoUri)
                        .circleCrop()
                        .into(ivProfilePic);
            } else {
                ivProfilePic.setVisibility(View.GONE);
            }

            btnGoogleSignIn.setVisibility(View.GONE);
            btnSignOut.setVisibility(View.VISIBLE);
        } else {
            tvAccountTitle.setText("Guest Session");
            tvAccountSubtitle.setText("Sign in with Google");
            tvHeroGreeting.setText("HI GUEST,\nREADY TO WATCH?");
            tvAvatarInitial.setText("G");
            ivProfilePic.setVisibility(View.GONE);

            btnGoogleSignIn.setVisibility(View.VISIBLE);
            btnSignOut.setVisibility(View.GONE);
        }
    }

    private String extractFirstName(String displayName, String email) {
        if (displayName != null && !displayName.trim().isEmpty()) {
            String[] parts = displayName.trim().split("\\s+");
            if (parts.length > 0 && !parts[0].isEmpty()) {
                return parts[0];
            }
        }
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@'));
        }
        return "FRIEND";
    }

    private void openLivePlayer(boolean adsEnabled) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("ADS_ENABLED", adsEnabled);
        startActivity(intent);
    }

    private void openPlaylist() {
        startActivity(new Intent(this, PlaylistActivity.class));
    }
}