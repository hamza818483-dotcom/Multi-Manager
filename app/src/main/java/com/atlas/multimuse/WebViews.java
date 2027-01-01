package com.atlas.multimuse;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebResourceRequest;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.Profile;
import androidx.webkit.ProfileStore;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

public class WebViews {
    // GPT blueprint: 1 active + 1 warm WebView, switch e reload na
    private static final java.util.Map<String, WebView> WARM =
            new java.util.LinkedHashMap<>();
    public static WebView warm(Activity act, String account) {
        return warm(act, Accounts.SEG_MUSE, account);
    }
    public static WebView warm(Activity act, String segment, String account) {
        String key = Accounts.normSegment(segment) + ":" + account;
        WebView w = WARM.get(key);
        if (w != null) {
            if (w.getParent() != null) ((android.view.ViewGroup) w.getParent()).removeView(w);
            return w;
        }
        w = create(act, segment, account);
        WARM.put(key, w);
        while (WARM.size() > 2) {
            String first = WARM.keySet().iterator().next();
            if (first.equals(key)) break;
            WebView old = WARM.remove(first);
            if (old != null) { old.stopLoading(); old.destroy(); }
        }
        return w;
    }
    public static final String HOME = "https://muse.ai/";
    public static final String CLAUDE_HOME = "https://claude.ai/";
    public static final String CLAUDE_LOGIN = "https://claude.ai/login";
    public static String home(String segment) {
        return Accounts.SEG_CLAUDE.equals(Accounts.normSegment(segment))
                ? CLAUDE_HOME : HOME;
    }
    public static ValueCallback<Uri[]> fileCallback;
    public static final int FILE_REQ = 77;

    // Gmail list theke choose kora email, prottek WebView er jonno alada
    // (static ekta hole ek account er hint onno account e lege jete pare).
    // Claude login page e login_hint dile hariye jay, tai
    // accounts.google.com navigation er somoy login_hint +
    // prompt=select_account append kora hoy, jate Google ager session
    // diye chupchap first account e login na kore choose kora
    // Gmail tai ney.
    private static final java.util.Map<WebView, String> PENDING_GMAIL =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Set<WebView> AUTO_PROCEED =
            java.util.Collections.synchronizedSet(
                    java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));
    // WebView -> profile name (session clear/flush er jonno).
    private static final java.util.Map<WebView, String> PROFILES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    // WebView -> segment/account (login success e Gmail save er jonno).
    private static final java.util.Map<WebView, String[]> OWNERS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    // Popup child WebView -> parent WebView.
    private static final java.util.Map<WebView, WebView> POPUPS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    public static void setAutoProceed(WebView w) { AUTO_PROCEED.add(w); }

    private static Profile profileOf(WebView w) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE))
            return null;
        String name = PROFILES.get(w);
        if (name == null) return null;
        try {
            return ProfileStore.getInstance().getProfile(name);
        } catch (Exception e) {
            return null;
        }
    }

    public static void flush(WebView w) {
        Profile p = profileOf(w);
        if (p != null) p.getCookieManager().flush();
        CookieManager.getInstance().flush();
    }

    /**
     * Gmail choose er por login shurur age: ei account e age onno Gmail
     * save thakle (ba kichui save na thakle, ager mixed session thakte
     * pare) ei account er profile er cookie/storage clear kore fresh
     * login hobe. Same Gmail hole session e hat dewa hoy na.
     * Clear sesh hole next chalano hoy.
     */
    public static void prepareLogin(Activity act, WebView w, String segment,
                                    String account, String email, Runnable next) {
        if (email != null) PENDING_GMAIL.put(w, email);
        else PENDING_GMAIL.remove(w);
        if (email == null) { next.run(); return; }
        String saved = Accounts.savedGmail(act, segment, account);
        // Prothombar (saved nai) clear na: cookie/storage clear korle
        // Claude/Google notun device mone kore email verification
        // code chaite pare. Clear sudhu age onno Gmail save thakle.
        if (saved == null || email.equals(saved)) { next.run(); return; }
        Profile p = profileOf(w);
        CookieManager cm = p != null ? p.getCookieManager()
                : CookieManager.getInstance();
        WebStorage ws = p != null ? p.getWebStorage()
                : WebStorage.getInstance();
        try { ws.deleteAllData(); } catch (Exception ignored) {}
        cm.removeAllCookies(ok -> act.runOnUiThread(() -> {
            cm.flush();
            next.run();
        }));
    }

    // Claude page er nijer button auto-click (abar tap lagbe na).
    // __mmProceed=1 thakle JS hook intercept kore na, soja Google e jay.
    public static final String PROCEED_JS =
            "(function(){window.__mmProceed=1;" +
            "var els=document.querySelectorAll('button,a,[role=button]');" +
            "for(var i=0;i<els.length;i++){" +
            "if((els[i].textContent||'').indexOf('Continue with Google')>=0){" +
            "els[i].click();return 'clicked';}}return 'notfound';})();";

    // Login page er Continue with Google tap intercept kore native
    // Gmail list khole. Screen e ekta matro button thake.
    private static final String HOOK_JS =
            "(function(){if(window.__mmGmailHook)return;window.__mmGmailHook=1;" +
            "function scan(){if(location.pathname.indexOf('/login')<0)return;" +
            "var els=document.querySelectorAll('button,a,[role=button]');" +
            "for(var i=0;i<els.length;i++){" +
            "if((els[i].textContent||'').indexOf('Continue with Google')>=0" +
            "&&!els[i].dataset.mmHook){els[i].dataset.mmHook='1';" +
            "els[i].addEventListener('click',function(e){" +
            "if(window.__mmProceed)return;" +
            "e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();" +
            "if(window.AndroidGmail)AndroidGmail.choose();},true);}}}" +
            "scan();new MutationObserver(scan).observe(document.documentElement," +
            "{childList:true,subtree:true});setInterval(scan,800);})();";

    @SuppressLint("SetJavaScriptEnabled")
    public static WebView create(Activity act, String account) {
        return create(act, Accounts.SEG_MUSE, account);
    }

    public static WebView create(Activity act, String segment, String account) {
        final String seg = Accounts.normSegment(segment);
        WebView w = new WebView(act);
        // Prottek account er alada profile: ekbar login korle session
        // oi profile ei save thake, onno account er sathe mix hoy na.
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            String profile = Accounts.profileName(seg, account);
            ProfileStore.getInstance().getOrCreateProfile(profile);
            WebViewCompat.setProfile(w, profile);
            PROFILES.put(w, profile);
        }
        OWNERS.put(w, new String[]{seg, account});
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        // Google login popup window e khulte chaile block hoye login
        // atke jabe, tai popup allow + onCreateWindow e same profile
        // er child WebView dewa hoy.
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        if (Accounts.SEG_CLAUDE.equals(seg)) {
            // Google sign-in embedded WebView te block kore (disallowed_useragent)
            // jodi UA te "; wv" thake. wv token soriye Chrome moto UA dile
            // claude.ai er "Continue with Google" account chooser khulte pare.
            // Session ei WebView profile ei save thake (Custom Tab e gele
            // cookie Chrome e theke jeto, app e login asto na).
            String ua = s.getUserAgentString();
            if (ua != null) {
                ua = ua.replace("; wv", "").replace("Version/4.0 ", "");
                s.setUserAgentString(ua);
            }
        }
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, true);
        final boolean claude = Accounts.SEG_CLAUDE.equals(seg);
        final WebViewClient client = new WebViewClient() {
            // Choose kora Gmail Google ke janano: login_hint diye email
            // prefilled + prompt=select_account diye Google ager session
            // chupchap reuse na kore choose kora account tai nebe.
            // Na hole 2nd account eo first account er session diye
            // login hoye first er chat eshe porto.
            private String hintedUrl(WebView view, String url) {
                if (!claude || url == null) return null;
                String gmail = PENDING_GMAIL.get(view);
                if (gmail == null) return null;
                Uri uri = Uri.parse(url);
                if (!"accounts.google.com".equals(uri.getHost())) return null;
                // SUDHU prothom OAuth request e hint: password submit,
                // challenge, callback — egula accounts.google.com ei
                // hoy, egulate hint/prompt append ba navigation kata
                // hole password POST hariye sada screen hoye jay
                // (v2.1.4 bug). OAuth endpoint chara ar kichu na.
                String path = uri.getPath() == null ? "" : uri.getPath();
                if (!path.contains("/oauth2/")) return null;
                // Loop guard: hint already thakle ar append na.
                if (url.contains("login_hint=")) return null;
                // Fragment (#...) er age append, na hole param hariye jay.
                String base = url, frag = "";
                int hash = url.indexOf('#');
                if (hash >= 0) {
                    base = url.substring(0, hash);
                    frag = url.substring(hash);
                }
                String sep = base.contains("?") ? "&" : "?";
                String out = base + sep + "login_hint=" + Uri.encode(gmail);
                // prompt already thakle ditiyo prompt dile Google
                // invalid_request diye atke jete pare.
                // prompt=select_account dewa hoy na: jor kore abar
                // account choose/password chaile Claude email code
                // verification trigger korte pare. login_hint ei
                // choose kora Gmail tai ashe.
                return out + frag;
            }

            private boolean hintRedirect(WebView view, String url) {
                String hinted = hintedUrl(view, url);
                if (hinted == null) return false;
                view.loadUrl(hinted);
                return true;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view,
                    WebResourceRequest request) {
                return hintRedirect(view, request.getUrl().toString());
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return hintRedirect(view, url);
            }

            // shouldInterceptRequest diye main-frame dhora HOY NA:
            // password submit o main-frame POST accounts.google.com e
            // jay, intercept kore faka response dile POST hariye
            // sada screen hoy (v2.1.4 bug). Server redirect er hint
            // onPageStarted ei dewa hoy, sudhu OAuth request e.

            @Override
            public void onPageStarted(WebView view, String url,
                                      android.graphics.Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                String hinted = hintedUrl(view, url);
                if (hinted != null) {
                    view.stopLoading();
                    view.loadUrl(hinted);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (!claude || url == null) return;
                Uri uri = Uri.parse(url);
                if (!"claude.ai".equals(uri.getHost())) return;
                String path = uri.getPath() == null ? "" : uri.getPath();
                if (path.contains("/login")) {
                    view.evaluateJavascript(HOOK_JS, null);
                    if (AUTO_PROCEED.remove(view)) {
                        // Button render hote somoy lagte pare (slow net),
                        // 30s porjonto retry, na hole login atke thake.
                        view.postDelayed(() -> view.evaluateJavascript(
                                "(function(){var n=0;var t=setInterval(function(){" +
                                "window.__mmProceed=1;" +
                                "var els=document.querySelectorAll('button,a,[role=button]');" +
                                "for(var i=0;i<els.length;i++){" +
                                "if((els[i].textContent||'').indexOf('Continue with Google')>=0){" +
                                "clearInterval(t);els[i].click();return;}}" +
                                "if(++n>75)clearInterval(t);},400);})();", null), 600);
                    }
                } else if (path.startsWith("/api/") || path.contains("/auth")) {
                    // Google theke callback page (majher faka page):
                    // ekhane popup bondho / success dhora jabe na,
                    // redirect hoye chat e jawa porjonto wait.
                    // Blank watchdog: 6s eo chat na ele home reload,
                    // sada screen e atke thakbe na.
                    final String cbUrl = url;
                    view.postDelayed(() -> {
                        String now = view.getUrl();
                        if (cbUrl.equals(now)) view.loadUrl(CLAUDE_HOME);
                    }, 6000);
                } else {
                    // Login hoye chat/home e geche: choose kora Gmail ei
                    // account er jonno save, pending hint clear.
                    String gmail = PENDING_GMAIL.remove(view);
                    String[] owner = OWNERS.get(view);
                    if (gmail != null && owner != null)
                        Accounts.saveGmail(act, owner[0], owner[1], gmail);
                    flush(view);
                    WebView parent = POPUPS.remove(view);
                    if (parent != null) {
                        // Popup e login sesh: popup bondho, main WebView
                        // chat e reload (session same profile ei ache).
                        if (view.getParent() instanceof android.view.ViewGroup)
                            ((android.view.ViewGroup) view.getParent())
                                    .removeView(view);
                        view.destroy();
                        parent.loadUrl(CLAUDE_HOME);
                    } else {
                        view.evaluateJavascript(HOOK_JS, null);
                        // Sada screen watchdog: chat page load sesh er
                        // 5s por o body faka thakle ekbar home reload.
                        final String pageUrl = url;
                        view.postDelayed(() -> {
                            if (!pageUrl.equals(view.getUrl())) return;
                            view.evaluateJavascript(
                                "(document.body?document.body.innerText.trim().length:0)",
                                v -> {
                                    if ("0".equals(v)
                                            && pageUrl.equals(view.getUrl()))
                                        view.loadUrl(CLAUDE_HOME);
                                });
                        }, 5000);
                    }
                }
            }
        };
        w.setWebViewClient(client);
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                    boolean isUserGesture, android.os.Message resultMsg) {
                // Google login popup: same profile er child WebView,
                // na hole popup block hoye login atke thakto.
                WebView child = new WebView(act);
                String profile = PROFILES.get(view);
                if (profile != null && WebViewFeature.isFeatureSupported(
                        WebViewFeature.MULTI_PROFILE)) {
                    WebViewCompat.setProfile(child, profile);
                    PROFILES.put(child, profile);
                }
                String gmail = PENDING_GMAIL.get(view);
                if (gmail != null) PENDING_GMAIL.put(child, gmail);
                String[] owner = OWNERS.get(view);
                if (owner != null) OWNERS.put(child, owner);
                POPUPS.put(child, view);
                WebSettings cs = child.getSettings();
                cs.setJavaScriptEnabled(true);
                cs.setDomStorageEnabled(true);
                cs.setDatabaseEnabled(true);
                cs.setSupportMultipleWindows(true);
                cs.setJavaScriptCanOpenWindowsAutomatically(true);
                String ua = view.getSettings().getUserAgentString();
                if (ua != null) cs.setUserAgentString(ua);
                CookieManager.getInstance()
                        .setAcceptThirdPartyCookies(child, true);
                child.setWebViewClient(client);
                child.setWebChromeClient(new WebChromeClient() {
                    @Override public void onCloseWindow(WebView win) {
                        POPUPS.remove(win);
                        if (win.getParent() instanceof android.view.ViewGroup)
                            ((android.view.ViewGroup) win.getParent())
                                    .removeView(win);
                        win.destroy();
                        view.loadUrl(home(seg));
                    }
                });
                android.view.ViewGroup root = (android.view.ViewGroup)
                        act.getWindow().getDecorView();
                root.addView(child, new android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT));
                WebView.WebViewTransport transport =
                        (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(child);
                resultMsg.sendToTarget();
                return true;
            }
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                act.runOnUiThread(() -> request.grant(request.getResources()));
            }
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                fileCallback = callback;
                Intent i = params.createIntent();
                try {
                    act.startActivityForResult(i, FILE_REQ);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });
        w.loadUrl(home(seg));
        return w;
    }

    public static void onFileResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != FILE_REQ || fileCallback == null) return;
        Uri[] result = null;
        if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            result = new Uri[]{data.getData()};
        }
        fileCallback.onReceiveValue(result);
        fileCallback = null;
    }
}
