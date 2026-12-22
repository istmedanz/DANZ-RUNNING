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
import org.json.*;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Polyline;
import java.util.Locale;

public class MainActivity extends Activity {

    final int BG = Color.rgb(9,12,16);
    final int PANEL = Color.rgb(23,28,35);
    final int NEON = Color.rgb(180,255,40);
    final int WHITE = Color.WHITE;
    final int GRAY = Color.rgb(145,155,165);

    LinearLayout root, content, nav;
    ScrollView scroll;
    SharedPreferences prefs;
    Handler handler = new Handler();

    int currentPage = 0;
    static final int REQUEST_LOCATION = 100;

    TextView distanceValue, timeValue, paceValue, speedValue;
    TextView recordDistance, recordTime, recordPace, runStatus;
    Button actionButton, finishButton;
    MapView mapView;

    Runnable refresh = new Runnable() {
        @Override
        public void run() {
            updateStats();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        prefs = getSharedPreferences("danz_running", MODE_PRIVATE);

        Configuration.getInstance().setUserAgentValue(getPackageName());

        buildLayout();
        showPage(0);
        handler.post(refresh);
    }

    private void buildLayout() {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(BG);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        content = new LinearLayout(this);
        content.setOrientation(1);
        content.setPadding(18,18,18,24);

        scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        nav = new LinearLayout(this);
        nav.setBackgroundColor(PANEL);
        nav.setPadding(4,5,4,5);
        root.addView(nav,new LinearLayout.LayoutParams(-1,-2));

        setContentView(root);
    }

    private void showPage(int page) {
        currentPage = page;
        content.removeAllViews();
        nav.removeAllViews();

        String[] names = {"HOME","MAP","RECORD","ACTIVITY","PROFILE"};

        for (int i=0;i<names.length;i++) {
            final int index = i;
            TextView item = label(names[i],10,i==page?NEON:GRAY);
            item.setGravity(Gravity.CENTER);
            item.setPadding(2,15,2,15);
            item.setTypeface(null,Typeface.BOLD);
            nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));
            item.setOnClickListener(v -> showPage(index));
        }

        if (page==0) homePage();
        if (page==1) mapPage();
        if (page==2) recordPage();
        if (page==3) activityPage();
        if (page==4) profilePage();

        scroll.scrollTo(0,0);
        updateStats();
    }

    private void homePage() {
        header("DANZ RUNNING","YOUR RUN. YOUR LIMIT.");

        space(25);
        TextView welcome = label("GOOD MORNING",27,WHITE);
        welcome.setTypeface(null,Typeface.BOLD);
        content.addView(welcome);
        content.addView(label("READY FOR YOUR NEXT RUN?",11,GRAY));

        space(25);
        section("YOUR PERFORMANCE");

        LinearLayout row = new LinearLayout(this);
        row.addView(metricCard("DISTANCE","0.00","KM",0));
        row.addView(metricCard("ACTIVITIES","0","RUNS",1));
        content.addView(row);

        LinearLayout row2 = new LinearLayout(this);
        row2.addView(metricCard("AVG PACE","--:--","/KM",2));
        row2.addView(metricCard("TOTAL TIME","00:00","TIME",3));
        content.addView(row2);

        space(24);
        section("YOUR RUN");

        LinearLayout run = panel();
        run.setPadding(16,18,16,18);

        run.addView(label("GPS RUNNING TRACKER",11,GRAY));

        distanceValue = label("0.00 KM",34,NEON);
        distanceValue.setTypeface(null,Typeface.BOLD);
        run.addView(distanceValue);

        timeValue = label("00:00:00",18,WHITE);
        run.addView(timeValue);

        paceValue = label("PACE  --:-- /KM",12,GRAY);
        run.addView(paceValue);

        speedValue = label("SPEED  0.0 KM/H",12,GRAY);
        run.addView(speedValue);

        space(15);
        Button record = makeButton("OPEN RUN TRACKER",NEON,Color.BLACK);
        run.addView(record);
        record.setOnClickListener(v -> showPage(2));

        content.addView(run);

        space(24);
        section("RECENT ACTIVITY");
        addRecentActivity();
    }

    private LinearLayout metricCard(String title,String value,String unit,int type) {
        LinearLayout box = panel();
        box.setPadding(13,15,10,15);

        TextView a = label(title,10,GRAY);
        a.setTypeface(null,Typeface.BOLD);
        box.addView(a);

        TextView b = label(value,26,NEON);
        b.setTypeface(null,Typeface.BOLD);
        box.addView(b);

        box.addView(label(unit,10,GRAY));

        if (type==0) distanceValue=b;
        if (type==2) paceValue=b;
        if (type==3) timeValue=b;

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(4,4,4,4);
        box.setLayoutParams(lp);

        return box;
    }

    private void mapPage() {
        header("RUN MAP","YOUR ROUTE. YOUR RECORD.");

        space(15);

        mapView = new MapView(this);
        mapView.setTileSource(
            org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(15.0);

        content.addView(mapView,
            new LinearLayout.LayoutParams(-1,480));

        drawRoute();

        space(15);
        section("LIVE STATISTICS");
        addLiveSummary();
    }

    private void drawRoute() {
        if (mapView==null) return;

        try {
            String raw = prefs.getString("route","[]");
            JSONArray points = new JSONArray(raw);

            if (points.length()==0) return;

            Polyline line = new Polyline(mapView);
            java.util.ArrayList<GeoPoint> geo = new java.util.ArrayList<>();

            for (int i=0;i<points.length();i++) {
                JSONObject p = points.getJSONObject(i);
                geo.add(new GeoPoint(
                    p.getDouble("lat"),p.getDouble("lon")));
            }

            line.setPoints(geo);
            line.setColor(NEON);
            line.setWidth(9f);
            mapView.getOverlays().add(line);

            GeoPoint last = geo.get(geo.size()-1);
            mapView.getController().setCenter(last);
            mapView.invalidate();

        } catch (Exception e) {
            android.util.Log.e("DANZ","Route error",e);
        }
    }

    private void recordPage() {
        header("RECORD RUN","EVERY STEP COUNTS.");

        space(30);

        LinearLayout box = panel();
        box.setPadding(18,25,18,25);

        TextView title = label("YOUR DISTANCE",12,GRAY);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        recordDistance = label("0.00",55,NEON);
        recordDistance.setGravity(Gravity.CENTER);
        recordDistance.setTypeface(null,Typeface.BOLD);
        box.addView(recordDistance);

        TextView km = label("KILOMETERS",11,GRAY);
        km.setGravity(Gravity.CENTER);
        box.addView(km);

        space(25);

        recordTime = label("00:00:00",30,WHITE);
        recordTime.setGravity(Gravity.CENTER);
        box.addView(recordTime);

        space(20);

        LinearLayout stats = new LinearLayout(this);
        stats.addView(smallMetric("PACE","--:--"));
        stats.addView(smallMetric("SPEED","0.0"));
        box.addView(stats);

        space(25);

        runStatus = label("GPS READY",13,GRAY);
        runStatus.setGravity(Gravity.CENTER);
        box.addView(runStatus);

        space(15);

        actionButton = makeButton("START RUN",NEON,Color.BLACK);
        box.addView(actionButton);
        actionButton.setOnClickListener(v -> runAction());

        space(10);

        finishButton = makeButton("FINISH RUN",Color.rgb(65,70,78),WHITE);
        box.addView(finishButton);
        finishButton.setOnClickListener(v -> finishRun());

        content.addView(box);

        space(20);
        content.addView(label(
            "Pastikan izin lokasi aktif dan GPS perangkat menyala.",
            12,GRAY));
    }

    private LinearLayout smallMetric(String name,String value) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(1);
        b.setGravity(Gravity.CENTER);
        b.addView(label(name,10,GRAY));
        b.addView(label(value,20,NEON));
        b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        return b;
    }

    private void addLiveSummary() {
        content.addView(label(
            "Jarak, waktu, dan pace diperbarui selama sesi berlangsung.",
            13,GRAY));
    }

    private void activityPage() {
        header("ACTIVITY","YOUR RUNNING HISTORY");

        space(20);
        section("RECENT RUNS");
        addRecentActivity();
    }

    private void addRecentActivity() {
        try {
            JSONArray history = new JSONArray(
                prefs.getString("history","[]"));

            if (history.length()==0) {
                content.addView(label(
                    "Belum ada aktivitas tersimpan.",
                    14,GRAY));
                return;
            }

            for (int i=history.length()-1;i>=0;i--) {
                JSONObject item = history.getJSONObject(i);

                LinearLayout card = panel();
                card.setPadding(15,15,15,15);

                card.addView(label(
                    "RUN SESSION",11,NEON));

                double km = item.optDouble("distance",0);
                long ms = item.optLong("elapsed",0);

                TextView d = label(
                    String.format(Locale.US,"%.2f KM",km),
                    24,WHITE);
                d.setTypeface(null,Typeface.BOLD);
                card.addView(d);

                card.addView(label(
                    "DURATION  "+formatTime(ms),
                    12,GRAY));

                card.addView(label(
                    item.optString("date",""),
                    11,GRAY));

                LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(-1,-2);
                lp.setMargins(0,5,0,8);
                content.addView(card,lp);
            }

        } catch (Exception e) {
            content.addView(label("History unavailable.",13,GRAY));
        }
    }

    private void profilePage() {
        header("ATHLETE PROFILE","DANZ RUNNING MEMBER");

        space(35);

        TextView avatar = label("D",55,NEON);
        avatar.setGravity(Gravity.CENTER);
        avatar.setTypeface(null,Typeface.BOLD);
        content.addView(avatar);

        TextView name = label("DANZ ATHLETE",23,WHITE);
        name.setGravity(Gravity.CENTER);
        name.setTypeface(null,Typeface.BOLD);
        content.addView(name);

        TextView sub = label("RUNNER  •  MEMBER",11,GRAY);
        sub.setGravity(Gravity.CENTER);
        content.addView(sub);

        space(30);
        section("ATHLETE STATISTICS");

        LinearLayout row = new LinearLayout(this);
        row.addView(metricCard("TOTAL DISTANCE",
            String.format(Locale.US,"%.2f",totalDistance()),"KM",0));
        row.addView(metricCard("TOTAL RUNS",
            String.valueOf(runCount()),"RUNS",1));
        content.addView(row);

        space(20);
        section("RUNNING GOAL");

        LinearLayout goal = panel();
        goal.setPadding(15,18,15,18);
        goal.addView(label("YOUR PERSONAL GOAL",11,GRAY));
        goal.addView(label("20 KM",28,NEON));
        goal.addView(label(
            "Keep moving. Keep improving.",
            12,GRAY));
        content.addView(goal);
    }

    private double totalDistance() {
        double total=0;
        try {
            JSONArray a = new JSONArray(prefs.getString("history","[]"));
            for(int i=0;i<a.length();i++)
                total += a.getJSONObject(i).optDouble("distance",0);
        } catch(Exception ignored) {}
        return total;
    }

    private int runCount() {
        try {
            return new JSONArray(prefs.getString("history","[]")).length();
        } catch(Exception e) {
            return 0;
        }
    }

    private void header(String a,String b) {
        TextView t = label(a,25,NEON);
        t.setTypeface(null,Typeface.BOLD);
        content.addView(t);
        content.addView(label(b,11,GRAY));
    }

    private void section(String value) {
        TextView t = label(value,13,WHITE);
        t.setTypeface(null,Typeface.BOLD);
        content.addView(t);
        space(9);
    }

    private LinearLayout panel() {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(1);
        b.setBackground(makeBackground(PANEL,15));
        return b;
    }

    private GradientDrawable makeBackground(int color,int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private Button makeButton(String text,int bgColor,int textColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(textColor);
        b.setTextSize(13);
        b.setTypeface(null,Typeface.BOLD);
        b.setAllCaps(false);
        b.setBackground(makeBackground(bgColor,12));
        return b;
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
        content.addView(v,new LinearLayout.LayoutParams(1,h));
    }

    private String formatTime(long ms) {
        long s = ms/1000;
        return String.format(Locale.US,"%02d:%02d:%02d",
            s/3600,(s%3600)/60,s%60);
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

        if (Build.VERSION.SDK_INT>=26)
            startForegroundService(i);
        else
            startService(i);
    }

    private void finishRun() {
        if (prefs.getBoolean("tracking",false))
            startServiceAction(RunTrackingService.STOP);
    }

    private void updateStats() {
        if (prefs==null) return;

        double km = prefs.getFloat("distance",0);
        long elapsed = prefs.getLong("elapsed",0);
        double pace = km>0 ? (elapsed/60000.0)/km : 0;
        double speed = elapsed>0 ? km/(elapsed/3600000.0) : 0;

        String paceText = km>0 ?
            String.format(Locale.US,"%02d:%02d",
                (int)pace,(int)((pace-(int)pace)*60)) : "--:--";

        String time = formatTime(elapsed);
        String dist = String.format(Locale.US,"%.2f",km);

        if (distanceValue!=null)
            distanceValue.setText(dist+" KM");
        if (timeValue!=null)
            timeValue.setText(time);
        if (paceValue!=null)
            paceValue.setText("PACE  "+paceText+" /KM");
        if (speedValue!=null)
            speedValue.setText(String.format(
                Locale.US,"SPEED  %.1f KM/H",speed));

        if (recordDistance!=null)
            recordDistance.setText(dist);
        if (recordTime!=null)
            recordTime.setText(time);

        boolean tracking = prefs.getBoolean("tracking",false);
        boolean paused = prefs.getBoolean("paused",false);

        if (runStatus!=null) {
            runStatus.setText(tracking ?
                (paused?"RUN PAUSED":"GPS TRACKING ACTIVE") :
                (prefs.getBoolean("finished",false) ?
                    "RUN FINISHED":"GPS READY"));
        }

        if (actionButton!=null) {
            actionButton.setText(!tracking ?
                "START RUN" : paused ?
                "RESUME RUN" : "PAUSE RUN");
        }

        if (finishButton!=null)
            finishButton.setVisibility(tracking?View.VISIBLE:View.GONE);
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode,String[] permissions,int[] results) {

        super.onRequestPermissionsResult(
            requestCode,permissions,results);

        if (requestCode==REQUEST_LOCATION &&
            checkSelfPermission(
                android.Manifest.permission.ACCESS_FINE_LOCATION
            )==PackageManager.PERMISSION_GRANTED) {
            startServiceAction(RunTrackingService.START);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView!=null) mapView.onResume();
    }

    @Override
    protected void onPause() {
        if (mapView!=null) mapView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refresh);
        super.onDestroy();
    }
}
