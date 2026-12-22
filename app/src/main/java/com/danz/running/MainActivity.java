package com.danz.running;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {

    int bg = Color.rgb(10, 13, 18);
    int panel = Color.rgb(22, 27, 35);
    int neon = Color.rgb(180, 255, 45);
    int white = Color.WHITE;
    int gray = Color.rgb(150, 160, 170);

    TextView timerText, statusText;
    long startTime = 0;
    long elapsed = 0;
    boolean running = false;

    Handler handler = new Handler();

    Runnable timer = new Runnable() {
        @Override
        public void run() {
            if (running) {
                elapsed = System.currentTimeMillis() - startTime;
                long sec = elapsed / 1000;

                timerText.setText(String.format(
                    "%02d:%02d:%02d",
                    sec / 3600,
                    (sec % 3600) / 60,
                    sec % 60
                ));

                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22, 30, 22, 25);

        scroll.addView(root);

        TextView logo = text("DANZ RUNNING", 27, neon);
        logo.setTypeface(null, Typeface.BOLD);
        root.addView(logo);

        root.addView(text("YOUR RUN. YOUR LIMIT.", 11, gray));

        space(root, 28);

        root.addView(text("TODAY'S ACTIVITY", 13, gray));

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);

        stats.addView(statCard("DISTANCE", "0.00", "KM"));
        stats.addView(statCard("PACE", "--:--", "/KM"));

        root.addView(stats);

        space(root, 15);

        LinearLayout stats2 = new LinearLayout(this);
        stats2.setOrientation(LinearLayout.HORIZONTAL);

        stats2.addView(statCard("DURATION", "00:00", "TIME"));
        stats2.addView(statCard("SPEED", "0.0", "KM/H"));

        root.addView(stats2);

        space(root, 28);

        TextView runTitle = text("READY TO RUN?", 23, white);
        runTitle.setTypeface(null, Typeface.BOLD);
        root.addView(runTitle);

        statusText = text("Your next adventure starts here.", 13, gray);
        root.addView(statusText);

        space(root, 18);

        timerText = text("00:00:00", 42, neon);
        timerText.setTypeface(null, Typeface.BOLD);
        timerText.setGravity(Gravity.CENTER);
        root.addView(timerText);

        space(root, 20);

        Button start = new Button(this);
        start.setText("START RUNNING");
        start.setTextColor(Color.BLACK);
        start.setTextSize(16);
        start.setTypeface(null, Typeface.BOLD);
        start.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(neon)
        );

        root.addView(start);

        start.setOnClickListener(v -> {
            if (!running) {
                running = true;
                startTime = System.currentTimeMillis() - elapsed;
                statusText.setText("RUNNING SESSION ACTIVE");
                start.setText("STOP RUNNING");
                start.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                        Color.rgb(255, 75, 75)
                    )
                );
                start.setTextColor(white);
                handler.post(timer);
            } else {
                running = false;
                handler.removeCallbacks(timer);
                statusText.setText("SESSION PAUSED");
                start.setText("RESUME RUNNING");
                start.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(neon)
                );
                start.setTextColor(Color.BLACK);
            }
        });

        space(root, 30);

        root.addView(text("YOUR FEATURES", 17, white));

        String[] features = {
            "GPS TRACKER",
            "ACTIVITY HISTORY",
            "DAILY TARGET",
            "LEADERBOARD",
            "RUNNER PROFILE"
        };

        for (String feature : features) {
            TextView item = text("✦   " + feature, 15, neon);
            item.setPadding(18, 18, 18, 18);
            item.setBackgroundColor(panel);

            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, -2);

            lp.setMargins(0, 8, 0, 0);
            root.addView(item, lp);
        }

        space(root, 25);

        TextView footer = text(
            "POWERED BY DANZ",
            12,
            gray
        );
        footer.setGravity(Gravity.CENTER);
        root.addView(footer);

        setContentView(scroll);
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    LinearLayout statCard(String title, String value, String unit) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(15, 18, 10, 18);
        card.setBackgroundColor(panel);

        TextView a = text(title, 11, gray);
        TextView b = text(value, 28, neon);
        TextView c = text(unit, 10, gray);

        card.addView(a);
        card.addView(b);
        card.addView(c);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(0, -2, 1);

        lp.setMargins(0, 0, 7, 0);
        card.setLayoutParams(lp);

        return card;
    }

    void space(LinearLayout root, int height) {
        View v = new View(this);
        root.addView(v, new LinearLayout.LayoutParams(1, height));
    }
}
