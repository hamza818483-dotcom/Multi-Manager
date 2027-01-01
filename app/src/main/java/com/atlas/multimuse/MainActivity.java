package com.atlas.multimuse;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import java.util.List;

/**
 * Dashboard: React + Tailwind UI (assets/ui/index.html, JS+CSS inline single
 * file, source ui-src/) WebView te chole, fb-autoreply home page er moto
 * light design. Native kaj JS bridge diye.
 * UI 3s er moddhe ready signal na dile native fallback dashboard dekhabe,
 * app kokhono sada/blank thakbe na.
 */
public class MainActivity extends Activity {
    private WebView web;
    private View fallback;
    private volatile boolean uiReady = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#F8FAFC"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onReceivedError(WebView v, WebResourceRequest req,
                                                  WebResourceError err) {
                if (req != null && req.isForMainFrame()) showFallback();
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        root.addView(web, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        fallback = buildFallback();
        fallback.setVisibility(View.GONE);
        root.addView(fallback, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(root);
        web.loadUrl("file:///android_asset/ui/index.html");
        handler.postDelayed(() -> { if (!uiReady) showFallback(); }, 3000);
        UpdateChecker.check(this);
    }

    private void showFallback() {
        runOnUiThread(() -> {
            if (fallback != null && !uiReady) fallback.setVisibility(View.VISIBLE);
        });
    }

    /** Native simple dashboard: React UI load na holeo account khola jabe. */
    private View buildFallback() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F8FAFC"));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(24), dp(16), dp(24));
        scroll.addView(col);

        TextView title = new TextView(this);
        title.setText("Multi Manager");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#0F172A"));
        col.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Account select koro");
        sub.setTextSize(13);
        sub.setTextColor(Color.parseColor("#64748B"));
        sub.setPadding(0, dp(4), 0, dp(16));
        col.addView(sub);

        for (String name : Accounts.load(this)) {
            Button btn = new Button(this);
            String gmailTag = Accounts.savedGmail(this,
                    name.startsWith("Claude") ? Accounts.SEG_CLAUDE : Accounts.SEG_MUSE, name);
            btn.setText(gmailTag == null ? name : name + "\n" + gmailTag);
            btn.setTextSize(16);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            btn.setTextColor(Color.parseColor("#0F172A"));
            btn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            btn.setPadding(dp(20), 0, dp(20), 0);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.WHITE);
            bg.setCornerRadius(dp(16));
            bg.setStroke(dp(1), Color.parseColor("#E2E8F0"));
            btn.setBackground(bg);
            final String acc = name;
            btn.setOnClickListener(v -> {
                Intent i = new Intent(MainActivity.this, AccountActivity.class);
                i.putExtra("account", acc);
                startActivity(i);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(64));
            lp.bottomMargin = dp(10);
            col.addView(btn, lp);
        }

        TextView claudeTitle = new TextView(this);
        claudeTitle.setText("Multi Claude");
        claudeTitle.setTextSize(18);
        claudeTitle.setTypeface(Typeface.DEFAULT_BOLD);
        claudeTitle.setTextColor(Color.parseColor("#0F172A"));
        claudeTitle.setPadding(0, dp(14), 0, dp(10));
        col.addView(claudeTitle);
        for (String name : Accounts.load(this, Accounts.SEG_CLAUDE)) {
            Button btn = new Button(this);
            String gmailTag = Accounts.savedGmail(this,
                    name.startsWith("Claude") ? Accounts.SEG_CLAUDE : Accounts.SEG_MUSE, name);
            btn.setText(gmailTag == null ? name : name + "\n" + gmailTag);
            btn.setTextSize(16);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            btn.setTextColor(Color.parseColor("#0F172A"));
            btn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            btn.setPadding(dp(20), 0, dp(20), 0);
            GradientDrawable bg2 = new GradientDrawable();
            bg2.setColor(Color.WHITE);
            bg2.setCornerRadius(dp(16));
            bg2.setStroke(dp(1), Color.parseColor("#E2E8F0"));
            btn.setBackground(bg2);
            final String acc = name;
            btn.setOnClickListener(v -> {
                Intent i = new Intent(MainActivity.this, AccountActivity.class);
                i.putExtra("account", acc);
                i.putExtra("segment", Accounts.SEG_CLAUDE);
                startActivity(i);
            });
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(64));
            lp2.bottomMargin = dp(10);
            col.addView(btn, lp2);
        }

        Button split = new Button(this);
        split.setText("Split View");
        split.setTextSize(15);
        split.setTypeface(Typeface.DEFAULT_BOLD);
        split.setTextColor(Color.WHITE);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(Color.parseColor("#3B5BFF"));
        sbg.setCornerRadius(dp(999));
        split.setBackground(sbg);
        split.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, SplitActivity.class)));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        slp.topMargin = dp(6);
        col.addView(split, slp);
        return scroll;
    }

    @Override protected void onResume() {
        super.onResume();
        // App background theke khulle onCreate chole na, tai ekhaneo update check
        UpdateChecker.check(this);
    }

    @Override protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        WebViews.onFileResult(req, res, data);
    }

    public class Bridge {
        @JavascriptInterface public void uiReady() {
            uiReady = true;
            runOnUiThread(() -> {
                if (fallback != null) fallback.setVisibility(View.GONE);
            });
        }

        @JavascriptInterface public String getAccounts() {
            JSONArray a = new JSONArray();
            for (String name : Accounts.load(MainActivity.this)) a.put(name);
            return a.toString();
        }

        @JavascriptInterface public String getAccountsFor(String segment) {
            JSONArray a = new JSONArray();
            for (String name : Accounts.load(MainActivity.this, segment)) a.put(name);
            return a.toString();
        }

        @JavascriptInterface public String getAccountTags(String segment) {
            org.json.JSONObject o = new org.json.JSONObject();
            try {
                for (String name : Accounts.load(MainActivity.this, segment)) {
                    String g = Accounts.savedGmail(MainActivity.this, segment, name);
                    if (g != null) o.put(name, g);
                }
            } catch (Exception ignored) {}
            return o.toString();
        }

        @JavascriptInterface public void openAccountFor(String segment, String name) {
            runOnUiThread(() -> {
                Intent i = new Intent(MainActivity.this, AccountActivity.class);
                i.putExtra("account", name);
                i.putExtra("segment", Accounts.normSegment(segment));
                startActivity(i);
            });
        }

        @JavascriptInterface public void addAccountFor(String segment, String name) {
            List<String> list = Accounts.load(MainActivity.this, segment);
            String n = name == null ? "" : name.trim();
            if (!n.isEmpty() && !list.contains(n)) {
                list.add(n);
                Accounts.save(MainActivity.this, segment, list);
            }
        }

        @JavascriptInterface public void renameAccountFor(String segment, String oldName, String newName) {
            List<String> list = Accounts.load(MainActivity.this, segment);
            String n = newName == null ? "" : newName.trim();
            int idx = list.indexOf(oldName);
            if (idx >= 0 && !n.isEmpty() && !list.contains(n)) {
                list.set(idx, n);
                Accounts.save(MainActivity.this, segment, list);
                Accounts.moveGmail(MainActivity.this, segment, oldName, n);
            }
        }

        @JavascriptInterface public void deleteAccountFor(String segment, String name) {
            List<String> list = Accounts.load(MainActivity.this, segment);
            if (list.size() > 1 && list.remove(name)) {
                Accounts.save(MainActivity.this, segment, list);
                Accounts.clearGmail(MainActivity.this, segment, name);
            }
        }

        @JavascriptInterface public long getRam() {
            Runtime r = Runtime.getRuntime();
            return (r.totalMemory() - r.freeMemory()) / (1024 * 1024);
        }

        @JavascriptInterface public String getVersion() {
            try {
                PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                return pi.versionName == null ? "" : pi.versionName;
            } catch (Exception e) { return ""; }
        }

        @JavascriptInterface public void openAccount(String name) {
            runOnUiThread(() -> {
                Intent i = new Intent(MainActivity.this, AccountActivity.class);
                i.putExtra("account", name);
                startActivity(i);
            });
        }

        @JavascriptInterface public void openSplit() {
            runOnUiThread(() -> startActivity(
                    new Intent(MainActivity.this, SplitActivity.class)));
        }

        @JavascriptInterface public void addAccount(String name) {
            List<String> list = Accounts.load(MainActivity.this);
            String n = name == null ? "" : name.trim();
            if (!n.isEmpty() && !list.contains(n)) {
                list.add(n);
                Accounts.save(MainActivity.this, list);
            }
        }

        @JavascriptInterface public void renameAccount(String oldName, String newName) {
            List<String> list = Accounts.load(MainActivity.this);
            String n = newName == null ? "" : newName.trim();
            int idx = list.indexOf(oldName);
            if (idx >= 0 && !n.isEmpty() && !list.contains(n)) {
                list.set(idx, n);
                Accounts.save(MainActivity.this, list);
            }
        }

        @JavascriptInterface public void deleteAccount(String name) {
            List<String> list = Accounts.load(MainActivity.this);
            if (list.size() > 1 && list.remove(name)) {
                Accounts.save(MainActivity.this, list);
            }
        }
    }
}
