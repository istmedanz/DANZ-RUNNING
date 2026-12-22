package com.danz.running;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {

    int bg = Color.rgb(10,13,18);
    int panel = Color.rgb(22,27,35);
    int neon = Color.rgb(180,255,45);
    int white = Color.WHITE;
    int gray = Color.rgb(150,160,170);

    TextView distanceText, paceText, durationText;
    TextView speedText, timerText, statusText;

    Button runButton, finishButton;

    Handler handler = new Handler();

    android.content.SharedPreferences prefs;

    static final int REQUEST_LOCATION = 100;

    Runnable refresh = new Runnable() {
        @Override
        public void run() {
            updateStats();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);

        prefs = getSharedPreferences("danz_running", MODE_PRIVATE);

        createUI();

        handler.post(refresh);
    }

    private void createUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);

        LinearLayout root = new LinearLayout(this);
        root.setPadding(22,25,22,25);
        root.setOrientation(1);

        scroll.addView(root);

        TextView logo = text("DANZ RUNNING",28,neon);
        logo.setTypeface(null,1);
        root.addView(logo);

        root.addView(text("YOUR RUN. YOUR LIMIT.",12,gray));

        space(root,25);

        root.addView(text("LIVE GPS ACTIVITY",15,gray));

        LinearLayout row1 = new LinearLayout(this);
        row1.addView(card("DISTANCE","0.00","KM"));
        row1.addView(card("PACE","--:--","/KM"));
        root.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.addView(card("DURATION","00:00","TIME"));
        row2.addView(card("SPEED","0.0","KM/H"));
        root.addView(row2);

        space(root,25);

        root.addView(text("YOUR RUN SESSION",23,white));

        statusText = text("GPS READY",13,gray);
        root.addView(statusText);

        space(root,15);

        timerText = text("00:00:00",43,neon);
        timerText.setGravity(Gravity.CENTER);
        timerText.setTypeface(null,1);
        root.addView(timerText);

        space(root,20);

        runButton = new Button(this);
        runButton.setText("START RUNNING");
        runButton.setTextColor(Color.BLACK);
        runButton.setTextSize(16);
        runButton.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(neon)
        );

        root.addView(runButton);

        finishButton = new Button(this);
        finishButton.setText("FINISH RUN");
        finishButton.setTextColor(white);
        finishButton.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(190,55,55)
            )
        );

        root.addView(finishButton);

        runButton.setOnClickListener(v -> runAction());

        finishButton.setOnClickListener(v -> finishRun());

        space(root,25);

        root.addView(text("GPS TRACKING",18,neon));
        root.addView(text(
            "Live distance is calculated from GPS location updates.",
            13,gray
        ));

        space(root,20);

        root.addView(text("POWERED BY DANZ",12,gray));

        setContentView(scroll);
    }

    private void runAction() {
        boolean tracking = prefs.getBoolean("tracking",false);
        boolean paused = prefs.getBoolean("paused",false);

        if (!tracking) {
            if (checkSelfPermission(
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                    new String[]{
                        android.Manifest.permission.ACCESS_FINE_LOCATION,
                        android.Manifest.permission.ACCESS_COARSE_LOCATION,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    },
                    REQUEST_LOCATION
                );
                return;
            }

            startServiceAction(RunTrackingService.START);
            runButton.setText("PAUSE RUNNING");

        } else if (!paused) {
            startServiceAction(RunTrackingService.PAUSE);
            runButton.setText("RESUME RUNNING");

        } else {
            startServiceAction(RunTrackingService.RESUME);
            runButton.setText("PAUSE RUNNING");
        }
    }

    private void startServiceAction(String action) {
        Intent intent = new Intent(this, RunTrackingService.class);
        intent.setAction(action);

        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void finishRun() {
        if (prefs.getBoolean("tracking",false)) {
            startServiceAction(RunTrackingService.STOP);
            statusText.setText("RUN FINISHED");
            runButton.setText("START RUNNING");
        }
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] results
    ) {
        super.onRequestPermissionsResult(
            requestCode,permissions,results
        );

        if (requestCode == REQUEST_LOCATION) {
            boolean fine = checkSelfPermission(
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED;

            if (fine) {
                startServiceAction(RunTrackingService.START);
                runButton.setText("PAUSE RUNNING");
            } else {
                statusText.setText("PRECISE GPS PERMISSION REQUIRED");
            }
        }
    }

    private void updateStats() {
        float distance = prefs.getFloat("distance",0);
        long elapsed = prefs.getLong("elapsed",0);

        boolean tracking = prefs.getBoolean("tracking",false);
        boolean paused = prefs.getBoolean("paused",false);

        long seconds = elapsed / 1000;

        String time = String.format(
            "%02d:%02d:%02d",
            seconds/3600,
            (seconds%3600)/60,
            seconds%60
        );

        timerText.setText(time);

        if (distanceText != null) {
            distanceText.setText(String.format("%.2f",distance));
            durationText.setText(String.format(
                "%02d:%02d",
                seconds/60,seconds%60
            ));

            double speed = elapsed > 0
                ? distance * 3600000.0 / elapsed : 0;

            speedText.setText(String.format("%.1f",speed));

            if (distance > 0.01) {
                double paceSeconds = (elapsed / 1000.0) / distance;

                int mins = (int)(paceSeconds/60);
                int secs = (int)(paceSeconds%60);

                paceText.setText(String.format("%d:%02d",mins,secs));
            } else {
                paceText.setText("--:--");
            }
        }

        if (tracking) {
            statusText.setText(paused ? "RUN PAUSED" : "GPS TRACKING ACTIVE");
            runButton.setText(paused ? "RESUME RUNNING" : "PAUSE RUNNING");
        } else if (prefs.getBoolean("finished",false)) {
            statusText.setText("RUN FINISHED");
        } else {
            statusText.setText("GPS READY");
            runButton.setText("START RUNNING");
        }
    }

    private LinearLayout card(String title,String value,String unit) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(15,17,10,17);
        box.setBackgroundColor(panel);

        TextView a = text(title,12,gray);
        TextView b = text(value,27,neon);
        TextView c = text(unit,11,gray);

        box.addView(a);
        box.addView(b);
        box.addView(c);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(0,-2,1);

        lp.setMargins(0,5,7,5);
        box.setLayoutParams(lp);

        if (title.equals("DISTANCE")) distanceText=b;
        if (title.equals("PACE")) paceText=b;
        if (title.equals("DURATION")) durationText=b;
        if (title.equals("SPEED")) speedText=b;

        return box;
    }

    private TextView text(String value,int size,int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private void space(LinearLayout root,int height) {
        View v = new View(this);
        root.addView(v,new LinearLayout.LayoutParams(1,height));
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refresh);
        super.onDestroy();
    }
}
