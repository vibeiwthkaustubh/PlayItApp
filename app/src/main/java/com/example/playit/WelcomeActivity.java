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

public class WelcomeActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private GoogleAuthHelper authHelper;
    private View btnGoogleSignIn;
    private TextView tvSignInLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        // Returning signed-in users skip straight to HomeActivity
        if (sessionManager.isLoggedIn()) {
            goToHome();
            return;
        }

        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        setContentView(R.layout.activity_welcome);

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

        authHelper = new GoogleAuthHelper(this);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        tvSignInLabel = findViewById(R.id.tvSignInLabel);

        btnGoogleSignIn.setOnClickListener(v -> startGoogleSignIn());
        findViewById(R.id.btnSkipGuest).setOnClickListener(v -> goToHome());
    }

    private void startGoogleSignIn() {
        btnGoogleSignIn.setEnabled(false);
        tvSignInLabel.setText("SIGNING IN...");

        authHelper.launchButtonSignIn(this, new GoogleAuthHelper.AuthCallback() {
            @Override
            public void onSuccess(String email, String displayName, String photoUri) {
                goToHome();
            }

            @Override
            public void onError(String message) {
                btnGoogleSignIn.setEnabled(true);
                tvSignInLabel.setText("G   CONTINUE WITH GOOGLE");
                Toast.makeText(WelcomeActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void goToHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        startActivity(intent);
        finish();
    }
}