from pathlib import Path
import hashlib
import os
import shutil
import subprocess

root=Path(__file__).resolve().parents[1]
for key in ['CLONER_KEYSTORE','CLONER_STORE_PASS','CLONER_KEY_PASS']:
    if not os.environ.get(key):
        raise SystemExit('Missing signing setting: '+key)
subprocess.run(['python3',str(root/'scripts/prepare-engine.py')],check=True)
wrapper='gradlew.bat' if os.name=='nt' else './gradlew'
subprocess.run([wrapper,'--no-daemon','--max-workers=2',':app:clean',':app:assembleRelease',':app:lintRelease'],cwd=root,check=True)
subprocess.run(['python3',str(root/'scripts/package-apk.py')],check=True)
