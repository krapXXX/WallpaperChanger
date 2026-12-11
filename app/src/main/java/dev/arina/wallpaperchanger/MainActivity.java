package dev.arina.wallpaperchanger;

import android.Manifest;
import android.app.WallpaperManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class MainActivity extends AppCompatActivity {

    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        WindowInsetsControllerCompat controller =
                new WindowInsetsControllerCompat(
                        getWindow(),
                        getWindow().getDecorView()
                );

        controller.setAppearanceLightStatusBars(true);
        controller.setAppearanceLightNavigationBars(true);

        tvStatus = findViewById(R.id.tvStatus);

        findViewById(R.id.btnStart).setOnClickListener(v -> {

            startWallpaperService();
        });

        findViewById(R.id.btnStop).setOnClickListener(v -> {

            stopWallpaperService();
        });

        requestNotificationPermission();

        updateStatus(MyService.isRunning);
    }

    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= 33) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{
                                Manifest.permission.POST_NOTIFICATIONS
                        },
                        100
                );
            }
        }
    }

    private void startWallpaperService() {

        if (MyService.isRunning) {

            Toast.makeText(
                    this,
                    "Service is already running",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        WallpaperManager manager =
                WallpaperManager.getInstance(this);

        if (!manager.isWallpaperSupported()
                || !manager.isSetWallpaperAllowed()) {

            Toast.makeText(
                    this,
                    "Wallpaper changing is not allowed",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent intent = new Intent(
                this,
                MyService.class
        );

        intent.setAction("start");

        ContextCompat.startForegroundService(
                this,
                intent
        );

        updateStatus(true);

        Toast.makeText(
                this,
                "Service started!",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void stopWallpaperService() {

        Intent intent = new Intent(
                this,
                MyService.class
        );

        stopService(intent);

        updateStatus(false);

        Toast.makeText(
                this,
                "Service stopped!",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void updateStatus(boolean running) {

        if (running) {

            tvStatus.setText("● Service running");

            tvStatus.setTextColor(
                    Color.parseColor("#2F9E44")
            );

        } else {

            tvStatus.setText("● Service stopped");

            tvStatus.setTextColor(
                    Color.parseColor("#E03131")
            );
        }
    }

    @Override
    protected void onResume() {

        super.onResume();

        updateStatus(MyService.isRunning);
    }
}