package com.vyperia.appcloner;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.UserManager;
import android.widget.EditText;
import android.widget.Toast;

final class Shortcuts {
    static void ask(Activity act, Apps.App app) {
        ShortcutManager mgr = act.getSystemService(ShortcutManager.class);
        if (!mgr.isRequestPinShortcutSupported()) {
            new AlertDialog.Builder(act).setTitle("Home screen shortcuts")
                .setMessage("Your launcher does not accept shortcuts from apps. Find the cloned app in the Work tab or app drawer, then hold its icon and drag it onto your home screen.")
                .setPositiveButton("OK", null).show();
            return;
        }
        EditText name = new EditText(act);
        name.setSingleLine(true);
        name.setText(app.label + " · Clone");
        name.setSelectAllOnFocus(true);
        new AlertDialog.Builder(act).setTitle("Add to home screen").setMessage("Choose a name. Your launcher will ask you to confirm.")
            .setView(name).setNegativeButton("Cancel", null).setPositiveButton("Add", (d, w) -> {
                String label = name.getText().toString().trim();
                if (label.isEmpty()) label = app.label + " · Clone";
                long user = act.getSystemService(UserManager.class).getSerialNumberForUser(app.user);
                Intent launch = new Intent(act, LaunchActivity.class).setAction(Intent.ACTION_VIEW)
                    .setData(Uri.parse("appcloner://launch/" + user + "/" + app.pkg))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                Bitmap bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
                Canvas cvs = new Canvas(bmp);
                app.icon.setBounds(10, 10, 174, 174);
                app.icon.draw(cvs);
                Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
                pen.setColor(Color.rgb(190, 237, 112));
                cvs.drawRoundRect(124, 124, 188, 188, 12, 12, pen);
                pen.setColor(Color.rgb(17, 21, 18));
                pen.setTextAlign(Paint.Align.CENTER);
                pen.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                pen.setTextSize(45);
                cvs.drawText("2", 156, 173, pen);
                String id = "clone_" + user + "_" + app.pkg;
                ShortcutInfo info = new ShortcutInfo.Builder(act, id).setShortLabel(label)
                    .setLongLabel(label).setIcon(Icon.createWithBitmap(bmp)).setIntent(launch).build();
                Intent done = new Intent(act, PinResult.class);
                PendingIntent cb = PendingIntent.getBroadcast(act, id.hashCode(), done, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                try {
                    if (!mgr.requestPinShortcut(info, cb.getIntentSender())) Toast.makeText(act, "Your launcher could not add this shortcut.", Toast.LENGTH_LONG).show();
                } catch (RuntimeException err) {
                    Toast.makeText(act, "Could not add shortcut: " + err.getMessage(), Toast.LENGTH_LONG).show();
                }
            }).show();
    }
}
