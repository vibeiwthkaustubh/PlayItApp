package com.example.playit;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Random;

public class PlayItApp extends Application implements Application.ActivityLifecycleCallbacks {

    private static final String[] FUNNY_MESSAGES = {
            "We tried streaming movies via telepathy, but your internet is off. Reconnect so we can keep serving the goods!",
            "Plot twist: the Wi-Fi left the chat. We can't serve cinema without internet—turn it back on!",
            "Your popcorn is ready, our servers are ready, only your internet didn't show up.",
            "Breaking news: we can't beam HD video through thin air alone. Reconnect to resume the binge!"
    };

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private ConnectivityManager connectivityManager;
    private Activity currentActivity;
    private Dialog offlineDialog;
    private boolean isOffline = false;

    private final Runnable showOfflineRunnable = () -> {
        if (!hasInternetConnection()) {
            isOffline = true;
            showOfflineDialogIfNeeded();
        }
    };

    private final ConnectivityManager.NetworkCallback networkCallback =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(@NonNull Network network) {
                    mainHandler.removeCallbacks(showOfflineRunnable);
                    mainHandler.post(() -> {
                        isOffline = false;
                        dismissOfflineDialog();
                    });
                }

                @Override
                public void onLost(@NonNull Network network) {
                    // Brief delay prevents flicker when switching between Wi-Fi and 5G
                    mainHandler.removeCallbacks(showOfflineRunnable);
                    mainHandler.postDelayed(showOfflineRunnable, 500);
                }
            };

    @Override
    public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(this);

        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        isOffline = !hasInternetConnection();

        if (connectivityManager != null) {
            connectivityManager.registerDefaultNetworkCallback(networkCallback);
        }
    }

    private boolean hasInternetConnection() {
        if (connectivityManager == null) return false;
        Network activeNetwork = connectivityManager.getActiveNetwork();
        if (activeNetwork == null) return false;
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(activeNetwork);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void showOfflineDialogIfNeeded() {
        if (currentActivity == null || currentActivity.isFinishing() || currentActivity.isDestroyed()) {
            return;
        }
        if (offlineDialog != null && offlineDialog.isShowing()) {
            return;
        }

        offlineDialog = new Dialog(currentActivity);
        offlineDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        offlineDialog.setContentView(R.layout.dialog_no_internet);
        offlineDialog.setCancelable(false);

        if (offlineDialog.getWindow() != null) {
            offlineDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            offlineDialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }

        TextView tvMessage = offlineDialog.findViewById(R.id.tvOfflineMessage);
        tvMessage.setText(FUNNY_MESSAGES[random.nextInt(FUNNY_MESSAGES.length)]);

        offlineDialog.findViewById(R.id.btnRetryNetwork).setOnClickListener(v -> {
            if (hasInternetConnection()) {
                isOffline = false;
                dismissOfflineDialog();
            } else {
                Toast.makeText(currentActivity, "Still offline—check Wi-Fi or mobile data!", Toast.LENGTH_SHORT).show();
            }
        });

        offlineDialog.show();
    }

    private void dismissOfflineDialog() {
        if (offlineDialog != null) {
            try {
                if (offlineDialog.isShowing()) {
                    offlineDialog.dismiss();
                }
            } catch (Exception ignored) {
            }
            offlineDialog = null;
        }
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        currentActivity = activity;
        isOffline = !hasInternetConnection();
        if (isOffline) {
            showOfflineDialogIfNeeded();
        } else {
            dismissOfflineDialog();
        }
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
        if (currentActivity == activity) {
            dismissOfflineDialog();
            currentActivity = null;
        }
    }

    @Override public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {}
    @Override public void onActivityStarted(@NonNull Activity a) {}
    @Override public void onActivityStopped(@NonNull Activity a) {}
    @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle out) {}
    @Override public void onActivityDestroyed(@NonNull Activity a) {}
} 