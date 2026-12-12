package com.glass.headunit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Runs after this app was replaced by a newer version. When the update was started from Settings, the panel opens
 * again by itself (Android closes the app to install it); it needs "display over other apps" to do that.
 */
public class UpdatedReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (!Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) return;
        boolean ours = Updater.get(ctx).takeInstalling();
        Spike.log("update: installed " + Updater.get(ctx).installedVersion() + (ours ? " from Settings" : ""));
        UpdateNotice.cancel(ctx);   // the update is in: its notice, if still showing, is out of date
        BubbleService.apply(ctx);
        if (!ours) return;
        if (!android.provider.Settings.canDrawOverlays(ctx)) {
            Spike.log("update: 'display over other apps' is not granted, so the panel wasn't opened again");
            return;
        }
        try {
            ctx.startActivity(new Intent(ctx, PanelActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Spike.log("update: could not open the panel again (" + e.getClass().getSimpleName() + ")");
        }
    }
}
