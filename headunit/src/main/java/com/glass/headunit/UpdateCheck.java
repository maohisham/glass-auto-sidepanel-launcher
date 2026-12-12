package com.glass.headunit;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The rules of the in-app update, with no Android in them: reads GitHub's "latest release" answer, finds its APK and its
 * SHA-256, and says whether that release is newer than the one installed.
 */
final class UpdateCheck {

    /** The releases this app updates from. */
    static final String LATEST_URL = "https://api.github.com/repos/maohisham/glass-auto-sidepanel-launcher/releases/latest";

    /** How often the app looks by itself; a tap on "Check for updates" always looks. */
    static final long EVERY_MS = 12L * 60 * 60 * 1000;

    private UpdateCheck() { }

    /** One release: its version (no "v"), the APK's address, name, size and SHA-256 (lower-case hex, or "" if GitHub gave none). */
    static final class Release {
        final String version, apkUrl, apkName, sha256;
        final long size;

        Release(String version, String apkUrl, String apkName, long size, String sha256) {
            this.version = version;
            this.apkUrl = apkUrl;
            this.apkName = apkName;
            this.size = size;
            this.sha256 = sha256;
        }
    }

    /** The release in GitHub's answer, or null when it is a draft, a pre-release, or has no APK. */
    static Release parse(String json) {
        if (json == null) return null;
        try {
            JSONObject o = new JSONObject(json);
            if (o.optBoolean("draft") || o.optBoolean("prerelease")) return null;
            String version = clean(o.optString("tag_name", ""));
            if (parts(version) == null) return null;
            JSONArray assets = o.optJSONArray("assets");
            if (assets == null) return null;
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i);
                String name = a.optString("name", "");
                String url = a.optString("browser_download_url", "");
                if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(".apk") || !url.startsWith("https://")) continue;
                String digest = a.optString("digest", "");
                String sha = digest.startsWith("sha256:") ? digest.substring(7).toLowerCase(java.util.Locale.ROOT) : "";
                return new Release(version, url, name, a.optLong("size", -1), sha);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** True when the release's version is higher than the installed one ("0.10.3-headunit" and "v0.10.4" compare as 0.10.3 and 0.10.4). */
    static boolean newer(String installed, String release) {
        int[] a = parts(clean(installed)), b = parts(clean(release));
        if (a == null || b == null) return false;
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0, y = i < b.length ? b[i] : 0;
            if (x != y) return y > x;
        }
        return false;
    }

    /** True when the app should look by itself: never looked, the clock went back, or EVERY_MS has passed. */
    static boolean due(long lastCheckMs, long nowMs) {
        return lastCheckMs <= 0 || nowMs < lastCheckMs || nowMs - lastCheckMs >= EVERY_MS;
    }

    /**
     * True when the notice for this release should go up now: it is newer than the installed app, no notice went up
     * for it before (tapped, swiped away or still showing), and no drive is under way.
     */
    static boolean shouldNotify(String installed, String release, String notified, boolean driving) {
        if (driving || release == null || release.isEmpty()) return false;
        if (clean(release).equals(clean(notified))) return false;
        return newer(installed, release);
    }

    /** "v0.10.3" and "0.10.3-headunit" both give "0.10.3". */
    static String clean(String v) {
        if (v == null) return "";
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        int cut = s.indexOf('-');
        if (cut >= 0) s = s.substring(0, cut);
        return s;
    }

    private static int[] parts(String v) {
        if (v == null || v.isEmpty()) return null;
        String[] p = v.split("\\.");
        int[] out = new int[p.length];
        try {
            for (int i = 0; i < p.length; i++) out[i] = Integer.parseInt(p[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        return out;
    }
}
