from pathlib import Path
import hashlib
import os
import subprocess
import tempfile
import zipfile

root=Path(__file__).resolve().parents[1]
sdk=Path(os.environ['ANDROID_HOME'])
tools=sdk/'build-tools/35.0.0'
suffix='.exe' if os.name=='nt' else ''
out=root/'release'
out.mkdir(exist_ok=True)
target=out/'VyperiaAppCloner-v2.0.1.apk'
with tempfile.TemporaryDirectory() as folder:
    temp=Path(folder)
    with zipfile.ZipFile(root/'app/build/outputs/apk/release/app-release.apk') as src, zipfile.ZipFile(temp/'packed.apk','w') as dest:
        for item in src.infolist():
            if item.filename.startswith('META-INF/') and item.filename.endswith(('.SF','.RSA','.DSA','.EC','MANIFEST.MF')):
                continue
            data=src.read(item)
            if item.filename.endswith('.dex'):
                item.compress_type=zipfile.ZIP_DEFLATED
            dest.writestr(item,data)
    subprocess.run([str(tools/('zipalign'+suffix)),'-p','-f','4',str(temp/'packed.apk'),str(temp/'aligned.apk')],check=True)
    signer=tools/('apksigner.bat' if os.name=='nt' else 'apksigner')
    subprocess.run([str(signer),'sign','--ks',os.environ['CLONER_KEYSTORE'],'--ks-key-alias','app-cloner','--ks-pass','env:CLONER_STORE_PASS','--key-pass','env:CLONER_KEY_PASS','--out',str(target),str(temp/'aligned.apk')],check=True)
    subprocess.run([str(signer),'verify','--verbose',str(target)],check=True)
(out/'SHA256SUMS').write_text(hashlib.sha256(target.read_bytes()).hexdigest()+'  '+target.name+'\n')
print('Signed APK:',target,'bytes:',target.stat().st_size)
