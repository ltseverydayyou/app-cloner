package com.vyperia.appcloner;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.CrossProfileApps;
import android.content.pm.PackageInfo;
import android.os.UserHandle;
import android.widget.ListView;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(application=Application.class,sdk={28,36})
@LooperMode(LooperMode.Mode.PAUSED)
public class CopyFlowTest {
    private ActivityController<MainActivity> ctrl;
    private MainActivity act;
    private SharedPreferences prefs;
    private Apps.App src;

    @Before public void start() {
        Application ctx=RuntimeEnvironment.getApplication();
        prefs=ctx.getSharedPreferences("cloner",0);
        prefs.edit().clear().putString("lang","en").commit();
        PackageInfo pkg=new PackageInfo();
        pkg.packageName="com.example.target";
        pkg.applicationInfo=new ApplicationInfo();
        pkg.applicationInfo.packageName=pkg.packageName;
        pkg.applicationInfo.nonLocalizedLabel="Test app";
        pkg.applicationInfo.sourceDir="/data/app/target/base.apk";
        pkg.applicationInfo.splitSourceDirs=new String[]{"/data/app/target/split_config.arm64_v8a.apk"};
        pkg.applicationInfo.flags=ApplicationInfo.FLAG_INSTALLED|ApplicationInfo.FLAG_HAS_CODE;
        Shadows.shadowOf(ctx.getPackageManager()).installPackage(pkg);
        ctrl=Robolectric.buildActivity(MainActivity.class).create().start().resume();
        act=ctrl.get();
        src=new Apps.App(); src.pkg=pkg.packageName; src.label="Test app"; src.orig=src.label;
        src.base="/stale/base.apk"; src.splits=new String[]{"/stale/split.apk"};
        ClonerApp.error=null;
    }
    @After public void stop() {
        ClonerApp.error=null;
        ctrl.pause().stop().destroy();
    }
    private void call(String name) {
        ReflectionHelpers.callInstanceMethod(act,name);
    }
    private void appCall(String name,Apps.App app) {
        ReflectionHelpers.callInstanceMethod(act,name,ReflectionHelpers.ClassParameter.from(Apps.App.class,app));
    }
    private AlertDialog dialog() { return ShadowAlertDialog.getLatestAlertDialog(); }
    private void choose(AlertDialog box,int pos) {
        ListView list=box.getListView();
        list.performItemClick(list.getChildAt(pos),pos,list.getAdapter().getItemId(pos));
    }
    private void press(AlertDialog box,int which) {
        box.getButton(which).performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    }
    @Test public void newInstallOffersWorkBeforeSandbox() {
        appCall("make",src);
        assertEquals(0,dialog().getListView().getCheckedItemPosition());
        assertTrue(dialog().getListView().getAdapter().getItem(0).toString().contains("Work copy"));
        assertFalse(prefs.contains("profileMode"));
        press(dialog(),AlertDialog.BUTTON_NEGATIVE);
        assertFalse(prefs.contains("profileMode"));
    }
    @Test public void choosingWorkOverridesSavedSandboxWithoutStartingEngine() {
        prefs.edit().putBoolean("profileMode",false).commit();
        ClonerApp.error="Sandbox unavailable for this test";
        appCall("make",src);
        AlertDialog box=dialog();
        assertEquals(1,box.getListView().getCheckedItemPosition());
        choose(box,0); press(box,AlertDialog.BUTTON_POSITIVE);
        assertTrue(prefs.getBoolean("profileMode",false));
        assertEquals(src.pkg,prefs.getString("pendingWork",""));
        assertEquals("Work profile",Shadows.shadowOf(dialog()).getTitle().toString());
        assertEquals("[]",prefs.getString("instances","[]"));
    }
    @Test public void makeAnotherCopyUsesTheSameModeChooser() {
        prefs.edit().putBoolean("profileMode",true).commit();
        src.virt=7;
        appCall("menu",src);
        choose(dialog(),3);
        assertEquals(0,dialog().getListView().getCheckedItemPosition());
        assertEquals(2,dialog().getListView().getAdapter().getCount());
        assertFalse(prefs.contains("instances"));
    }
    @Test public void explicitWorkCopyKeepsExistingSandboxData() {
        String saved="[{\"pkg\":\"com.example.target\",\"label\":\"Test app\",\"user\":7,\"num\":1}]";
        prefs.edit().putString("instances",saved).putBoolean("profileMode",false).commit();
        src.virt=7;
        appCall("menu",src); choose(dialog(),7);
        press(dialog(),AlertDialog.BUTTON_POSITIVE);
        assertTrue(prefs.getBoolean("profileMode",false));
        assertEquals(saved,prefs.getString("instances",""));
        assertEquals(src.pkg,prefs.getString("pendingWork",""));
    }
    @Test public void explicitSandboxChoiceIsRemembered() {
        appCall("make",src);
        AlertDialog box=dialog();choose(box,1);press(box,AlertDialog.BUTTON_POSITIVE);
        assertFalse(prefs.getBoolean("profileMode",true));
        assertEquals("Create sandbox copies",dialog().getButton(AlertDialog.BUTTON_POSITIVE).getText().toString());
        assertFalse(prefs.contains("pendingWork"));
    }
    @Test public void setupCancellationClearsOnlyPendingWorkRequest() {
        prefs.edit().putString("pendingWork",src.pkg).putString("instances","[]").commit();
        ReflectionHelpers.callInstanceMethod(act,"onActivityResult",ReflectionHelpers.ClassParameter.from(int.class,10),ReflectionHelpers.ClassParameter.from(int.class,Activity.RESULT_CANCELED),ReflectionHelpers.ClassParameter.from(Intent.class,null));
        assertFalse(prefs.contains("pendingWork"));
        assertEquals("[]",prefs.getString("instances",""));
        assertEquals("[]",prefs.getString("instances","[]"));
    }
    @Test public void finishedSetupHandsOffFreshApkPartsOnce() {
        prefs.edit().putString("pendingWork",src.pkg).commit();
        Shadows.shadowOf(act.getSystemService(CrossProfileApps.class)).addTargetUserProfile(UserHandle.getUserHandleForUid(1000000));
        call("resumeWork");
        Intent sent=Shadows.shadowOf(act).getNextStartedActivity();
        assertNotNull(sent);assertEquals(Profile.ADD,sent.getAction());assertNull(sent.getComponent());
        assertEquals(src.pkg,sent.getStringExtra("pkg"));
        assertEquals("/data/app/target/base.apk",sent.getStringExtra("base"));
        assertArrayEquals(new String[]{"/data/app/target/split_config.arm64_v8a.apk"},sent.getStringArrayExtra("splits"));
        assertFalse(prefs.contains("pendingWork"));
        call("resumeWork");assertNull(Shadows.shadowOf(act).getNextStartedActivity());
    }
}
