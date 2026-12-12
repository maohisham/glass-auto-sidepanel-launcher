package com.glass.headunit;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

/**
 * The one Android notification for a new release: a silent banner that slides away by itself and stays in the
 * notification shade until it is tapped or swiped away. Tapping it opens Settings → Setup → App updates. It goes up
 * once per version, never while a drive is being recorded, and nothing of it is drawn on the panel itself.
 */
final class UpdateNotice {

    static final String CHANNEL = "updates";
    private static final int ID = 4801;

    private UpdateNotice() { }

    /** True when Android lets this app post notifications (on Android 13 and later the user has to allow it). */
    static boolean allowed(Context c) {
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        return nm != null && nm.areNotificationsEnabled();
    }

    /** True when the app still has to ask for the Android 13+ notification permission. */
    static boolean needsPermission(Context c) {
        return Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
    }

    /** Posts the notice for this release; false when Android doesn't allow notifications. */
    static boolean post(Context c, UpdateCheck.Release r) {
        Context app = c.getApplicationContext();
        if (!allowed(app)) return false;
        NotificationManager nm = app.getSystemService(NotificationManager.class);
        // high importance gives the banner; no sound and no vibration so it doesn't startle whoever is at the wheel
        NotificationChannel ch = new NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Once for each new version of Auto Panel Launcher");
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
        Intent open = new Intent(app, SettingsActivity.class)
                .putExtra(SettingsActivity.EXTRA_GROUP, SettingsGroups.SETUP)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent tap = PendingIntent.getActivity(app, ID, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(app, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Update available: " + r.version)
                .setContentText("Tap to download and install")
                .setCategory(Notification.CATEGORY_RECOMMENDATION)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build();
        try {
            nm.notify(ID, n);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    static void cancel(Context c) {
        NotificationManager nm = c.getApplicationContext().getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(ID);
    }
}
