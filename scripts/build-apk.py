import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile

root = Path(__file__).resolve().parents[1]
sdk = Path(os.environ['ANDROID_HOME'])
jdk = Path(os.environ['JAVA_HOME'])
tools = sdk / 'build-tools' / '35.0.0'
android = sdk / 'platforms' / 'android-35' / 'android.jar'
suffix = '.exe' if os.name == 'nt' else ''
for key in ['CLONER_KEYSTORE', 'CLONER_STORE_PASS', 'CLONER_KEY_PASS']:
    if not os.environ.get(key):
        raise SystemExit('Missing release signing setting: ' + key)

def run(*args):
    subprocess.run([str(arg) for arg in args], check=True)

with tempfile.TemporaryDirectory() as tmp:
    work = Path(tmp)
    ET.register_namespace('android', 'http://schemas.android.com/apk/res/android')
    manifest = ET.parse(root / 'app/src/main/AndroidManifest.xml')
    manifest.getroot().set('package', 'com.vyperia.appcloner')
    manifest.write(work / 'AndroidManifest.xml', encoding='utf-8', xml_declaration=True)
    run(tools / ('aapt2' + suffix), 'compile', '--dir', root / 'app/src/main/res', '-o', work / 'res.zip')
    run(tools / ('aapt2' + suffix), 'link', '-I', android, '--manifest', work / 'AndroidManifest.xml', '--min-sdk-version', '28', '--target-sdk-version', '35', '--version-code', '1', '--version-name', '1.0.0', '-o', work / 'base.apk', work / 'res.zip')
    classes = work / 'classes'
    classes.mkdir()
    run(jdk / 'bin' / ('javac' + suffix), '--release', '8', '-encoding', 'UTF-8', '-classpath', android, '-d', classes, *sorted((root / 'app/src/main/java').rglob('*.java')))
    with zipfile.ZipFile(work / 'classes.jar', 'w') as jar:
        for path in classes.rglob('*.class'):
            jar.write(path, path.relative_to(classes))
    dex = work / 'dex'
    dex.mkdir()
    run(tools / ('d8.bat' if os.name == 'nt' else 'd8'), '--lib', android, '--min-api', '28', '--output', dex, work / 'classes.jar')
    with zipfile.ZipFile(work / 'base.apk', 'a', compression=zipfile.ZIP_DEFLATED) as apk:
        for path in dex.glob('*.dex'):
            apk.write(path, path.name)
    run(tools / ('zipalign' + suffix), '-p', '-f', '4', work / 'base.apk', work / 'aligned.apk')
    out = root / 'release'
    out.mkdir(exist_ok=True)
    target = out / 'VyperiaAppCloner-v1.0.0.apk'
    signer = tools / ('apksigner.bat' if os.name == 'nt' else 'apksigner')
    run(signer, 'sign', '--ks', os.environ['CLONER_KEYSTORE'], '--ks-key-alias', 'app-cloner', '--ks-pass', 'env:CLONER_STORE_PASS', '--key-pass', 'env:CLONER_KEY_PASS', '--out', target, work / 'aligned.apk')
    run(signer, 'verify', '--verbose', target)
    (out / 'SHA256SUMS').write_text(hashlib.sha256(target.read_bytes()).hexdigest() + '  ' + target.name + '\n')
    print('Signed release ready:', target)
