package com.example.playit;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class HomeActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private GoogleAuthHelper authHelper;

    private TextView tvAccountTitle;
    private TextView tvAccountSubtitle;
    private View btnGoogleSignIn;
    private View btnSignOut;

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

        tvAccountTitle = findViewById(R.id.tvAccountTitle);
        tvAccountSubtitle = findViewById(R.id.tvAccountSubtitle);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        btnSignOut = findViewById(R.id.btnSignOut);

        findViewById(R.id.cardWithoutAds).setOnClickListener(v -> openLivePlayer(false));
        findViewById(R.id.cardWithAds).setOnClickListener(v -> openLivePlayer(true));
        findViewById(R.id.cardPlaylist).setOnClickListener(v -> openPlaylist());

        btnGoogleSignIn.setOnClickListener(v -> {
            if (isClientIdMissing()) {
                Toast.makeText(this, "Set WEB_CLIENT_ID in GoogleAuthHelper.java first", Toast.LENGTH_LONG).show();
                return;
            }
            authHelper.launchButtonSignIn(this, authCallback);
        });

        btnSignOut.setOnClickListener(v ->
                authHelper.signOut(this, () -> {
                    updateAccountUi();
                    Toast.makeText(this, "Signed out", Toast.LENGTH_SHORT).show();
                })
        );

        updateAccountUi();

        // Trigger Credential Manager bottom sheet automatically if not signed in and Web Client ID is configured
        if (!sessionManager.isLoggedIn() && !isClientIdMissing()) {
            authHelper.launchBottomSheetSignIn(this, authCallback);
        }
    }

    private final GoogleAuthHelper.AuthCallback authCallback = new GoogleAuthHelper.AuthCallback() {
        @Override
        public void onSuccess(String email, String displayName, String photoUri) {
            updateAccountUi();
            Toast.makeText(HomeActivity.this, "Welcome, " + (displayName != null && !displayName.isEmpty() ? displayName : email), Toast.LENGTH_SHORT).show();
        }

        @Override
        public void onError(String message) {
            Toast.makeText(HomeActivity.this, message, Toast.LENGTH_SHORT).show();
        }
    };

    private boolean isClientIdMissing() {
        return GoogleAuthHelper.WEB_CLIENT_ID.startsWith("YOUR_");
    }

    private void updateAccountUi() {
        if (sessionManager.isLoggedIn()) {
            String name = sessionManager.getDisplayName();
            String email = sessionManager.getEmail();
            tvAccountTitle.setText(!name.isEmpty() ? name : "Signed In");
            tvAccountSubtitle.setText(email);
            btnGoogleSignIn.setVisibility(View.GONE);
            btnSignOut.setVisibility(View.VISIBLE);
        } else {
            tvAccountTitle.setText("Guest Session");
            tvAccountSubtitle.setText("Sign in with Google");
            btnGoogleSignIn.setVisibility(View.VISIBLE);
            btnSignOut.setVisibility(View.GONE);
        }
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