from pathlib import Path

root=Path(__file__).resolve().parents[1]
base=root/'.engine/Bcore/src/main/java/top/niunaijun/blackbox'
path=base/'core/system/pm/BPackage.java'
text=path.read_text()
if 'public BPackage()' not in text:
    text=text.replace('    public BPackage(PackageParser.Package aPackage) {','    public BPackage() { }\n\n    public BPackage(PackageParser.Package aPackage) {')
if 'public IntentInfo(IntentFilter filter)' not in text:
    text=text.replace('        public IntentInfo(PackageParser.IntentInfo intentInfo) {','        public IntentInfo(IntentFilter filter) { this.intentFilter=filter; this.hasDefault=filter.hasCategory(android.content.Intent.CATEGORY_DEFAULT); }\n\n        public IntentInfo(PackageParser.IntentInfo intentInfo) {')
path.write_text(text)
path=base/'core/system/pm/Settings.java'
text=path.read_text()
sig='    BPackageSettings getPackageLPw(String name, PackageParser.Package aPackage, InstallOption installOption) {'
if 'getPackageLPw(String name, BPackage parsed' not in text:
    text=text.replace(sig,sig+'\n        return getPackageLPw(name,new BPackage(aPackage),installOption);\n    }\n\n    BPackageSettings getPackageLPw(String name, BPackage parsed, InstallOption installOption) {')
    text=text.replace('origSettings.pkg = new BPackage(aPackage);','origSettings.pkg = parsed;')
    text=text.replace('if (!currPackageSourcePath.equals(bPackageSettings.pkg.baseCodePath)) {','if (android.os.Build.VERSION.SDK_INT>=33) {\n                    BPackage fresh=ModernParser.parse(currPackageSourcePath);\n                    fresh.installOption=bPackageSettings.installOption; fresh.mExtras=bPackageSettings; bPackageSettings.pkg=fresh;\n                } else if (!currPackageSourcePath.equals(bPackageSettings.pkg.baseCodePath)) {')
path.write_text(text)
path=base/'core/system/pm/BPackageManagerService.java'
text=path.read_text()
if 'BPackage parsed;' not in text:
    start=text.index('            PackageParser.Package aPackage = parserApk(apkFile.getAbsolutePath());')
    end=text.index('            \n            BProcessManagerService.get().killPackageAsUser',start)
    text=text[:start]+'''            BPackage parsed;
            if (android.os.Build.VERSION.SDK_INT>=33) parsed=ModernParser.parse(apkFile.getAbsolutePath());
            else {
                PackageParser.Package old=parserApk(apkFile.getAbsolutePath());
                if(old==null) return result.installError("The app manifest could not be read.");
                parsed=new BPackage(old);
            }
            result.packageName=parsed.packageName;
            BPackageSettings bPackageSettings=mSettings.getPackageLPw(parsed.packageName,parsed,option);
''' + text[end:]
    text=text.replace('mSettings.scanPackage(aPackage.packageName);','mSettings.scanPackage(parsed.packageName);')
text=text.replace('killPackageAsUser(aPackage.packageName, userId)','killPackageAsUser(parsed.packageName, userId)')
path.write_text(text)
path=base/'core/system/pm/ModernParser.java'
path.write_text((root/'scripts/engine/ModernParser.java').read_text())
path=base/'BlackBoxCore.java'
path.write_text(path.read_text().replace('            startLogcat();',''))
print('Android manifest component parser prepared')
