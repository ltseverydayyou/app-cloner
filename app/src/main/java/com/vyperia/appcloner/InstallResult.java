package com.vyperia.appcloner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

public class InstallResult extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent ask = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (ask != null) ctx.startActivity(ask.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        boolean ok = status == PackageInstaller.STATUS_SUCCESS;
        String pkg = intent.getStringExtra("pkg");
        if (ok && pkg != null) {
            java.util.Set<String> saved = new java.util.HashSet<>(ctx.getSharedPreferences("cloner", 0).getStringSet("clones", java.util.Collections.emptySet()));
            saved.add(pkg);
            ctx.getSharedPreferences("cloner", 0).edit().putStringSet("clones", saved).apply();
        }
        Intent result = new Intent().putExtra("ok", ok).putExtra("pkg", pkg).putExtra("error", intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
        if (!CloneActivity.deliver(result)) Toast.makeText(ctx, ok ? "Clone ready. Open App Cloner to find it." : "Could not clone app. Please try again.", Toast.LENGTH_LONG).show();
    }
}
