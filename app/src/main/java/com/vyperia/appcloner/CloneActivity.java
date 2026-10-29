package com.vyperia.appcloner;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CloneActivity extends Activity {
    private static java.lang.ref.WeakReference<CloneActivity> active = new java.lang.ref.WeakReference<>(null);
    private final ExecutorService jobs = Executors.newSingleThreadExecutor();
    private String pkg, label;
    private ArrayList<File> files;
    private boolean busy;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        active = new java.lang.ref.WeakReference<>(this);
        if (!Profile.owner(this)) { fail("Open App Cloner in your personal apps and set up the clone space first."); return; }
        try {
            pkg = getIntent().getStringExtra("pkg");
            if (pkg == null || !pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+") || pkg.equals(getPackageName())) throw new IllegalArgumentException("Choose a valid app.");
            try {
                ApplicationInfo info = getPackageManager().getApplicationInfo(pkg, 0);
                if ((info.flags & ApplicationInfo.FLAG_INSTALLED) != 0) {
                    new AlertDialog.Builder(this).setTitle("Work copy already exists").setMessage("This app already has a Work copy. Its login and saved data have been kept.")
                        .setPositiveButton("Open", (d,w) -> open()).setNegativeButton("Close", (d,w) -> finish()).setOnCancelListener(d -> finish()).show();
                    return;
                }
            } catch (PackageManager.NameNotFoundException ignored) { }
            files = new ArrayList<>();
            files.add(valid(getIntent().getStringExtra("base")));
            String[] splits = getIntent().getStringArrayExtra("splits");
            if (splits != null) {
                if (splits.length > 256) throw new IllegalArgumentException("This app has too many APK parts.");
                for (String path : splits) files.add(valid(path));
            }
            PackageInfo pack = getPackageManager().getPackageArchiveInfo(files.get(0).getPath(), 0);
            if (pack == null || !pkg.equals(pack.packageName)) throw new IllegalArgumentException("The app changed. Refresh the list and try again.");
            pack.applicationInfo.sourceDir = files.get(0).getPath();
            pack.applicationInfo.publicSourceDir = files.get(0).getPath();
            label = pack.applicationInfo.loadLabel(getPackageManager()).toString();
            new AlertDialog.Builder(this).setTitle("Clone " + label + "?")
                .setMessage("Install a normal Android copy in your work profile. It starts with fresh data, so sign in again. Your original app and sandbox copies keep their data.")
                .setPositiveButton("Clone", (d,w) -> install()).setNegativeButton("Cancel", (d,w) -> finish()).setOnCancelListener(d -> finish()).show();
        } catch (Exception err) { fail(err.getMessage()); }
    }
    private File valid(String path) throws Exception {
        if (path == null) throw new IllegalArgumentException("The app's APK could not be found.");
        File file = new File(path).getCanonicalFile();
        String real = file.getPath();
        if (!(real.startsWith("/data/app/") || real.startsWith("/system/") || real.startsWith("/product/") || real.startsWith("/vendor/") || real.startsWith("/system_ext/")) || !real.endsWith(".apk") || !file.isFile() || !file.canRead()) throw new IllegalArgumentException("Android did not allow access to this app's APK. Update the original app, then try again.");
        return file;
    }
    private void install() {
        busy = true;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(40, 40, 40, 40);
        box.addView(new ProgressBar(this));
        TextView text = new TextView(this);
        text.setText("Cloning " + label + "…\nLarge apps can take a moment.");
        text.setGravity(Gravity.CENTER);
        text.setTextSize(18);
        text.setPadding(0, 30, 0, 0);
        box.addView(text);
        setContentView(box);
        jobs.execute(() -> {
            PackageInstaller mgr = getPackageManager().getPackageInstaller();
            int sid = -1;
            try {
                PackageInstaller.SessionParams opts = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                opts.setAppPackageName(pkg);
                long size = 0;
                for (File file : files) size += file.length();
                opts.setSize(size);
                sid = mgr.createSession(opts);
                try (PackageInstaller.Session sess = mgr.openSession(sid)) {
                    byte[] buf = new byte[65536];
                    int idx = 0;
                    for (File file : files) {
                        try (FileInputStream in = new FileInputStream(file); OutputStream out = sess.openWrite(idx == 0 ? "base.apk" : "part_" + idx + ".apk", 0, file.length())) {
                            int got;
                            while ((got = in.read(buf)) != -1) out.write(buf, 0, got);
                            sess.fsync(out);
                        }
                        idx++;
                    }
                    Intent cb = new Intent(this, InstallResult.class).putExtra("pkg", pkg).putExtra("label", label).putExtra("sid", sid);
                    PendingIntent done = PendingIntent.getBroadcast(this, sid, cb, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
                    sess.commit(done.getIntentSender());
                }
            } catch (Exception err) {
                if (sid >= 0) try { mgr.abandonSession(sid); } catch (RuntimeException ignored) { }
                runOnUiThread(() -> { busy = false; fail("Could not clone this app: " + err.getMessage()); });
            }
        });
    }
    private void showResult(Intent intent) {
        busy = false;
        boolean ok = intent.getBooleanExtra("ok", false);
        pkg = intent.getStringExtra("pkg");
        if (!ok) { fail(intent.getStringExtra("error")); return; }
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(40,40,40,40);
        TextView title = new TextView(this);
        title.setText("Clone ready");
        title.setTextSize(24);
        page.addView(title);
        android.widget.Button back = new android.widget.Button(this);
        back.setText("Back to clones");
        back.setOnClickListener(v -> { startActivity(new Intent(this, MainActivity.class)); finish(); });
        page.addView(back);
        setContentView(page);
        new AlertDialog.Builder(this).setTitle("Clone ready")
            .setMessage("You can open the new copy now, or find it in App Cloner and your launcher's Work apps.")
            .setPositiveButton("Open", (d,w) -> open()).setNeutralButton("Add to home", (d,w) -> {
                try {
                    ApplicationInfo info = getPackageManager().getApplicationInfo(pkg, 0);
                    Apps.App app = new Apps.App();
                    app.pkg = pkg;
                    app.label = info.loadLabel(getPackageManager()).toString();
                    app.icon = Apps.small(this, info.loadIcon(getPackageManager()));
                    app.user = android.os.Process.myUserHandle();
                    Shortcuts.ask(this, app);
                } catch (Exception err) { fail(err.getMessage()); }
            }).setNegativeButton("Done", (d,w) -> finish()).setOnCancelListener(d -> finish()).show();
    }
    private void open() {
        Intent intent = getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent == null) { fail("This app has no home screen activity. Open its settings to manage it."); return; }
        startActivity(intent);
        finish();
    }
    private void fail(String text) {
        new AlertDialog.Builder(this).setTitle("App Cloner").setMessage(text == null ? "Android could not complete this request." : text)
            .setPositiveButton("OK", (d,w) -> finish()).setOnCancelListener(d -> finish()).show();
    }
    static boolean deliver(Intent intent) {
        CloneActivity act = active.get();
        if (act == null || act.isFinishing() || act.isDestroyed() || !java.util.Objects.equals(act.pkg, intent.getStringExtra("pkg"))) return false;
        act.showResult(intent);
        return true;
    }
    @Override public void onBackPressed() { if (!busy) super.onBackPressed(); }
    @Override public void onDestroy() { if (active.get() == this) active.clear(); jobs.shutdown(); super.onDestroy(); }
}
