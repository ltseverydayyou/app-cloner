package top.niunaijun.blackbox.core.system.pm;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageItemInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ServiceInfo;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.os.Build;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PatternMatcher;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.utils.compat.PackageParserFix;

public final class ModernParser {
    private static final String NS="http://schemas.android.com/apk/res/android";
    public static BPackage parse(String path) throws Exception {
        Context ctx=BlackBoxCore.getContext();
        int flags=PackageManager.GET_ACTIVITIES|PackageManager.GET_RECEIVERS|PackageManager.GET_SERVICES|PackageManager.GET_PROVIDERS|PackageManager.GET_PERMISSIONS|PackageManager.GET_META_DATA|PackageManager.GET_SIGNING_CERTIFICATES|PackageManager.GET_CONFIGURATIONS;
        PackageManager pm=ctx.getPackageManager();
        PackageInfo pi=pm.getPackageArchiveInfo(path,flags);
        if(pi==null||pi.applicationInfo==null) throw new IllegalArgumentException("The app manifest could not be read.");
        try {
            PackageInfo live=pm.getPackageInfo(pi.packageName,flags);
            if(new File(live.applicationInfo.sourceDir).getCanonicalPath().equals(new File(path).getCanonicalPath())) pi=live;
        } catch(PackageManager.NameNotFoundException ignored) { }
        ApplicationInfo info=new ApplicationInfo(pi.applicationInfo);
        info.sourceDir=path; info.publicSourceDir=path;
        Resources res=pm.getResourcesForApplication(info);
        Map<String,List<IntentFilter>> filters=new HashMap<>();
        ArrayList<String> libs=new ArrayList<>(),optional=new ArrayList<>();
        AssetManager assets=AssetManager.class.getDeclaredConstructor().newInstance();
        try {
            int cookie=(Integer)AssetManager.class.getMethod("addAssetPath",String.class).invoke(assets,path);
            if(cookie==0) throw new IllegalArgumentException("The app manifest could not be opened.");
            try(XmlResourceParser xml=assets.openXmlResourceParser(cookie,"AndroidManifest.xml")) {
                String owner=null; int depth=-1; IntentFilter filter=null;
                for(int event=xml.next();event!=XmlResourceParser.END_DOCUMENT;event=xml.next()) {
                    String tag=xml.getName();
                    if(event==XmlResourceParser.START_TAG) {
                        if("activity".equals(tag)||"activity-alias".equals(tag)||"receiver".equals(tag)||"service".equals(tag)||"provider".equals(tag)) {
                            String name=value(xml,res,"name");
                            if(name!=null) { if(name.startsWith(".")) name=pi.packageName+name; else if(!name.contains(".")) name=pi.packageName+"."+name; owner=("activity-alias".equals(tag)?"activity":tag)+":"+name; depth=xml.getDepth(); }
                        } else if("uses-library".equals(tag)) {
                            String name=value(xml,res,"name"); if(name!=null) (xml.getAttributeBooleanValue(NS,"required",true)?libs:optional).add(name);
                        } else if("intent-filter".equals(tag)&&owner!=null) {
                            filter=new IntentFilter(); filter.setPriority(xml.getAttributeIntValue(NS,"priority",0));
                            filters.computeIfAbsent(owner,k -> new ArrayList<>()).add(filter);
                        } else if(filter!=null) {
                            String name=value(xml,res,"name");
                            if("action".equals(tag)&&name!=null) filter.addAction(name);
                            else if("category".equals(tag)&&name!=null) filter.addCategory(name);
                            else if("data".equals(tag)) {
                                String scheme=value(xml,res,"scheme"),mime=value(xml,res,"mimeType"),host=value(xml,res,"host");
                                if(scheme!=null) filter.addDataScheme(scheme);
                                if(mime!=null) filter.addDataType(mime);
                                if(host!=null) filter.addDataAuthority(host,value(xml,res,"port"));
                                String[] paths={"path","pathPrefix","pathPattern","pathAdvancedPattern","pathSuffix"};
                                int[] modes={PatternMatcher.PATTERN_LITERAL,PatternMatcher.PATTERN_PREFIX,PatternMatcher.PATTERN_SIMPLE_GLOB,3,4};
                                for(int i=0;i<paths.length;i++) { String part=value(xml,res,paths[i]); if(part!=null&&(i<3||Build.VERSION.SDK_INT>=31)) filter.addDataPath(part,modes[i]); }
                            }
                        }
                    } else if(event==XmlResourceParser.END_TAG) {
                        if("intent-filter".equals(tag)) filter=null;
                        if(xml.getDepth()==depth) { owner=null; depth=-1; }
                    }
                }
            }
        } finally { assets.close(); }
        BPackage pack=new BPackage();
        pack.packageName=pi.packageName; pack.applicationInfo=info; pack.baseCodePath=path;
        pack.mVersionCode=pi.versionCode; pack.mVersionName=pi.versionName; pack.mSharedUserId=pi.sharedUserId; pack.mSharedUserLabel=pi.sharedUserLabel;
        pack.mAppMetaData=info.metaData; pack.usesLibraries=libs; pack.usesOptionalLibraries=optional;
        pack.mSignatures=PackageParserFix.getSignatures(pi);
        Parcel sig=Parcel.obtain();
        try { sig.writeTypedArray(pack.mSignatures,0); sig.setDataPosition(0); pack.mSigningDetails=new BPackage.SigningDetails(sig); } finally { sig.recycle(); }
        if(pi.requestedPermissions!=null) pack.requestedPermissions.addAll(Arrays.asList(pi.requestedPermissions));
        if(pi.configPreferences!=null) pack.configPreferences=new ArrayList<>(Arrays.asList(pi.configPreferences));
        if(pi.reqFeatures!=null) pack.reqFeatures=new ArrayList<>(Arrays.asList(pi.reqFeatures));
        if(pi.activities!=null) for(ActivityInfo item:pi.activities) {
            Parcel p=component(item,filters.get("activity:"+item.name));
            try { BPackage.Activity a=new BPackage.Activity(p); a.owner=pack; for(BPackage.ActivityIntentInfo f:a.intents) f.activity=a; pack.activities.add(a); } finally { p.recycle(); }
        }
        if(pi.receivers!=null) for(ActivityInfo item:pi.receivers) {
            Parcel p=component(item,filters.get("receiver:"+item.name));
            try { BPackage.Activity a=new BPackage.Activity(p); a.owner=pack; for(BPackage.ActivityIntentInfo f:a.intents) f.activity=a; pack.receivers.add(a); } finally { p.recycle(); }
        }
        if(pi.services!=null) for(ServiceInfo item:pi.services) {
            Parcel p=component(item,filters.get("service:"+item.name));
            try { BPackage.Service s=new BPackage.Service(p); s.owner=pack; for(BPackage.ServiceIntentInfo f:s.intents) f.service=s; pack.services.add(s); } finally { p.recycle(); }
        }
        if(pi.providers!=null) for(ProviderInfo item:pi.providers) {
            Parcel p=component(item,filters.get("provider:"+item.name));
            try { BPackage.Provider v=new BPackage.Provider(p); v.owner=pack; for(BPackage.ProviderIntentInfo f:v.intents) f.provider=v; pack.providers.add(v); } finally { p.recycle(); }
        }
        if(pi.permissions!=null) for(android.content.pm.PermissionInfo item:pi.permissions) {
            Parcel p=component(item,null);
            try { BPackage.Permission v=new BPackage.Permission(p); v.owner=pack; pack.permissions.add(v); } finally { p.recycle(); }
        }
        return pack;
    }
    private static String value(XmlResourceParser xml,Resources res,String name) {
        int id=xml.getAttributeResourceValue(NS,name,0);
        if(id!=0) try { return res.getString(id); } catch(Resources.NotFoundException ignored) { }
        return xml.getAttributeValue(NS,name);
    }
    private static Parcel component(PackageItemInfo item,List<IntentFilter> filters) {
        Parcel p=Parcel.obtain(); p.writeString(item.name); p.writeBundle(item.metaData); p.writeParcelable((Parcelable)item,0); p.writeInt(filters==null?0:filters.size());
        if(filters!=null) for(IntentFilter filter:filters) p.writeParcelable(new BPackage.IntentInfo(filter),0);
        p.setDataPosition(0); return p;
    }
}
