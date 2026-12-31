package com.atlas.multimuse;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/**
 * Split View v2: fb-autoreply light design, sob dp based, mobile fit.
 * Top bar 56dp: back 48 | title weighted | swap 48 (icon only, wrap nai).
 * Prottek panel: header 44dp (account name + Change pill) + WebView weight 1.
 * Upor-nich 2 account, majhe 1dp divider. Login na thakle oi panel ei
 * login page ashbe — 2 account mane 2ta alada session.
 */
public class SplitActivity extends Activity {
    private String topAccount, bottomAccount;
    private LinearLayout panelTop, panelBottom;
    private WebView webTop, webBottom;
    private TextView titleTop, titleBottom;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable bg(String color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(color));
        g.setCornerRadius(dp(radius));
        return g;
    }

    private GradientDrawable bordered(String fill, String stroke, int radius) {
        GradientDrawable g = bg(fill, radius);
        g.setStroke(dp(1), Color.parseColor(stroke));
        return g;
    }

    private Button iconBtn(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(20);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor("#0F172A"));
        b.setBackground(bordered("#FFFFFF", "#E2E8F0", 12));
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        return b;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        List<String> accounts = Accounts.load(this);
        topAccount = accounts.get(0);
        bottomAccount = accounts.size() > 1 ? accounts.get(1) : accounts.get(0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));

        // ---- Top bar 56dp ----
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(4), dp(8), dp(4));
        bar.setBackgroundColor(Color.parseColor("#FFFFFF"));
        bar.setElevation(dp(1));

        Button back = iconBtn("‹");
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(dp(12), 0, dp(8), 0);
        TextView title = new TextView(this);
        title.setText("Split View");
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView sub = new TextView(this);
        sub.setText("2 account eksathe");
        sub.setTextSize(12);
        sub.setTextColor(Color.parseColor("#64748B"));
        sub.setSingleLine(true);
        titleBox.addView(title);
        titleBox.addView(sub);
        bar.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button swap = iconBtn("⇅");
        swap.setContentDescription("Swap accounts");
        swap.setOnClickListener(v -> {
            String t = topAccount; topAccount = bottomAccount; bottomAccount = t;
            loadPanels();
        });
        bar.addView(swap);
        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        // ---- Panels ----
        panelTop = new LinearLayout(this);
        panelTop.setOrientation(LinearLayout.VERTICAL);
        root.addView(panelTop, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#E2E8F0"));
        root.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        panelBottom = new LinearLayout(this);
        panelBottom.setOrientation(LinearLayout.VERTICAL);
        root.addView(panelBottom, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        loadPanels();
    }

    private LinearLayout panelHeader(boolean isTop) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(12), dp(4), dp(8), dp(4));
        h.setBackgroundColor(Color.parseColor("#FFFFFF"));

        // Muse logo chip
        TextView chip = new TextView(this);
        chip.setText("✦");
        chip.setTextSize(15);
        chip.setTextColor(Color.parseColor("#3B5BFF"));
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(bg("#EEF1FF", 18));
        h.addView(chip, new LinearLayout.LayoutParams(dp(36), dp(36)));

        TextView name = new TextView(this);
        name.setTextSize(14);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(Color.parseColor("#0F172A"));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(dp(10), 0, dp(8), 0);
        if (isTop) titleTop = name; else titleBottom = name;
        h.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView dot = new TextView(this);
        dot.setText("●");
        dot.setTextSize(10);
        dot.setTextColor(Color.parseColor("#16A34A"));
        dot.setPadding(0, 0, dp(8), 0);
        h.addView(dot);

        Button change = new Button(this);
        change.setText("Change");
        change.setTextSize(13);
        change.setAllCaps(false);
        change.setTypeface(Typeface.DEFAULT_BOLD);
        change.setTextColor(Color.parseColor("#3B5BFF"));
        change.setBackground(bordered("#FFFFFF", "#E2E8F0", 20));
        change.setPadding(dp(14), 0, dp(14), 0);
        change.setOnClickListener(v -> pickAccount(isTop));
        h.addView(change, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        return h;
    }

    private void loadPanels() {
        panelTop.removeAllViews();
        panelBottom.removeAllViews();
        if (webTop != null) { webTop.stopLoading(); webTop.destroy(); }
        if (webBottom != null) { webBottom.stopLoading(); webBottom.destroy(); }

        panelTop.addView(panelHeader(true), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
        titleTop.setText(topAccount);
        webTop = WebViews.create(this, topAccount);
        panelTop.addView(webTop, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        panelBottom.addView(panelHeader(false), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
        titleBottom.setText(bottomAccount);
        webBottom = WebViews.create(this, bottomAccount);
        panelBottom.addView(webBottom, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private void pickAccount(boolean isTop) {
        List<String> accounts = Accounts.load(this);
        String[] names = accounts.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle(isTop ? "Uporer account" : "Nicher account")
                .setItems(names, (d, which) -> {
                    if (isTop) topAccount = names[which];
                    else bottomAccount = names[which];
                    loadPanels();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        WebViews.onFileResult(req, res, data);
    }
}
