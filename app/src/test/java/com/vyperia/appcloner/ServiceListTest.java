package com.vyperia.appcloner;

import android.app.Application;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Parcel;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.env.AppSystemEnv;
import top.niunaijun.blackbox.core.system.pm.BPackage;
import top.niunaijun.blackbox.core.system.pm.BPackageUserState;
import top.niunaijun.blackbox.core.system.pm.PackageManagerCompat;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(application=Application.class,sdk={28,36},shadows={ServiceListTest.Core.class,ServiceListTest.Env.class,ServiceListTest.Info.class})
public class ServiceListTest {
    @Implements(value=BlackBoxCore.class,isInAndroidSdk=false)
    public static class Core {
        @Implementation protected static void __staticInitializer__() {}
        @Implementation protected static Context getContext() { return RuntimeEnvironment.getApplication(); }
    }
    @Implements(value=AppSystemEnv.class,isInAndroidSdk=false)
    public static class Env {
        @Implementation protected static boolean isBlackPackage(String pkg) { return false; }
    }
    @Implements(value=PackageManagerCompat.class,isInAndroidSdk=false)
    public static class Info {
        @Implementation protected static ApplicationInfo generateApplicationInfo(BPackage pkg,int flags,BPackageUserState state,int user) {
            return new ApplicationInfo(pkg.applicationInfo);
        }
    }
    private PackageInfo services(int flags) {
        BPackage pkg=new BPackage();pkg.packageName="com.example.camera";pkg.applicationInfo=new ApplicationInfo();pkg.applicationInfo.packageName=pkg.packageName;
        ServiceInfo svc=new ServiceInfo();svc.packageName=pkg.packageName;svc.name="com.example.camera.StreamService";svc.applicationInfo=pkg.applicationInfo;
        Parcel p=Parcel.obtain();
        try {
            p.writeString(svc.name);p.writeBundle(null);p.writeParcelable(svc,0);p.writeInt(0);p.setDataPosition(0);
            BPackage.Service item=new BPackage.Service(p);item.owner=pkg;pkg.services.add(item);
        } finally { p.recycle(); }
        return PackageManagerCompat.generatePackageInfo(pkg,flags,0,0,BPackageUserState.create(),1);
    }
    @Test public void metadataRequestDoesNotHideServicesWithoutMetadata() {
        PackageInfo info=services(PackageManager.GET_SERVICES|PackageManager.GET_META_DATA);
        assertNotNull(info.services);assertEquals(1,info.services.length);
        assertEquals("com.example.camera.StreamService",info.services[0].name);
        assertNull(info.services[0].metaData);
    }
    @Test public void plainServiceRequestKeepsTheSameService() {
        PackageInfo info=services(PackageManager.GET_SERVICES);
        assertNotNull(info.services);assertEquals(1,info.services.length);
        assertEquals("com.example.camera.StreamService",info.services[0].name);
    }
}
