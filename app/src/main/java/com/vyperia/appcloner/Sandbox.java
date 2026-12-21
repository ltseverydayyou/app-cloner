package com.vyperia.appcloner;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Process;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.system.user.BUserInfo;
import top.niunaijun.blackbox.entity.pm.InstallResult;

final class Sandbox {
    static void check(Context ctx) {
        if (Profile.inside(ctx)) throw new IllegalStateException("Open the personal copy of App Cloner to make multiple copies.");
        if (ClonerApp.error != null) throw new IllegalStateException("The sandbox could not start on this Android build. " + ClonerApp.error);
    }
    static JSONArray saved(Context ctx) {
        try { return new JSONArray(ctx.getSharedPreferences("cloner",0).getString("instances","[]")); }
        catch (Exception err) { throw new IllegalStateException("The clone list could not be read.",err); }
    }
    static List<Apps.App> list(Context ctx) {
        List<Apps.App> result = new ArrayList<>();
        if (Profile.inside(ctx)) return result;
        JSONArray data = saved(ctx);
        for (int i=0;i<data.length();i++) {
            JSONObject item = data.optJSONObject(i);
            if (item == null) continue;
            Apps.App app = new Apps.App();
            app.pkg = item.optString("pkg"); app.orig = item.optString("label",app.pkg);
            app.label = app.orig; app.virt = item.optInt("user",-1); app.num = item.optInt("num",1);
            app.created = item.optLong("created"); app.user = Process.myUserHandle(); app.cloned = true;
            if (app.virt < 0 || app.pkg.isEmpty()) continue;
            try {
                ApplicationInfo info = ctx.getPackageManager().getApplicationInfo(app.pkg,0);
                app.icon = Apps.small(ctx,info.loadIcon(ctx.getPackageManager()));
            } catch (Exception err) { app.icon = ctx.getPackageManager().getDefaultActivityIcon(); }
            result.add(app);
        }
        return result;
    }
    static synchronized Apps.App create(Context ctx, Apps.App src) {
        check(ctx);
        BlackBoxCore core = BlackBoxCore.get();
        int id = ctx.getSharedPreferences("cloner",0).getInt("nextUser",1), num=1;
        for (BUserInfo user : core.getUsers()) id = Math.max(id,user.id+1);
        JSONArray data = saved(ctx);
        for (int i=0;i<data.length();i++) {
            JSONObject item = data.optJSONObject(i);
            if (item != null && src.pkg.equals(item.optString("pkg"))) num = Math.max(num,item.optInt("num",1)+1);
        }
        if (id <= 0 || id == Integer.MAX_VALUE) throw new IllegalStateException("The sandbox cannot allocate another copy.");
        if (core.createUser(id) == null) throw new IllegalStateException("The sandbox service is unavailable. Restart App Cloner and try again.");
        try {
            InstallResult result = core.installPackageAsUser(src.pkg,id);
            if (result == null || !result.success || !core.isInstalled(src.pkg,id)) throw new IllegalStateException(result == null ? "No installation result was returned." : result.msg == null ? "This app could not be copied into the sandbox." : result.msg);
            JSONObject item = new JSONObject();
            item.put("pkg",src.pkg); item.put("label",src.orig == null ? src.label : src.orig);
            item.put("user",id); item.put("num",num); item.put("created",System.currentTimeMillis());
            data.put(item);
            if (!ctx.getSharedPreferences("cloner",0).edit().putString("instances",data.toString()).putInt("nextUser",id+1).commit()) throw new IllegalStateException("The clone list could not be saved.");
        } catch (Exception err) {
            core.deleteUser(id);
            throw new IllegalStateException(err.getMessage(),err);
        }
        for (Apps.App app : list(ctx)) if (app.virt == id) { Look.apply(ctx,app); return app; }
        throw new IllegalStateException("The new clone could not be found.");
    }
    static boolean exists(Context ctx, String pkg, int user) {
        for (Apps.App app : list(ctx)) if (app.virt == user && app.pkg.equals(pkg)) return true;
        return false;
    }
    static void open(Context ctx, Apps.App app) {
        check(ctx);
        if (!exists(ctx,app.pkg,app.virt)) throw new IllegalStateException("This clone has been removed.");
        android.content.Intent intent=BlackBoxCore.getBPackageManager().getLaunchIntentForPackage(app.pkg,app.virt);
        if (intent==null || BlackBoxCore.getBActivityManager().startActivityAms(app.virt,intent,intent.resolveType(ctx),null,null,-1,intent.getFlags(),null)<0) throw new IllegalStateException("This app could not be opened in the sandbox.");
    }
    static void stop(Context ctx, Apps.App app) { check(ctx); BlackBoxCore.get().stopPackage(app.pkg,app.virt); }
    static void reset(Context ctx, Apps.App app) { check(ctx); stop(ctx,app); BlackBoxCore.get().clearPackage(app.pkg,app.virt); }
    static synchronized void remove(Context ctx, Apps.App app) {
        check(ctx);
        if (app.virt < 1 || !exists(ctx,app.pkg,app.virt)) throw new IllegalArgumentException("Unknown clone.");
        BlackBoxCore core = BlackBoxCore.get();
        core.stopPackage(app.pkg,app.virt); core.deleteUser(app.virt);
        if (core.isInstalled(app.pkg,app.virt)) throw new IllegalStateException("This clone could not be removed.");
        JSONArray old = saved(ctx), next = new JSONArray();
        for (int i=0;i<old.length();i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && item.optInt("user",-1) != app.virt) next.put(item);
        }
        ctx.getSharedPreferences("cloner",0).edit().putString("instances",next.toString()).commit();
        Shortcuts.disable(ctx,app);
    }
}
