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
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

/**
 * Account chat screen v2: fb-autoreply light design.
 * Top bar 56dp: ☰ 48 | Muse logo + account name | Accounts pill.
 * Left drawer = chat history (same account), right drawer = account switch + add.
 * Drawer slide animation 300ms, scrim fade.
 */
public class AccountActivity extends Activity {
    private WebView web;
    private String account;
    private String segment = Accounts.SEG_MUSE;
    private LinearLayout leftDrawer, rightDrawer;
    private View scrim;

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

    private Button menuBtn(String text, boolean primary, boolean active) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(16), 0, dp(16), 0);
        if (primary) {
            b.setTextColor(Color.WHITE);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setBackground(bg("#3B5BFF", 24));
        } else if (active) {
            b.setTextColor(Color.parseColor("#3B5BFF"));
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setBackground(bg("#EEF1FF", 12));
        } else {
            b.setTextColor(Color.parseColor("#0F172A"));
            b.setBackground(bordered("#FFFFFF", "#E2E8F0", 12));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        lp.setMargins(0, dp(5), 0, dp(5));
        b.setLayoutParams(lp);
        return b;
    }

    private TextView label(String text, int size, String color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor(color));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(dp(4), dp(10), dp(4), dp(6));
        return t;
    }

    private ImageView logo(int sizeDp) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.logo);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable clip = bg("#EEF1FF", Math.round(sizeDp * 0.3f));
        iv.setBackground(clip);
        iv.setClipToOutline(true);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        account = getIntent().getStringExtra("account");
        segment = Accounts.normSegment(getIntent().getStringExtra("segment"));
        if (account == null) account = Accounts.SEG_CLAUDE.equals(segment)
                ? "Claude-01" : "Muse-01";

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.parseColor("#F8FAFC"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // ---- Top bar 56dp ----
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(4), dp(8), dp(4));
        bar.setBackgroundColor(Color.parseColor("#FFFFFF"));
        bar.setElevation(dp(1));

        Button leftBtn = new Button(this);
        leftBtn.setText("☰");
        leftBtn.setTextSize(19);
        leftBtn.setAllCaps(false);
        leftBtn.setTextColor(Color.parseColor("#0F172A"));
        leftBtn.setBackground(bordered("#FFFFFF", "#E2E8F0", 12));
        leftBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        bar.addView(leftBtn);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(dp(10), 0, dp(8), 0);
        titleRow.addView(logo(32));
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(dp(9), 0, 0, 0);
        TextView title = new TextView(this);
        title.setText(account);
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView sub = new TextView(this);
        sub.setText(Accounts.SEG_CLAUDE.equals(segment)
                ? "● Claude · Session saved" : "● Session saved");
        sub.setTextSize(11);
        sub.setTextColor(Color.parseColor("#16A34A"));
        sub.setSingleLine(true);
        titleBox.addView(title);
        titleBox.addView(sub);
        titleRow.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(titleRow, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button rightBtn = new Button(this);
        rightBtn.setText("Accounts ›");
        rightBtn.setTextSize(13);
        rightBtn.setAllCaps(false);
        rightBtn.setTypeface(Typeface.DEFAULT_BOLD);
        rightBtn.setTextColor(Color.WHITE);
        rightBtn.setBackground(bg("#3B5BFF", 24));
        rightBtn.setPadding(dp(14), 0, dp(14), 0);
        rightBtn.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)));
        bar.addView(rightBtn);

        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        web = WebViews.warm(this, segment, account);
        if (Accounts.SEG_CLAUDE.equals(segment)) {
            // Screen e sudhu Claude page er nijer ekta "Continue with Google"
            // button thakbe (native duplicate button nai). Oi button tap
            // WebViews er JS hook intercept kore AndroidGmail.choose() dake,
            // tokhon phone er saved Gmail list ashe.
            web.addJavascriptInterface(new GmailBridge(), "AndroidGmail");
        }
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        frame.addView(root);

        // Scrim
        scrim = new View(this);
        scrim.setBackgroundColor(Color.parseColor("#660F172A"));
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(v -> closeDrawers());
        frame.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // ---- LEFT drawer: chat history / multi chat (same account) ----
        leftDrawer = drawer(Gravity.START);
        LinearLayout lh = new LinearLayout(this);
        lh.setOrientation(LinearLayout.HORIZONTAL);
        lh.setGravity(Gravity.CENTER_VERTICAL);
        lh.setPadding(dp(4), dp(6), dp(4), dp(2));
        lh.addView(logo(36));
        TextView lt = label(account, 17, "#0F172A", true);
        lt.setPadding(dp(10), 0, 0, 0);
        lh.addView(lt);
        leftDrawer.addView(lh);
        leftDrawer.addView(label("CHAT", 11, "#64748B", true));
        Button newChat = menuBtn("+  New Chat", true, false);
        newChat.setOnClickListener(v -> { closeDrawers(); web.loadUrl(WebViews.home(segment)); });
        leftDrawer.addView(newChat);
        Button history = menuBtn("Chat History", false, false);
        history.setOnClickListener(v -> {
            closeDrawers();
            web.evaluateJavascript(
                "(function(){var els=document.querySelectorAll('button,[role=button],a');" +
                "for(var i=0;i<els.length;i++){var t=(els[i].getAttribute('aria-label')||els[i].textContent||'').toLowerCase();" +
                "if(t.indexOf('history')>=0||t.indexOf('chats')>=0||t.indexOf('sidebar')>=0||t.indexOf('menu')>=0){els[i].click();return;}}})();",
                null);
        });
        leftDrawer.addView(history);
        Button reload = menuBtn("Reload", false, false);
        reload.setOnClickListener(v -> { closeDrawers(); web.reload(); });
        leftDrawer.addView(reload);
        if (Accounts.SEG_CLAUDE.equals(segment)) {
            // Fallback sudhu drawer er vitore, main screen e duplicate na.
            Button google = menuBtn("Continue with Google", false, false);
            google.setOnClickListener(v -> { closeDrawers(); showGmailList(); });
            leftDrawer.addView(google);
        }
        Button dash = menuBtn("‹  Dashboard", false, false);
        dash.setOnClickListener(v -> finish());
        leftDrawer.addView(dash);
        frame.addView(leftDrawer);

        // ---- RIGHT drawer: account switch + add ----
        rightDrawer = drawer(Gravity.END);
        rightDrawer.addView(label("ACCOUNTS", 11, "#64748B", true));
        rightDrawer.addView(label("Switch Account", 19, "#0F172A", true));
        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (final String acc : Accounts.load(this, segment)) {
            boolean active = acc.equals(account);
            String tag = Accounts.savedGmail(this, segment, acc);
            Button btn = menuBtn((active ? "●  " : "○  ") + acc
                    + (tag == null ? "" : "\n     " + tag), false, active);
            btn.setOnClickListener(v -> {
                if (acc.equals(account)) { closeDrawers(); return; }
                Intent i = new Intent(this, AccountActivity.class);
                i.putExtra("account", acc);
                i.putExtra("segment", segment);
                startActivity(i);
                finish();
            });
            list.addView(btn);
        }
        Button add = menuBtn("+  Add New Account", true, false);
        add.setOnClickListener(v -> addAccount());
        list.addView(add);
        scroll.addView(list);
        rightDrawer.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        frame.addView(rightDrawer);

        leftBtn.setOnClickListener(v -> openDrawer(leftDrawer, true));
        rightBtn.setOnClickListener(v -> openDrawer(rightDrawer, false));

        setContentView(frame);
        UpdateChecker.check(this);
    }

    private LinearLayout drawer(int gravity) {
        LinearLayout d = new LinearLayout(this);
        d.setOrientation(LinearLayout.VERTICAL);
        d.setPadding(dp(16), dp(18), dp(16), dp(18));
        d.setBackgroundColor(Color.parseColor("#FFFFFF"));
        int w = Math.min(dp(300),
                (int) (getResources().getDisplayMetrics().widthPixels * 0.84f));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                w, ViewGroup.LayoutParams.MATCH_PARENT, gravity);
        d.setLayoutParams(lp);
        d.setVisibility(View.GONE);
        d.setElevation(dp(16));
        return d;
    }

    private void openDrawer(LinearLayout d, boolean fromLeft) {
        closeDrawers();
        scrim.setAlpha(0f);
        scrim.setVisibility(View.VISIBLE);
        scrim.animate().alpha(1f).setDuration(200).start();
        d.setVisibility(View.VISIBLE);
        int w = d.getLayoutParams().width;
        d.setTranslationX(fromLeft ? -w : w);
        d.animate().translationX(0).setDuration(300).start();
    }

    private void closeDrawers() {
        if (scrim != null) scrim.setVisibility(View.GONE);
        if (leftDrawer != null) leftDrawer.setVisibility(View.GONE);
        if (rightDrawer != null) rightDrawer.setVisibility(View.GONE);
    }

    private void addAccount() {
        List<String> list = Accounts.load(this, segment);
        String prefix = Accounts.SEG_CLAUDE.equals(segment) ? "Claude-" : "Muse-";
        String next = prefix + String.format("%02d", list.size() + 1);
        EditText input = new EditText(this);
        input.setText(next);
        input.setSelectAllOnFocus(true);
        new AlertDialog.Builder(this)
                .setTitle("Add New Account")
                .setView(input)
                .setPositiveButton("Add", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty() || list.contains(name)) return;
                    list.add(name);
                    Accounts.save(this, segment, list);
                    Intent i = new Intent(this, AccountActivity.class);
                    i.putExtra("account", name);
                    i.putExtra("segment", segment);
                    startActivity(i);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static final int REQ_ACCOUNTS = 4711;
    private static final int REQ_CHOOSE_ACCOUNT = 4712;

    // Continue with Google: phone er saved Gmail list. List sudhu phone ei
    // dekhano hoy, kothao save/send hoy na.
    private void showGmailList() {
        if (checkSelfPermission(android.Manifest.permission.GET_ACCOUNTS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            new AlertDialog.Builder(this)
                    .setTitle("Gmail list dekhte access lagbe")
                    .setMessage("Phone e saved Gmail account gula list e dekhate Contacts/Accounts access (GET_ACCOUNTS) lagbe. List sudhu ei phone ei dekhano hobe, kothao pathano hobe na.")
                    .setPositiveButton("Access dao", (d, w) ->
                            requestPermissions(new String[]{
                                    android.Manifest.permission.GET_ACCOUNTS}, REQ_ACCOUNTS))
                    .setNegativeButton("Na, normal login", (d, w) ->
                            proceedToGoogle(null))
                    .show();
            return;
        }
        openGmailList();
    }

    private void openGmailList() {
        try {
            android.accounts.Account[] accs = android.accounts.AccountManager
                    .get(this).getAccountsByType("com.google");
            java.util.List<String> emails = new java.util.ArrayList<>();
            for (android.accounts.Account a : accs) {
                if (a.name != null && a.name.contains("@") && !emails.contains(a.name))
                    emails.add(a.name);
            }
            if (!emails.isEmpty()) {
                String[] items = emails.toArray(new String[0]);
                new AlertDialog.Builder(this)
                        .setTitle("Gmail choose koro")
                        .setItems(items, (d, which) -> openClaudeWithHint(items[which]))
                        .setNegativeButton("Cancel", null)
                        .show();
                return;
            }
        } catch (Exception ignored) {}
        // Permission thakleo Android list lukiye rakhle system account picker
        try {
            Intent pick = android.accounts.AccountManager.newChooseAccountIntent(
                    null, null, new String[]{"com.google"}, null, null, null, null);
            startActivityForResult(pick, REQ_CHOOSE_ACCOUNT);
        } catch (Exception e) {
            proceedToGoogle(null);
        }
    }

    // Gmail choose er por abar tap na: chosen Gmail pending rekhe Claude
    // page er Continue button auto-click hoy, ar accounts.google.com
    // navigation e WebViews login_hint=<chosen Gmail> append kore dey,
    // tai Google page e email prefilled thake, faka ashe na.
    private void openClaudeWithHint(String email) {
        android.widget.Toast.makeText(this,
                email + " diye login hocche…",
                android.widget.Toast.LENGTH_SHORT).show();
        proceedToGoogle(email);
    }

    private void proceedToGoogle(String email) {
        // Choose kora Gmail sathe sathe save: account list e tag
        // dekhabe, login code pending thakleo.
        if (email != null) Accounts.saveGmail(this, segment, account, email);
        // Ager mixed/stale session thakle clear kore fresh login page
        // theke shuru: purano page er state diye click korle login
        // majhpothe atke jete pare (2nd account e emontai hochhilo).
        // Fresh login page load hole Continue with Google auto-click
        // hobe, abar tap lagbe na.
        WebViews.prepareLogin(this, web, segment, account, email, () -> {
            WebViews.setAutoProceed(web);
            web.loadUrl(WebViews.CLAUDE_LOGIN);
        });
    }

    // Claude web page er "Continue with Google" tap ekhane ashe.
    public class GmailBridge {
        @android.webkit.JavascriptInterface
        public void choose() {
            runOnUiThread(() -> {
                String url = web != null ? web.getUrl() : null;
                if (url != null && url.contains("claude.ai")) showGmailList();
            });
        }
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == REQ_ACCOUNTS) {
            if (results.length > 0
                    && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                openGmailList();
            } else {
                proceedToGoogle(null);
            }
        }
    }

    @Override public void onBackPressed() {
        if ((leftDrawer != null && leftDrawer.getVisibility() == View.VISIBLE)
                || (rightDrawer != null && rightDrawer.getVisibility() == View.VISIBLE)) {
            closeDrawers();
        } else if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onResume() {
        super.onResume();
        UpdateChecker.check(this);
    }

    @Override protected void onPause() {
        super.onPause();
        if (web != null) WebViews.flush(web);
        CookieManager.getInstance().flush();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_CHOOSE_ACCOUNT) {
            String email = (res == RESULT_OK && data != null)
                    ? data.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME)
                    : null;
            if (email != null && email.contains("@")) openClaudeWithHint(email);
            // Cancel hole login page ei thakbe, abar tap kora jabe.
            return;
        }
        WebViews.onFileResult(req, res, data);
    }
}
