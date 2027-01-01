package com.atlas.multimuse;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;

public class Accounts {
    private static final String PREF = "multi_muse";
    public static final String SEG_MUSE = "muse";
    public static final String SEG_CLAUDE = "claude";

    public static String normSegment(String seg) {
        return SEG_CLAUDE.equals(seg) ? SEG_CLAUDE : SEG_MUSE;
    }

    private static String key(String seg) {
        return SEG_CLAUDE.equals(normSegment(seg)) ? "claude_accounts" : "accounts";
    }

    public static List<String> load(Context c) { return load(c, SEG_MUSE); }

    public static List<String> load(Context c, String seg) {
        seg = normSegment(seg);
        SharedPreferences p = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String raw = p.getString(key(seg), null);
        List<String> out = new ArrayList<>();
        if (raw == null) {
            if (SEG_CLAUDE.equals(seg)) {
                out.add("Claude-01");
                out.add("Claude-02");
            } else {
                for (int i = 1; i <= 5; i++) out.add(String.format("Muse-%02d", i));
            }
            save(c, seg, out);
            return out;
        }
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
        } catch (Exception ignored) {}
        if (out.isEmpty()) out.add(SEG_CLAUDE.equals(seg) ? "Claude-01" : "Muse-01");
        return out;
    }

    public static void save(Context c, List<String> list) { save(c, SEG_MUSE, list); }

    public static void save(Context c, String seg, List<String> list) {
        JSONArray a = new JSONArray();
        for (String s : list) a.put(s);
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putString(key(seg), a.toString()).apply();
    }

    // Prottek account e sesh choose kora Gmail mone rakha hoy, jate
    // onno Gmail choose korle ager (mixed) session clear kore fresh
    // login hoy, first account er chat eshe na pore.
    public static String savedGmail(Context c, String seg, String account) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getString("gmail_" + normSegment(seg) + "_" + account, null);
    }

    public static void saveGmail(Context c, String seg, String account, String email) {
        if (email == null) return;
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putString("gmail_" + normSegment(seg) + "_" + account, email).apply();
    }

    public static void moveGmail(Context c, String seg, String oldName, String newName) {
        String g = savedGmail(c, seg, oldName);
        SharedPreferences.Editor e = c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .remove("gmail_" + normSegment(seg) + "_" + oldName);
        if (g != null) e.putString("gmail_" + normSegment(seg) + "_" + newName, g);
        e.apply();
    }

    public static void clearGmail(Context c, String seg, String account) {
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .remove("gmail_" + normSegment(seg) + "_" + account).apply();
    }

    public static String profileName(String account) {
        return profileName(SEG_MUSE, account);
    }

    public static String profileName(String seg, String account) {
        // Muse profile name ager tai rakha, saved session harabe na.
        // Claude alada prefix, Muse er sathe mix hobe na.
        String base = account.toLowerCase().replaceAll("[^a-z0-9]+", "_");
        return SEG_CLAUDE.equals(normSegment(seg))
                ? "profile_claude_" + base : "profile_" + base;
    }
}
