from pathlib import Path
import hashlib
import shutil
import tarfile
import urllib.request
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
target = root / '.engine'
rev = '7b86a9d62a974650e0659825758931cd91140827'
digest = '53ea0109f2fc0a2b657149ae17955112836ed410dd978f8c8a2337111a0af91e'
cache = root / '.cache'
cache.mkdir(exist_ok=True)
archive = cache / 'blackbox-reborn.tar.gz'
if not archive.is_file() or hashlib.sha256(archive.read_bytes()).hexdigest() != digest:
    urllib.request.urlretrieve('https://codeload.github.com/fdavids77/BlackBoxReborn/tar.gz/' + rev, archive)
if hashlib.sha256(archive.read_bytes()).hexdigest() != digest:
    raise SystemExit('Sandbox source checksum mismatch')
if not target.exists():
    with tarfile.open(archive) as pack:
        pack.extractall(cache, filter='data')
    shutil.move(str(cache / ('BlackBoxReborn-' + rev)), target)
core = target / 'Bcore'
(core / 'build.gradle').write_text('''plugins { id 'com.android.library' }
android {
    namespace 'top.niunaijun.blackbox'
    compileSdk 35
    ndkVersion '27.0.12077973'
    defaultConfig { minSdk 28; ndk { abiFilters 'arm64-v8a' } }
    buildFeatures { aidl true; buildConfig true }
    aidlPackagedList 'android/app/IServiceConnection.aidl'
    aidlPackagedList 'android/accounts/IAccountManagerResponse.aidl'
    externalNativeBuild { ndkBuild { path 'src/main/cpp/Android.mk' } }
    compileOptions { sourceCompatibility JavaVersion.VERSION_17; targetCompatibility JavaVersion.VERSION_17 }
}
dependencies {
    implementation project(':black-reflection')
    annotationProcessor project(':compiler')
    implementation 'androidx.core:core:1.13.1'
    implementation 'androidx.annotation:annotation:1.8.0'
    implementation 'com.github.tiann:FreeReflection:3.2.2'
}
''')
for name in ['LogSender.java']:
    p = core / 'src/main/java/top/niunaijun/blackbox/utils' / name
    p.write_text('''package top.niunaijun.blackbox.utils;
import java.io.File;
public final class LogSender {
    public static String send(String chatId, File logFile, String caption) { return "Log sharing is disabled."; }
}
''')
p = core / 'src/main/java/top/niunaijun/blackbox/hooks/IntegrityProxy.java'
p.write_text('''package top.niunaijun.blackbox.hooks;
import android.app.IServiceConnection;
import android.content.Intent;
public final class IntegrityProxy {
    public static void install(ClassLoader loader, String pkg) { }
    public static IServiceConnection createConnectionProxy(IServiceConnection conn, Intent intent) { return conn; }
}
''')
p = core / 'src/main/java/top/niunaijun/blackbox/app/configuration/ClientConfiguration.java'
p.write_text(p.read_text().replace('return "-1003719573856";', 'return "";'))
p = core / 'src/main/res/values/styles.xml'
p.write_text(p.read_text().replace('Theme.AppCompat.Light.NoActionBar', '@android:style/Theme.Material.NoActionBar'))
p = core / 'src/main/res/layout/activity_launcher.xml'
p.write_text('''<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="match_parent" android:layout_height="match_parent" android:orientation="vertical" android:gravity="center" android:background="#0D0918">
<ImageView android:id="@+id/iv_icon" android:layout_width="80dp" android:layout_height="80dp" android:contentDescription="@string/app_icon" />
<TextView android:id="@+id/tv_app_name" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textColor="#F3EDFF" android:textSize="18sp" />
</LinearLayout>''')
ns = 'http://schemas.android.com/apk/res/android'
ET.register_namespace('android', ns)
manifest = ET.parse(core / 'src/main/AndroidManifest.xml')
keep = {'INTERNET','ACCESS_NETWORK_STATE','ACCESS_WIFI_STATE','CHANGE_WIFI_STATE','FOREGROUND_SERVICE','FOREGROUND_SERVICE_SPECIAL_USE','FOREGROUND_SERVICE_MICROPHONE','FOREGROUND_SERVICE_CAMERA','WAKE_LOCK','VIBRATE','READ_EXTERNAL_STORAGE','WRITE_EXTERNAL_STORAGE','READ_MEDIA_IMAGES','READ_MEDIA_VIDEO','READ_MEDIA_AUDIO','CAMERA','RECORD_AUDIO','MODIFY_AUDIO_SETTINGS','POST_NOTIFICATIONS','BLUETOOTH_CONNECT','REQUEST_INSTALL_PACKAGES','QUERY_ALL_PACKAGES','ACCESS_FINE_LOCATION','ACCESS_COARSE_LOCATION'}
for child in list(manifest.getroot()):
    if child.tag == 'uses-permission' and child.get('{' + ns + '}name','').removeprefix('android.permission.') not in keep:
        manifest.getroot().remove(child)
for elem in manifest.iter():
    for key in list(elem.attrib):
        if key.startswith('{http://schemas.android.com/tools}'):
            del elem.attrib[key]
manifest.write(core / 'src/main/AndroidManifest.xml', encoding='utf-8', xml_declaration=True)
print('Sandbox source prepared at', rev)
import subprocess
import sys
subprocess.run([sys.executable,str(root/'scripts/patch-engine.py')],check=True)
