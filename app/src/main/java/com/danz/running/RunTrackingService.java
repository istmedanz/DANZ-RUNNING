package com.danz.running;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import android.Manifest;
import android.content.pm.PackageManager;
import org.json.*;

public class RunTrackingService extends Service {

    public static final String START = "START";
    public static final String PAUSE = "PAUSE";
    public static final String RESUME = "RESUME";
    public static final String STOP = "STOP";

    private static final String CHANNEL = "danz_running_gps";

    private LocationManager locationManager;
    private Location lastLocation;
    private Handler handler = new Handler(Looper.getMainLooper());

    private double distance = 0;
    private long accumulated = 0;
    private long segmentStart = 0;

    private boolean tracking = false;
    private boolean paused = false;

    private JSONArray route = new JSONArray();

    private final LocationListener listener = location -> {
        if (!tracking || paused) return;

        if (location.hasAccuracy() && location.getAccuracy()>25)
            return;

        if (lastLocation==null) {
            lastLocation = location;
            addPoint(location);
            saveState();
            return;
        }

        float meters = lastLocation.distanceTo(location);
        long delta = location.getTime()-lastLocation.getTime();

        if (delta<=0) return;

        double seconds = delta/1000.0;
        double speed = meters/seconds;

        if (meters<2.0f) return;
        if (meters>60.0f || speed>12.0) return;

        distance += meters/1000.0;
        lastLocation = location;

        addPoint(location);
        saveState();
    };

    private final Runnable clock = new Runnable() {
        @Override
        public void run() {
            if (tracking) {
                saveState();
                handler.postDelayed(this,1000);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();

        locationManager = (LocationManager)
            getSystemService(LOCATION_SERVICE);

        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent,int flags,int startId) {
        if (intent==null) return START_NOT_STICKY;

        String action = intent.getAction();

        if (START.equals(action)) startTracking();
        if (PAUSE.equals(action)) pauseTracking();
        if (RESUME.equals(action)) resumeTracking();
        if (STOP.equals(action)) stopTracking();

        return START_STICKY;
    }

    private void startTracking() {
        if (tracking) return;

        distance = 0;
        accumulated = 0;
        route = new JSONArray();

        segmentStart = SystemClock.elapsedRealtime();
        tracking = true;
        paused = false;
        lastLocation = null;

        if (Build.VERSION.SDK_INT>=29) {
            startForeground(1,buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            startForeground(1,buildNotification());
        }

        requestGPS();
        saveState();
        handler.removeCallbacks(clock);
        handler.post(clock);
    }

    private void requestGPS() {
        try {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                !=PackageManager.PERMISSION_GRANTED) return;

            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000,0,listener,Looper.getMainLooper());

        } catch(SecurityException e) {
            stopTracking();
        }
    }

    private void pauseTracking() {
        if (!tracking || paused) return;

        accumulated += SystemClock.elapsedRealtime()-segmentStart;
        paused = true;

        locationManager.removeUpdates(listener);
        lastLocation = null;
        saveState();
    }

    private void resumeTracking() {
        if (!tracking || !paused) return;

        paused = false;
        segmentStart = SystemClock.elapsedRealtime();

        lastLocation = null;
        requestGPS();
        saveState();
    }

    private void stopTracking() {
        if (!tracking) return;

        if (!paused)
            accumulated += SystemClock.elapsedRealtime()-segmentStart;

        tracking = false;
        paused = false;

        locationManager.removeUpdates(listener);
        handler.removeCallbacks(clock);

        SharedPreferences prefs =
            getSharedPreferences("danz_running",MODE_PRIVATE);

        try {
            JSONArray history =
                new JSONArray(prefs.getString("history","[]"));

            JSONObject item = new JSONObject();
            item.put("distance",distance);
            item.put("elapsed",accumulated);
            item.put("date",new java.text.SimpleDateFormat(
                "dd MMM yyyy, HH:mm",
                java.util.Locale.getDefault()
            ).format(new java.util.Date()));
            item.put("route",route);

            history.put(item);

            prefs.edit()
                .putString("history",history.toString())
                .putBoolean("tracking",false)
                .putBoolean("paused",false)
                .putBoolean("finished",true)
                .putLong("elapsed",accumulated)
                .putFloat("distance",(float)distance)
                .putString("route",route.toString())
                .apply();

        } catch(Exception e) {
            saveState();
        }

        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void addPoint(Location location) {
        try {
            JSONObject p = new JSONObject();
            p.put("lat",location.getLatitude());
            p.put("lon",location.getLongitude());
            route.put(p);
        } catch(Exception ignored) {}
    }

    private long getElapsed() {
        if (!tracking || paused) return accumulated;

        return accumulated+
            SystemClock.elapsedRealtime()-segmentStart;
    }

    private void saveState() {
        getSharedPreferences("danz_running",MODE_PRIVATE)
            .edit()
            .putBoolean("tracking",tracking)
            .putBoolean("paused",paused)
            .putBoolean("finished",false)
            .putLong("elapsed",getElapsed())
            .putFloat("distance",(float)distance)
            .putString("route",route.toString())
            .apply();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT>=26) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL,"DANZ RUNNING GPS",
                NotificationManager.IMPORTANCE_LOW);

            NotificationManager manager =
                getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Notification.Builder b;

        if (Build.VERSION.SDK_INT>=26)
            b = new Notification.Builder(this,CHANNEL);
        else
            b = new Notification.Builder(this);

        return b.setContentTitle("DANZ RUNNING")
            .setContentText("GPS running tracker aktif")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(clock);

        if (locationManager!=null)
            locationManager.removeUpdates(listener);

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
