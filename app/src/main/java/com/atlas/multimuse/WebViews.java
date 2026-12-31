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
import android.webkit.WebView;
import android.webkit.WebViewClient;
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
        }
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
        if (Accounts.SEG_CLAUDE.equals(seg)) {
            // Google sign-in embedded WebView te block kore (disallowed_useragent)
            // jodi UA te "; wv" thake. wv token soriye Chrome moto UA dile
            // claude.ai er "Continue with Google" account chooser khulte pare.
            // Session ei WebView profile ei save thake (Custom Tab e gele
            // cookie Chrome e theke jeto, app e login asto na).
            String ua = s.getUserAgentString();
            if (ua != null) {
                ua = ua.replace("; wv", "");
                s.setUserAgentString(ua);
            }
        }
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, true);
        w.setWebViewClient(new WebViewClient());
        w.setWebChromeClient(new WebChromeClient() {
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
