package com.danz.running;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {

    int bg = Color.rgb(10,13,18);
    int panel = Color.rgb(22,27,35);
    int neon = Color.rgb(180,255,45);
    int white = Color.WHITE;
    int gray = Color.rgb(150,160,170);

    LinearLayout root, content, nav;
    TextView distance, duration, pace, speed, status;
    Button startButton, finishButton;

    Handler handler = new Handler();
    android.content.SharedPreferences prefs;

    int currentPage = 0;
    static final int REQUEST_LOCATION = 100;

    Runnable refresh = new Runnable() {
        public void run() {
            updateStats();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);

        prefs = getSharedPreferences("danz_running", MODE_PRIVATE);

        buildLayout();
        showPage(0);

        handler.post(refresh);
    }

    private void buildLayout() {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(bg);

        content = new LinearLayout(this);
        content.setOrientation(1);
        content.setPadding(20,22,20,20);

        root.addView(content,
            new LinearLayout.LayoutParams(-1,0,1));

        nav = new LinearLayout(this);
        nav.setBackgroundColor(panel);
        nav.setPadding(5,10,5,10);

        root.addView(nav,
            new LinearLayout.LayoutParams(-1,-2));

        addNav("HOME",0);
        addNav("MAP",1);
        addNav("ACTIVITY",2);
        addNav("PROFILE",3);

        setContentView(root);
    }

    private void addNav(String name,int page) {
        TextView item = new TextView(this);
        item.setText(name);
        item.setTextSize(10);
        item.setGravity(Gravity.CENTER);
        item.setPadding(5,12,5,12);
        item.setTextColor(page == 0 ? neon : gray);

        nav.addView(item,
            new LinearLayout.LayoutParams(0,-2,1));

        item.setOnClickListener(v -> showPage(page));
    }

    private void showPage(int page) {
        currentPage = page;
        content.removeAllViews();

        nav.removeAllViews();
        addNav("HOME",0);
        addNav("MAP",1);
        addNav("ACTIVITY",2);
        addNav("PROFILE",3);

        if (page == 0) homePage();
        if (page == 1) mapPage();
        if (page == 2) activityPage();
        if (page == 3) profilePage();

        for (int i=0; i<nav.getChildCount(); i++) {
            TextView t = (TextView) nav.getChildAt(i);
            t.setTextColor(i == page ? neon : gray);
        }
    }

    private void homePage() {
        title("DANZ RUNNING", "YOUR RUN. YOUR LIMIT.");

        space(24);
        title("GOOD MORNING,", "ATHLETE");

        space(18);
        heading("YOUR PERFORMANCE");

        LinearLayout row = new LinearLayout(this);
        row.addView(statCard("TOTAL DISTANCE","0.00","KM"));
        row.addView(statCard("ACTIVITIES","0","RUNS"));
        content.addView(row);

        space(12);

        LinearLayout row2 = new LinearLayout(this);
        row2.addView(statCard("AVG PACE","--:--","/KM"));
        row2.addView(statCard("TOTAL TIME","00:00","TIME"));
        content.addView(row2);

        space(22);
        heading("WEEKLY GOAL");

        TextView goal = label("0.00 / 20.00 KM",25,neon);
        content.addView(goal);

        ProgressBar progress = new ProgressBar(
            this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(2000);
        progress.setProgress(0);
        progress.setProgressTintList(
            android.content.res.ColorStateList.valueOf(neon));
        content.addView(progress);

        space(22);
        heading("RUN SESSION");

        status = label("GPS READY",13,gray);
        content.addView(status);

        startButton = new Button(this);
        startButton.setText("START RUNNING");
        startButton.setTextColor(Color.BLACK);
        startButton.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(neon));
        content.addView(startButton);

        finishButton = new Button(this);
        finishButton.setText("FINISH RUN");
        content.addView(finishButton);

        startButton.setOnClickListener(v -> runAction());
        finishButton.setOnClickListener(v -> finishRun());

        updateStats();
    }

    private void mapPage() {
        title("LIVE GPS MAP","TRACK YOUR ROUTE");

        space(20);

        org.osmdroid.views.MapView map =
            new org.osmdroid.views.MapView(this);

        map.setTileSource(
            org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK);

        map.setMultiTouchControls(true);
        map.getController().setZoom(15.0);

        content.addView(map,
            new LinearLayout.LayoutParams(-1,0,1));

        space(10);
        heading("GPS TRACKING");
        content.addView(label(
            "Lokasi dan rute akan ditampilkan ketika GPS tersedia.",
            13,gray));
    }

    private void activityPage() {
        title("YOUR ACTIVITIES","RUNNING HISTORY");

        space(25);

        heading("RECENT RUNS");

        content.addView(label(
            "Belum ada aktivitas tersimpan.",
            15,gray));

        content.addView(label(
            "Aktivitas lari berikutnya akan muncul di sini.",
            12,gray));
    }

    private void profilePage() {
        title("ATHLETE PROFILE","DANZ RUNNING MEMBER");

        space(30);

        TextView avatar = label("D",55,neon);
        avatar.setGravity(Gravity.CENTER);
        content.addView(avatar);

        TextView name = label("DANZ ATHLETE",23,white);
        name.setGravity(Gravity.CENTER);
        content.addView(name);

        space(25);
        heading("RUNNING STATISTICS");

        LinearLayout row = new LinearLayout(this);
        row.addView(statCard("TOTAL KM","0.00","KM"));
        row.addView(statCard("TOTAL RUNS","0","RUNS"));
        content.addView(row);
    }

    private LinearLayout statCard(
        String title,String value,String unit) {

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(14,17,10,17);
        box.setBackgroundColor(panel);

        TextView a = label(title,11,gray);
        TextView b = label(value,25,neon);
        TextView c = label(unit,10,gray);

        box.addView(a);
        box.addView(b);
        box.addView(c);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(0,-2,1);

        lp.setMargins(4,4,4,4);
        box.setLayoutParams(lp);

        return box;
    }

    private void title(String a,String b) {
        TextView t = label(a,26,neon);
        t.setTypeface(null,Typeface.BOLD);
        content.addView(t);
        content.addView(label(b,11,gray));
    }

    private void heading(String value) {
        content.addView(label(value,14,white));
        space(8);
    }

    private TextView label(String value,int size,int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private void space(int h) {
        View v = new View(this);
        content.addView(v,
            new LinearLayout.LayoutParams(1,h));
    }

    private void runAction() {
        boolean tracking = prefs.getBoolean("tracking",false);
        boolean paused = prefs.getBoolean("paused",false);

        if (!tracking) {
            if (checkSelfPermission(
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                    android.Manifest.permission.POST_NOTIFICATIONS
                },REQUEST_LOCATION);

                return;
            }

            startServiceAction(RunTrackingService.START);

        } else if (!paused) {
            startServiceAction(RunTrackingService.PAUSE);
        } else {
            startServiceAction(RunTrackingService.RESUME);
        }
    }

    private void startServiceAction(String action) {
        Intent i = new Intent(this,RunTrackingService.class);
        i.setAction(action);

        if (Build.VERSION.SDK_INT >= 26)
            startForegroundService(i);
        else
            startService(i);
    }

    private void finishRun() {
        if (prefs.getBoolean("tracking",false)) {
            startServiceAction(RunTrackingService.STOP);
        }
    }

    private void updateStats() {
        if (currentPage != 0) return;
        if (status == null || startButton == null) return;

        boolean tracking = prefs.getBoolean("tracking",false);
        boolean paused = prefs.getBoolean("paused",false);

        if (tracking) {
            status.setText(paused ? "RUN PAUSED" : "GPS TRACKING ACTIVE");
            startButton.setText(paused ?
                "RESUME RUNNING" : "PAUSE RUNNING");
            finishButton.setVisibility(View.VISIBLE);
        } else {
            status.setText(
                prefs.getBoolean("finished",false) ?
                "RUN FINISHED" : "GPS READY");

            startButton.setText("START RUNNING");
            finishButton.setVisibility(View.GONE);
        }
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode,String[] permissions,int[] results) {

        super.onRequestPermissionsResult(
            requestCode,permissions,results);

        if (requestCode == REQUEST_LOCATION &&
            checkSelfPermission(
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED) {

            startServiceAction(RunTrackingService.START);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refresh);
        super.onDestroy();
    }
}
