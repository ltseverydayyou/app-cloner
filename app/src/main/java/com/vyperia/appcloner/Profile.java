package com.vyperia.appcloner;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.CrossProfileApps;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.UserHandle;
import android.os.UserManager;
import java.util.Collections;

final class Profile {
    static final String ADD = "com.vyperia.appcloner.ADD_CLONE";
    static DevicePolicyManager dpm(Context ctx) { return ctx.getSystemService(DevicePolicyManager.class); }
    static ComponentName admin(Context ctx) { return new ComponentName(ctx, Admin.class); }
    static boolean inside(Context ctx) {
        if (Build.VERSION.SDK_INT >= 30) return ctx.getSystemService(UserManager.class).isManagedProfile();
        DevicePolicyManager mgr=dpm(ctx);
        return mgr.isProfileOwnerApp(ctx.getPackageName()) && mgr.isManagedProfile(admin(ctx));
    }
    static boolean owner(Context ctx) { return dpm(ctx).isProfileOwnerApp(ctx.getPackageName()) && inside(ctx); }
    static UserHandle other(Context ctx) {
        for (UserHandle user : ctx.getSystemService(CrossProfileApps.class).getTargetUserProfiles()) return user;
        return null;
    }
    static boolean hasWork(Context ctx) {
        if (inside(ctx) || other(ctx) != null) return true;
        if (dpm(ctx).isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)) return false;
        for (UserHandle user : ctx.getSystemService(UserManager.class).getUserProfiles())
            if (!user.equals(android.os.Process.myUserHandle())) return true;
        return false;
    }
    static Intent copyIntent(Context ctx, Apps.App app) {
        Intent intent = new Intent(ADD).addCategory(Intent.CATEGORY_DEFAULT)
            .putExtra("pkg",app.pkg).putExtra("base",app.base).putExtra("splits",app.splits);
        if (owner(ctx)) intent.setComponent(new ComponentName(ctx,CloneActivity.class));
        return intent;
    }
    static void refresh(Context ctx) {
        ctx.getPackageManager().setComponentEnabledSetting(new ComponentName(ctx, CloneActivity.class),
            owner(ctx) ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP);
    }
    static void configure(Context ctx) {
        if (!owner(ctx)) return;
        DevicePolicyManager mgr = dpm(ctx);
        ComponentName adm = admin(ctx);
        mgr.setProfileName(adm, "App Cloner");
        mgr.clearUserRestriction(adm, UserManager.DISALLOW_INSTALL_APPS);
        mgr.clearUserRestriction(adm, UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES);
        mgr.clearCrossProfileIntentFilters(adm);
        IntentFilter filter = new IntentFilter(ADD);
        filter.addCategory(Intent.CATEGORY_DEFAULT);
        mgr.addCrossProfileIntentFilter(adm, filter, DevicePolicyManager.FLAG_MANAGED_CAN_ACCESS_PARENT);
        if (Build.VERSION.SDK_INT >= 30) mgr.setCrossProfilePackages(adm, Collections.singleton(ctx.getPackageName()));
        mgr.setProfileEnabled(adm);
        refresh(ctx);
    }
    static void setup(Activity act) {
        if (inside(act)) throw new IllegalStateException("Open App Cloner in your personal apps first.");
        if (!dpm(act).isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE))
            throw new IllegalStateException("Android cannot add a clone space. A work profile may already exist, or your phone may block setup.");
        Intent intent = new Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE);
        intent.putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME, admin(act));
        intent.putExtra(DevicePolicyManager.EXTRA_PROVISIONING_SKIP_ENCRYPTION, false);
        act.startActivityForResult(intent, 10);
    }
    static void open(Activity act) {
        UserHandle user = other(act);
        if (user == null) throw new IllegalStateException("Set up the clone space first. If it is paused, turn on Work apps in Android settings.");
        act.getSystemService(CrossProfileApps.class).startMainActivity(new ComponentName(act, MainActivity.class), user);
    }
}
