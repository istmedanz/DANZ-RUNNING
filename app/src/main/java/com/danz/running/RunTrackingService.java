package com.danz.running;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;

public class RunTrackingService extends Service {

    public static final String START = "START";
    public static final String PAUSE = "PAUSE";
    public static final String RESUME = "RESUME";
    public static final String STOP = "STOP";

    private LocationManager locationManager;
    private Location lastLocation;

    private Handler handler = new Handler(Looper.getMainLooper());

    private double distance = 0;
    private long accumulated = 0;
    private long segmentStart = 0;

    private boolean tracking = false;
    private boolean paused = false;

    private static final String CHANNEL = "danz_running_gps";

    private final LocationListener listener = location -> {
        if (!tracking || paused) return;

        if (location.hasAccuracy() && location.getAccuracy() > 35) {
            return;
        }

        if (lastLocation != null) {
            float meters = lastLocation.distanceTo(location);

            if (meters >= 1.5f && meters <= 100f) {
                distance += meters / 1000.0;
            }
        }

        lastLocation = location;
        saveState();
    };

    private final Runnable clock = new Runnable() {
        @Override
        public void run() {
            if (tracking) {
                saveState();
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();

        locationManager =
            (LocationManager) getSystemService(LOCATION_SERVICE);

        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent == null) return START_NOT_STICKY;

        String action = intent.getAction();

        if (START.equals(action)) {
            startTracking();
        } else if (PAUSE.equals(action)) {
            pauseTracking();
        } else if (RESUME.equals(action)) {
            resumeTracking();
        } else if (STOP.equals(action)) {
            stopTracking();
        }

        return START_STICKY;
    }

    private void startTracking() {
        if (tracking) return;

        startForeground(1, buildNotification());

        distance = 0;
        accumulated = 0;
        segmentStart = SystemClock.elapsedRealtime();

        tracking = true;
        paused = false;

        requestGPS();
        saveState();

        handler.post(clock);
    }

    private void requestGPS() {
        try {
            if (checkSelfPermission(
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return;
            }

            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000,
                0,
                listener,
                Looper.getMainLooper()
            );

        } catch (SecurityException e) {
            stopTracking();
        }
    }

    private void pauseTracking() {
        if (!tracking || paused) return;

        accumulated += SystemClock.elapsedRealtime() - segmentStart;
        paused = true;

        locationManager.removeUpdates(listener);
        lastLocation = null;

        saveState();
    }

    private void resumeTracking() {
        if (!tracking || !paused) return;

        paused = false;
        segmentStart = SystemClock.elapsedRealtime();

        requestGPS();
        saveState();
    }

    private void stopTracking() {
        if (!tracking) return;

        if (!paused) {
            accumulated += SystemClock.elapsedRealtime() - segmentStart;
        }

        tracking = false;
        paused = false;

        locationManager.removeUpdates(listener);
        handler.removeCallbacks(clock);

        android.content.SharedPreferences.Editor editor =
            getSharedPreferences("danz_running", MODE_PRIVATE).edit();

        editor.putBoolean("tracking", false);
        editor.putBoolean("paused", false);
        editor.putBoolean("finished", true);
        editor.putLong("elapsed", accumulated);
        editor.putFloat("distance", (float) distance);
        editor.apply();

        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private long getElapsed() {
        if (!tracking) return accumulated;

        if (paused) return accumulated;

        return accumulated +
            SystemClock.elapsedRealtime() - segmentStart;
    }

    private void saveState() {
        android.content.SharedPreferences.Editor editor =
            getSharedPreferences("danz_running", MODE_PRIVATE).edit();

        editor.putBoolean("tracking", tracking);
        editor.putBoolean("paused", paused);
        editor.putLong("elapsed", getElapsed());
        editor.putFloat("distance", (float) distance);
        editor.apply();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL,
                "DANZ RUNNING GPS",
                NotificationManager.IMPORTANCE_LOW
            );

            NotificationManager manager =
                getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(this, CHANNEL);
        } else {
            builder = new Notification.Builder(this);
        }

        return builder
            .setContentTitle("DANZ RUNNING")
            .setContentText("GPS running tracker aktif")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(clock);

        if (locationManager != null) {
            locationManager.removeUpdates(listener);
        }

        super.onDestroy();
    }

    @Override
    public android.os.IBinder onBind(Intent intent) {
        return null;
    }
}
