package dev.arina.wallpaperchanger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.WallpaperManager;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

import java.io.InputStream;

public class MyService extends Service {

    private static final String CHANNEL_ID = "wallpaper_channel";
    private static final int NOTIFICATION_ID = 101;
    private static final long INTERVAL = 10000;

    public static volatile boolean isRunning = false;

    private HandlerThread workerThread;
    private Handler handler;

    private WallpaperManager wallpaperManager;
    private NotificationManager notificationManager;

    private int currentIndex = 0;

    private final int[] wallpapers = {
            R.drawable.wallpaper_1,
            R.drawable.wallpaper_2,
            R.drawable.wallpaper_3
    };

    private final Runnable wallpaperRunnable = new Runnable() {

        @Override
        public void run() {

            if (!isRunning) {
                return;
            }

            changeWallpaper();

            if (isRunning) {
                handler.postDelayed(this, INTERVAL);
            }
        }
    };

    @Override
    public void onCreate() {

        super.onCreate();

        wallpaperManager = WallpaperManager.getInstance(this);

        notificationManager =
                getSystemService(NotificationManager.class);

        createNotificationChannel();

        workerThread = new HandlerThread("WallpaperThread");
        workerThread.start();

        handler = new Handler(workerThread.getLooper());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent != null && "stop".equals(intent.getAction())) {

            stopServiceProperly();

            return START_NOT_STICKY;
        }

        if (!isRunning) {

            isRunning = true;

            int serviceType = 0;

            if (Build.VERSION.SDK_INT >= 34) {

                serviceType =
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
            }

            ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    buildNotification("Wallpaper service started"),
                    serviceType
            );

            handler.post(wallpaperRunnable);
        }

        return START_STICKY;
    }

    private void changeWallpaper() {

        try (InputStream stream = getResources()
                .openRawResource(wallpapers[currentIndex])) {

            wallpaperManager.setStream(
                    stream,
                    null,
                    true,
                    WallpaperManager.FLAG_SYSTEM
            );

            Log.d(
                    "WallpaperService",
                    "Wallpaper changed: " + (currentIndex + 1)
            );

            if (isRunning) {

                notificationManager.notify(
                        NOTIFICATION_ID,
                        buildNotification(
                                "Wallpaper " + (currentIndex + 1)
                                        + " of " + wallpapers.length
                        )
                );
            }

            currentIndex =
                    (currentIndex + 1) % wallpapers.length;

        } catch (Exception e) {

            Log.e(
                    "WallpaperService",
                    "Error changing wallpaper",
                    e
            );
        }
    }

    private void createNotificationChannel() {

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Wallpaper Service",
                NotificationManager.IMPORTANCE_LOW
        );

        channel.setDescription(
                "Automatic wallpaper changing service"
        );

        notificationManager.createNotificationChannel(channel);
    }

    private Notification buildNotification(String text) {

        Intent openIntent = new Intent(
                this,
                MainActivity.class
        );

        PendingIntent openPendingIntent =
                PendingIntent.getActivity(
                        this,
                        0,
                        openIntent,
                        PendingIntent.FLAG_IMMUTABLE
                );

        Intent stopIntent = new Intent(
                this,
                MyService.class
        );

        stopIntent.setAction("stop");

        PendingIntent stopPendingIntent =
                PendingIntent.getService(
                        this,
                        1,
                        stopIntent,
                        PendingIntent.FLAG_IMMUTABLE
                );

        return new NotificationCompat.Builder(this, CHANNEL_ID)

                .setContentTitle("WallpaperChanger")
                .setContentText(text)

                .setSmallIcon(android.R.drawable.ic_menu_gallery)

                .setContentIntent(openPendingIntent)

                .addAction(
                        android.R.drawable.ic_media_pause,
                        "Stop",
                        stopPendingIntent
                )

                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .build();
    }

    private void stopServiceProperly() {

        isRunning = false;

        handler.removeCallbacks(wallpaperRunnable);

        ServiceCompat.stopForeground(
                this,
                ServiceCompat.STOP_FOREGROUND_REMOVE
        );

        stopSelf();
    }

    @Override
    public void onDestroy() {

        isRunning = false;

        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }

        if (workerThread != null) {
            workerThread.quitSafely();
        }

        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {

        return null;
    }
}