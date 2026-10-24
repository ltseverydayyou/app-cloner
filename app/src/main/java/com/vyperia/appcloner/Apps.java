package com.vyperia.appcloner;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Process;
import android.os.UserHandle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

final class Apps {
    static final class App {
        String pkg, label, base, key, orig;
        String[] splits;
        Drawable icon, raw;
        UserHandle user;
        boolean cloned;
        int virt=-1, num=1, color, style;
        long created;
        boolean badge, fav;
    }
    static Drawable small(Context ctx, Drawable image) {
        int size = Math.round(48 * ctx.getResources().getDisplayMetrics().density);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cvs = new Canvas(bmp);
        image.setBounds(0, 0, size, size);
        image.draw(cvs);
        return new BitmapDrawable(ctx.getResources(), bmp);
    }
    static List<App> clones(Context ctx) {
        List<App> list = new ArrayList<>();
        UserHandle user = Profile.inside(ctx) ? Process.myUserHandle() : Profile.other(ctx);
        if (user == null) return finish(ctx,list);
        LauncherApps launch = ctx.getSystemService(LauncherApps.class);
        HashSet<String> seen = new HashSet<>();
        for (LauncherActivityInfo info : launch.getActivityList(null, user)) {
            if (Thread.currentThread().isInterrupted()) return list;
            String pkg = info.getComponentName().getPackageName();
            if (pkg.equals(ctx.getPackageName()) || !seen.add(pkg)) continue;
            if ((info.getApplicationInfo().flags & ApplicationInfo.FLAG_SYSTEM) != 0 && !ctx.getSharedPreferences("cloner", 0).getBoolean("system", false)) continue;
            App app = new App();
            app.pkg = pkg;
            app.label = info.getLabel().toString();
            app.user = user;
            app.cloned = true;
            app.icon = small(ctx, info.getBadgedIcon(0));
            list.add(app);
        }
        return finish(ctx,list);
    }
    static List<App> finish(Context ctx,List<App> list) {
        list.addAll(Sandbox.list(ctx));
        for (App app : list) Look.apply(ctx,app);
        boolean newest=ctx.getSharedPreferences("cloner",0).getBoolean("newest",false);
        list.sort((a,b) -> a.fav != b.fav ? (a.fav?-1:1) : newest ? Long.compare(b.created,a.created) : a.label.compareToIgnoreCase(b.label));
        return list;
    }
    static List<App> available(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        List<App> list = new ArrayList<>();
        HashSet<String> ready = new HashSet<>();
        for (App app : clones(ctx)) ready.add(app.pkg);
        boolean work = Profile.inside(ctx);
        boolean system = ctx.getSharedPreferences("cloner", 0).getBoolean("system", false);
        for (ApplicationInfo info : pm.getInstalledApplications(work ? PackageManager.MATCH_UNINSTALLED_PACKAGES : 0)) {
            if (Thread.currentThread().isInterrupted()) return list;
            if (info.packageName.equals(ctx.getPackageName()) || info.sourceDir == null) continue;
            if (!system && (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
            if (!work && pm.getLaunchIntentForPackage(info.packageName) == null) continue;
            App app = new App();
            app.pkg = info.packageName;
            app.label = info.loadLabel(pm).toString();
            app.base = info.sourceDir;
            app.splits = info.splitSourceDirs;
            app.icon = small(ctx, info.loadIcon(pm));
            app.cloned = ready.contains(app.pkg);
            list.add(app);
        }
        list.sort(Comparator.comparing(a -> a.label.toLowerCase(java.util.Locale.ROOT)));
        return list;
    }
}
