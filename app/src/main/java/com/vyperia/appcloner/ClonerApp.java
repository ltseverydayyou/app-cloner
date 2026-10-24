package com.vyperia.appcloner;

import android.app.Application;
import android.content.Context;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.configuration.ClientConfiguration;

public class ClonerApp extends Application {
    static String error;
    @Override protected void attachBaseContext(Context ctx) {
        super.attachBaseContext(ctx);
        if (Profile.inside(ctx)) return;
        try {
            Class.forName("me.weishu.reflection.Reflection").getMethod("unseal", Context.class).invoke(null, ctx);
            BlackBoxCore.get().doAttachBaseContext(ctx, new ClientConfiguration() {
                @Override public String getHostPackageName() { return ctx.getPackageName(); }
                @Override public boolean isEnableDaemonService() { return false; }
                @Override public boolean isEnableLauncherActivity() { return false; }
                @Override public boolean isUseVpnNetwork() { return false; }
                @Override public String getLogSenderChatId() { return ""; }
            });
        } catch (Throwable err) { error = err.toString(); }
    }
    @Override public void onCreate() {
        super.onCreate();
        if (Profile.inside(this) || error != null) return;
        try { BlackBoxCore.get().doCreate(); }
        catch (Throwable err) { error = err.toString(); }
    }
}
