package com.vyperia.appcloner;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.os.UserHandle;
import android.os.UserManager;
import android.widget.Toast;
import java.util.List;

public class LaunchActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Uri data = getIntent().getData();
            if (data == null || !"appcloner".equals(data.getScheme()) || data.getPathSegments().size() != 2) throw new IllegalArgumentException("Invalid shortcut.");
            if ("sandbox".equals(data.getHost())) {
                int id=Integer.parseInt(data.getPathSegments().get(0));
                String pkg=data.getPathSegments().get(1);
                for (Apps.App app : Sandbox.list(this)) if (app.virt==id && app.pkg.equals(pkg)) { Sandbox.open(this,app); finish(); return; }
                throw new IllegalArgumentException("This clone has been removed.");
            }
            if (!"launch".equals(data.getHost())) throw new IllegalArgumentException("Invalid shortcut.");
            UserManager users = getSystemService(UserManager.class);
            UserHandle user = users.getUserForSerialNumber(Long.parseLong(data.getPathSegments().get(0)));
            String pkg = data.getPathSegments().get(1);
            if (user == null || !users.getUserProfiles().contains(user)) throw new IllegalArgumentException("The clone space has been removed.");
            if (user.equals(Process.myUserHandle()) && !Profile.inside(this)) throw new IllegalArgumentException("This shortcut does not point to a clone.");
            LauncherApps mgr = getSystemService(LauncherApps.class);
            List<LauncherActivityInfo> apps = mgr.getActivityList(pkg, user);
            if (apps.isEmpty()) throw new IllegalArgumentException("The clone is unavailable. Turn on Work apps or clone the app again.");
            mgr.startMainActivity(apps.get(0).getComponentName(), user, null, null);
        } catch (RuntimeException err) {
            Toast.makeText(this, "Could not open clone: " + err.getMessage(), Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }
}
