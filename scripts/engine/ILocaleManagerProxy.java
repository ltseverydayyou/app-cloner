package top.niunaijun.blackbox.fake.service;

import android.content.Context;
import android.os.IBinder;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import black.android.os.BRServiceManager;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;

public class ILocaleManagerProxy extends BinderInvocationStub {
    public ILocaleManagerProxy() { super(BRServiceManager.get().getService("locale")); }
    @Override protected Object getWho() {
        try {
            Class<?> stub=Class.forName("android.app.ILocaleManager$Stub");
            return stub.getMethod("asInterface",IBinder.class).invoke(null,BRServiceManager.get().getService("locale"));
        } catch(ReflectiveOperationException err) { throw new IllegalStateException("Locale service unavailable",err); }
    }
    @Override protected void inject(Object base,Object proxy) {
        replaceSystemService("locale");
        Object manager=BlackBoxCore.getContext().getSystemService("locale");
        if(manager!=null) try {
            Field field=Class.forName("android.app.LocaleManager").getDeclaredField("mService");
            field.setAccessible(true);field.set(manager,proxy);
        } catch(ReflectiveOperationException err) { throw new IllegalStateException("Locale service could not be attached",err); }
    }
    public static Object[] queryArgs(String method,Object[] args,String guest,String host,int user) {
        if(!"getApplicationLocales".equals(method)||args==null||args.length<2||guest==null||!guest.equals(args[0])||!(args[1] instanceof Integer)) return args;
        Object[] copy=args.clone();copy[0]=host;copy[1]=user;return copy;
    }
    @Override public Object invoke(Object proxy,Method method,Object[] args) throws Throwable {
        return super.invoke(proxy,method,queryArgs(method.getName(),args,BActivityThread.getAppPackageName(),BlackBoxCore.getHostPkg(),BlackBoxCore.getHostUserId()));
    }
    @Override public boolean isBadEnv() { return false; }
}
