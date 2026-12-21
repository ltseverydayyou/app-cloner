from pathlib import Path
import hashlib
import os
import shutil
import subprocess
import sys
import tempfile

root=Path(__file__).resolve().parents[1]
if os.name == 'nt' and any(c.isspace() for c in str(root)):
    base = os.environ.get('CLONER_BUILD_DIR')
    with tempfile.TemporaryDirectory(prefix='cloner-', dir=base) as folder:
        stage = Path(folder) / 'src'
        if any(c.isspace() for c in str(stage)):
            raise SystemExit('Set CLONER_BUILD_DIR to a temporary directory without spaces.')
        shutil.copytree(root, stage, ignore=shutil.ignore_patterns(
            '.git', '.gradle', 'build', '.cxx', '.externalNativeBuild',
            'release', '__pycache__', '*.jks', '*.p12', 'signing.properties'))
        subprocess.run([sys.executable, str(stage / 'scripts/build-apk.py')], cwd=stage, check=True)
        shutil.copytree(stage / 'release', root / 'release', dirs_exist_ok=True)
    raise SystemExit(0)
for key in ['CLONER_KEYSTORE','CLONER_STORE_PASS','CLONER_KEY_PASS']:
    if not os.environ.get(key):
        raise SystemExit('Missing signing setting: '+key)
subprocess.run([sys.executable,str(root/'scripts/prepare-engine.py')],check=True)
wrapper='gradlew.bat' if os.name=='nt' else './gradlew'
subprocess.run([wrapper,'--no-daemon','--max-workers=2',':app:clean',':app:assembleRelease',':app:lintRelease'],cwd=root,check=True)
subprocess.run([sys.executable,str(root/'scripts/package-apk.py')],check=True)
