package com.atlas.multimuse;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateChecker {
    // Popup ekbar dekhiye chirokal bondho na: app foreground e ele abar check hobe.
    // Sudhu duplicate dialog atkate short cooldown + dialog-showing guard.
    private static volatile boolean checkInFlight = false;
    private static volatile boolean dialogShowing = false;
    private static volatile long lastCheckAt = 0;
    private static volatile long lastPopupAt = 0;
    private static volatile int lastPopupVersion = -1;
    private static final long CHECK_THROTTLE_MS = 5000;
    private static final long POPUP_COOLDOWN_MS = 60000;
    private static final String MANIFEST =
            "https://raw.githubusercontent.com/hamza818483-dotcom/Multi-Manager/main/public/app-update/multi-manager.json";
    // raw CDN cache stale manifest dile GitHub API diye confirm (cache bypass)
    private static final String MANIFEST_API =
            "https://api.github.com/repos/hamza818483-dotcom/Multi-Manager/contents/public/app-update/multi-manager.json?ref=main";

    public static void check(Activity act) {
        long now = System.currentTimeMillis();
        if (checkInFlight || now - lastCheckAt < CHECK_THROTTLE_MS) return;
        checkInFlight = true;
        lastCheckAt = now;
        new Thread(() -> {
            try {
                PackageInfo pi = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                long current = Build.VERSION.SDK_INT >= 28
                        ? pi.getLongVersionCode() : pi.versionCode;
                JSONObject j = fetchWithRetry(current);
                if (j == null) return;
                int latest = j.getInt("versionCode");
                String name = j.optString("versionName", "");
                String apkUrl = j.getString("apkUrl");
                if (latest > current) {
                    act.runOnUiThread(() -> {
                        if (act.isFinishing() || act.isDestroyed()) return;
                        showBottomBanner(act, name, apkUrl);
                        long t = System.currentTimeMillis();
                        boolean cooldown = latest == lastPopupVersion
                                && t - lastPopupAt < POPUP_COOLDOWN_MS;
                        if (!dialogShowing && !cooldown
                                && showUpdatePopup(act, name, apkUrl)) {
                            // flag sudhu popup sotti dekhalei set hobe, fail hole stuck na
                            lastPopupAt = t;
                            lastPopupVersion = latest;
                        }
                    });
                }
            } catch (Exception ignored) {
            } finally {
                checkInFlight = false;
            }
        }).start();
    }

    // 3 bar retry; raw manifest e update na pele API diye stale-cache confirm
    private static JSONObject fetchWithRetry(long current) {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                JSONObject j = fetch(MANIFEST + "?t=" + System.currentTimeMillis(), false);
                if (j != null && j.getInt("versionCode") > current) return j;
                JSONObject fresh = fetch(MANIFEST_API, true);
                if (fresh != null) return fresh;
                if (j != null) return j;
            } catch (Exception ignored) {}
            try { Thread.sleep(attempt == 0 ? 2000 : 5000); }
            catch (InterruptedException e) { return null; }
        }
        return null;
    }

    private static JSONObject fetch(String url, boolean githubApi) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            c.setUseCaches(false);
            c.setRequestProperty("Cache-Control", "no-cache, no-store");
            c.setRequestProperty("Pragma", "no-cache");
            if (githubApi) {
                c.setRequestProperty("Accept", "application/vnd.github.raw+json");
                c.setRequestProperty("User-Agent", "MultiManager-UpdateChecker");
            }
            if (c.getResponseCode() != 200) return null;
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
            StringBuilder sb = new StringBuilder(); String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            return new JSONObject(sb.toString());
        } catch (Exception e) {
            return null;
        }
    }

    // Bottom update banner: update na kora porjonto screen er niche theke jabe, dismiss nai
    private static void showBottomBanner(Activity act, String name, String apkUrl) {
        try {
            android.widget.FrameLayout decor = (android.widget.FrameLayout)
                    act.getWindow().getDecorView();
            if (decor.findViewWithTag("update_banner") != null) return;
            android.widget.LinearLayout bar = new android.widget.LinearLayout(act);
            bar.setTag("update_banner");
            bar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
            int pad = Math.round(16 * act.getResources().getDisplayMetrics().density);
            bar.setPadding(pad, pad, pad, pad);
            android.graphics.drawable.GradientDrawable bg =
                    new android.graphics.drawable.GradientDrawable();
            bg.setColor(android.graphics.Color.parseColor("#3B5BFF"));
            bg.setCornerRadius(pad);
            bar.setBackground(bg);
            bar.setElevation(pad);
            android.widget.TextView txt = new android.widget.TextView(act);
            txt.setText("Update available v" + name + "\nSession save thakbe");
            txt.setTextColor(android.graphics.Color.WHITE);
            txt.setTextSize(14); txt.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            android.widget.Button btn = new android.widget.Button(act);
            btn.setText("Update");
            btn.setAllCaps(false);
            btn.setTextColor(android.graphics.Color.parseColor("#3B5BFF"));
            android.graphics.drawable.GradientDrawable bb =
                    new android.graphics.drawable.GradientDrawable();
            bb.setColor(android.graphics.Color.WHITE);
            bb.setCornerRadius(pad);
            btn.setBackground(bb);
            btn.setOnClickListener(v -> download(act, apkUrl));
            bar.addView(txt, new android.widget.LinearLayout.LayoutParams(
                    0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            bar.addView(btn);
            android.widget.FrameLayout.LayoutParams lp =
                    new android.widget.FrameLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                            android.view.Gravity.BOTTOM);
            lp.setMargins(pad, pad, pad, pad * 2);
            decor.addView(bar, lp);
            bar.setTranslationY(pad * 4);
            bar.animate().translationY(0).setDuration(300).start();
        } catch (Exception ignored) {}
    }

    // Centered update popup: app khulle ashbe, Later dile banner theke jabe,
    // porer bar app khulle abar ashbe (cooldown sudhu duplicate atkay)
    private static boolean showUpdatePopup(Activity act, String name, String apkUrl) {
        try {
            if (act.isFinishing() || act.isDestroyed()) return false;
            float d = act.getResources().getDisplayMetrics().density;
            int pad = Math.round(20 * d);
            android.widget.LinearLayout col = new android.widget.LinearLayout(act);
            col.setOrientation(android.widget.LinearLayout.VERTICAL);
            col.setPadding(pad, pad, pad, pad);
            android.graphics.drawable.GradientDrawable bg =
                    new android.graphics.drawable.GradientDrawable();
            bg.setColor(android.graphics.Color.WHITE);
            bg.setCornerRadius(Math.round(20 * d));
            col.setBackground(bg);

            android.widget.TextView title = new android.widget.TextView(act);
            title.setText("New version available");
            title.setTextSize(19);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            title.setTextColor(android.graphics.Color.parseColor("#0F172A"));
            col.addView(title);

            android.widget.TextView body = new android.widget.TextView(act);
            body.setText("Multi Manager v" + name + " ready.\nUpdate korle session save thakbe, abar login lagbe na.");
            body.setTextSize(14);
            body.setTextColor(android.graphics.Color.parseColor("#64748B"));
            body.setPadding(0, Math.round(8 * d), 0, Math.round(18 * d));
            col.addView(body);

            android.widget.LinearLayout row = new android.widget.LinearLayout(act);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.END);

            android.widget.Button later = new android.widget.Button(act);
            later.setText("Later");
            later.setAllCaps(false);
            later.setTextColor(android.graphics.Color.parseColor("#64748B"));
            later.setBackgroundColor(android.graphics.Color.TRANSPARENT);

            android.widget.Button update = new android.widget.Button(act);
            update.setText("Update");
            update.setAllCaps(false);
            update.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            update.setTextColor(android.graphics.Color.WHITE);
            android.graphics.drawable.GradientDrawable ubg =
                    new android.graphics.drawable.GradientDrawable();
            ubg.setColor(android.graphics.Color.parseColor("#3B5BFF"));
            ubg.setCornerRadius(Math.round(999 * d));
            update.setBackground(ubg);
            update.setPadding(Math.round(24 * d), 0, Math.round(24 * d), 0);

            row.addView(later);
            android.widget.LinearLayout.LayoutParams ulp =
                    new android.widget.LinearLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                            Math.round(44 * d));
            ulp.leftMargin = Math.round(8 * d);
            row.addView(update, ulp);
            col.addView(row);

            AlertDialog dialog = new AlertDialog.Builder(act)
                    .setView(col)
                    .setCancelable(true)
                    .create();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(
                        new android.graphics.drawable.ColorDrawable(
                                android.graphics.Color.TRANSPARENT));
            }
            later.setOnClickListener(v -> dialog.dismiss());
            update.setOnClickListener(v -> { dialog.dismiss(); download(act, apkUrl); });
            dialog.setOnDismissListener(dlg -> dialogShowing = false);
            dialogShowing = true;
            dialog.show();
            if (dialog.getWindow() != null) {
                int w = Math.round(act.getResources().getDisplayMetrics().widthPixels * 0.88f);
                dialog.getWindow().setLayout(w,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            return true;
        } catch (Exception e) {
            dialogShowing = false;
            return false;
        }
    }

    private static void download(Activity act, String apkUrl) {
        try {
            File dir = act.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            File out = new File(dir, "multi-muse-update.apk");
            if (out.exists()) out.delete();
            DownloadManager dm = (DownloadManager) act.getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
            req.setTitle("Multi Manager update");
            req.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationUri(Uri.fromFile(out));
            long id = dm.enqueue(req);
            Toast.makeText(act, "Update download hocche...", Toast.LENGTH_LONG).show();
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override public void onReceive(Context ctx, Intent intent) {
                    long done = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                    if (done != id) return;
                    try { act.unregisterReceiver(this); } catch (Exception ignored) {}
                    Uri uri = FileProvider.getUriForFile(act,
                            act.getPackageName() + ".fileprovider", out);
                    Intent install = new Intent(Intent.ACTION_VIEW);
                    install.setDataAndType(uri, "application/vnd.android.package-archive");
                    install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_ACTIVITY_NEW_TASK);
                    act.startActivity(install);
                }
            };
            if (Build.VERSION.SDK_INT >= 33) {
                act.registerReceiver(receiver,
                        new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                        Context.RECEIVER_EXPORTED);
            } else {
                act.registerReceiver(receiver,
                        new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
            }
        } catch (Exception e) {
            Toast.makeText(act, "Update download fail, abar try koro",
                    Toast.LENGTH_LONG).show();
        }
    }
}
