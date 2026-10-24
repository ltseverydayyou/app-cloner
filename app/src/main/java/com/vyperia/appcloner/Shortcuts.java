package com.vyperia.appcloner;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.UserManager;
import android.widget.Toast;
import java.util.Collections;

final class Shortcuts {
    static String id(Context ctx, Apps.App app) { return "copy_"+Look.key(ctx,app); }
    static ShortcutInfo info(Context ctx, Apps.App app) {
        long user=ctx.getSystemService(UserManager.class).getSerialNumberForUser(app.user);
        Uri uri=Uri.parse("appcloner://"+(app.virt>=0?"sandbox/"+app.virt:"launch/"+user)+"/"+app.pkg);
        Intent launch=new Intent(ctx,LaunchActivity.class).setAction(Intent.ACTION_VIEW).setData(uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return new ShortcutInfo.Builder(ctx,id(ctx,app)).setShortLabel(app.label).setLongLabel(app.label)
            .setIcon(Icon.createWithBitmap(Look.draw(ctx,app,192))).setIntent(launch).build();
    }
    static void ask(Activity act, Apps.App app) {
        if (app.key==null) Look.apply(act,app);
        ShortcutManager mgr=act.getSystemService(ShortcutManager.class);
        if (!mgr.isRequestPinShortcutSupported()) {
            new AlertDialog.Builder(act).setTitle("Home screen shortcuts").setMessage("Your launcher does not accept pinned shortcuts. You can open each copy from App Cloner.").setPositiveButton("OK",null).show();
            return;
        }
        try {
            Intent done=new Intent(act,PinResult.class);
            PendingIntent cb=PendingIntent.getBroadcast(act,id(act,app).hashCode(),done,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            if (!mgr.requestPinShortcut(info(act,app),cb.getIntentSender())) Toast.makeText(act,"Your launcher could not add this shortcut.",Toast.LENGTH_LONG).show();
        } catch (RuntimeException err) { Toast.makeText(act,err.getMessage(),Toast.LENGTH_LONG).show(); }
    }
    static void refresh(Context ctx,Apps.App app) {
        ShortcutManager mgr=ctx.getSystemService(ShortcutManager.class);
        for (ShortcutInfo item : mgr.getPinnedShortcuts()) if (item.getId().equals(id(ctx,app))) { mgr.updateShortcuts(Collections.singletonList(info(ctx,app))); break; }
    }
    static void disable(Context ctx,Apps.App app) {
        ctx.getSystemService(ShortcutManager.class).disableShortcuts(Collections.singletonList(id(ctx,app)),"This clone has been removed.");
    }
}
