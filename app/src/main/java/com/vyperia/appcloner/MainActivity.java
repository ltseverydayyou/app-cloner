package com.vyperia.appcloner;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
    private final ExecutorService jobs=Executors.newSingleThreadExecutor();
    private final List<Apps.App> all=new ArrayList<>(), shown=new ArrayList<>();
    private final Rows rows=new Rows();
    private SharedPreferences prefs;
    private LinearLayout root,content;
    private TextView status,empty;
    private EditText search;
    private java.util.concurrent.Future<?> task;
    private int tab,load,accent=Look.PURPLE;
    private boolean bgLang,loading,working;
    private AtomicBoolean cancel;

    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private String t(String en,String bg) { return bgLang?bg:en; }
    private LinearLayout col() { LinearLayout v=new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    private LinearLayout row() { LinearLayout v=new LinearLayout(this); v.setGravity(Gravity.CENTER_VERTICAL); return v; }
    private GradientDrawable shape(int color) { GradientDrawable v=new GradientDrawable(); v.setColor(color); v.setCornerRadius(dp(8)); return v; }
    private TextView text(String value,int size,int color,boolean bold) {
        TextView v=new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color); if(bold) v.setTypeface(Typeface.DEFAULT_BOLD); return v;
    }
    private Button button(String label,boolean primary,Runnable action) {
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(14); b.setMinHeight(dp(46)); b.setMinimumHeight(dp(46)); b.setPadding(dp(14),0,dp(14),0);
        b.setTextColor(primary?Look.BG:Look.INK); b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x338E75BC),shape(primary?accent:0xFF30243F),null));
        b.setOnClickListener(v -> { v.animate().scaleX(.97f).scaleY(.97f).setDuration(65).withEndAction(() -> v.animate().scaleX(1).scaleY(1).setDuration(110)); try { action.run(); } catch(RuntimeException err) { error(err.getMessage()); } }); return b;
    }
    private void gap(LinearLayout box,int n) { box.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n))); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); prefs=getSharedPreferences("cloner",0); bgLang=prefs.getString("lang",Locale.getDefault().getLanguage()).equals("bg");
        if(state!=null) tab=state.getInt("tab",0);
        try { if(Profile.owner(this)) Profile.configure(this); else Profile.refresh(this); } catch(RuntimeException err) { toast(err.getMessage()); }
        render();
    }
    @Override protected void onResume() { super.onResume(); if(content!=null&&!loading&&!working&&tab!=2) reload(); }
    @Override protected void onSaveInstanceState(Bundle state) { state.putInt("tab",tab); super.onSaveInstanceState(state); }
    @Override protected void onDestroy() { load++; if(cancel!=null) cancel.set(true); jobs.shutdownNow(); super.onDestroy(); }
    private void render() {
        accent=Look.accent(this); root=col(); root.setBackgroundColor(Look.BG); root.setPadding(dp(20),dp(12),dp(20),dp(8));
        getWindow().setStatusBarColor(Look.BG); getWindow().setNavigationBarColor(Look.BG);
        if(Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,insets) -> { android.graphics.Insets p=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime()); v.setPadding(dp(20)+p.left,dp(12)+p.top,dp(20)+p.right,dp(8)+p.bottom); return insets; });
        }
        setContentView(root); root.requestApplyInsets();
        LinearLayout head=row(),titles=col(); TextView brand=text("VYPERIA",11,accent,true); brand.setLetterSpacing(.17f); titles.addView(brand); titles.addView(text("App Cloner",28,Look.INK,true));
        head.addView(titles,new LinearLayout.LayoutParams(0,-2,1)); head.addView(button(bgLang?"EN":"BG",false,() -> { bgLang=!bgLang; prefs.edit().putString("lang",bgLang?"bg":"en").apply(); render(); })); root.addView(head); gap(root,16);
        LinearLayout summary=col(); summary.setBackground(shape(Look.CARD)); summary.setPadding(dp(16),dp(15),dp(16),dp(15));
        summary.addView(text(Profile.inside(this)?t("Your work profile","Твоят работен профил"):t("Your apps. Your way.","Твоите приложения. По твой вкус."),21,Look.INK,true)); gap(summary,7);
        status=text(Profile.inside(this)?t("One copy per app in this profile.","Едно копие на приложение в този профил."):t("More copies, separate accounts, your own look.","Още копия, отделни акаунти и твой собствен стил."),14,Look.DIM,false); summary.addView(status); gap(summary,12);
        if(Profile.inside(this)) summary.addView(text(t("Open the personal App Cloner for multiple copies.","Отвори личния App Cloner за множество копия."),12,accent,false));
        else summary.addView(button(t("+ New clone","+ Ново копие"),true,() -> { tab=1; render(); }));
        root.addView(summary); gap(root,16); content=col(); root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        if(tab==2) settings(); else appList();
        LinearLayout nav=row(); nav.setPadding(0,dp(10),0,0); String[] labels={t("Clones","Копия"),t("Add apps","Добави"),t("Settings","Настройки")};
        for(int i=0;i<labels.length;i++) { final int page=i; Button b=button(labels[i],page==tab,() -> { if(working) return; tab=page; render(); }); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1); p.setMargins(i==0?0:dp(6),0,0,0); nav.addView(b,p); }
        root.addView(nav);
    }
    private void appList() {
        LinearLayout head=row(); head.addView(text(tab==0?t("Your clones","Твоите копия"):t("Choose an app","Избери приложение"),19,Look.INK,true),new LinearLayout.LayoutParams(0,-2,1)); head.addView(button(t("Refresh","Обнови"),false,this::reload)); content.addView(head); gap(content,10);
        search=new EditText(this); search.setTextColor(Look.INK); search.setHintTextColor(Look.DIM); search.setTextSize(15); search.setSingleLine(true); search.setHint(t("Search apps","Търси приложения")); search.setPadding(dp(14),0,dp(14),0); search.setBackground(shape(Look.CARD)); content.addView(search,new LinearLayout.LayoutParams(-1,dp(48))); gap(content,10);
        empty=text(t("Loading apps…","Зареждане…"),15,Look.DIM,false); empty.setPadding(dp(12),dp(25),dp(12),dp(25)); empty.setGravity(Gravity.CENTER); content.addView(empty);
        ListView list=new ListView(this); list.setDivider(new android.graphics.drawable.ColorDrawable(Look.BG)); list.setDividerHeight(dp(7)); list.setClipToPadding(false); list.setPadding(0,0,0,dp(6)); list.setAdapter(rows); content.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        list.setOnItemClickListener((p,v,pos,id) -> { try { if(tab==0) open(shown.get(pos)); else make(shown.get(pos)); } catch(Exception err) { error(err.getMessage()); } });
        list.setOnItemLongClickListener((p,v,pos,id) -> { try { if(tab==0) menu(shown.get(pos)); else make(shown.get(pos)); } catch(Exception err) { error(err.getMessage()); } return true; });
        search.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s,int a,int c,int f) { } public void afterTextChanged(Editable s) { } public void onTextChanged(CharSequence s,int a,int b,int c) { filter(); } });
        reload();
    }
    private void reload() {
        if(tab==2||jobs.isShutdown()||working) return;
        int page=tab,run=++load; loading=true; if(task!=null) task.cancel(true);
        task=jobs.submit(() -> {
            try {
                List<Apps.App> found=page==0?Apps.clones(this):Apps.available(this);
                runOnUiThread(() -> { if(isDestroyed()||run!=load||page!=tab) return; loading=false; all.clear(); all.addAll(found); filter(); if(page==0) status.setText(found.size()+ (found.size()==1?t(" clone · make it yours"," копие · направи го свое"):t(" clones · make them yours"," копия · направи ги свои"))); });
            } catch(Exception err) { runOnUiThread(() -> { if(isDestroyed()||run!=load) return; loading=false; empty.setText(err.getMessage()); empty.setVisibility(View.VISIBLE); }); }
        });
    }
    private void filter() {
        if(search==null||tab==2) return; String word=search.getText().toString().trim().toLowerCase(Locale.ROOT); shown.clear();
        for(Apps.App app:all) if(app.label.toLowerCase(Locale.ROOT).contains(word)||app.pkg.toLowerCase(Locale.ROOT).contains(word)) shown.add(app);
        rows.notifyDataSetChanged(); empty.setVisibility(shown.isEmpty()?View.VISIBLE:View.GONE);
        if(!loading) empty.setText(word.isEmpty()?t("No copies yet.\nPick an app under Add apps to get started.","Все още няма копия.\nИзбери приложение от Добави."):t("No matching apps.","Няма съвпадения."));
    }
    private void make(Apps.App src) {
        if(working) return;
        if(Profile.inside(this)||prefs.getBoolean("profileMode",false)) { nativeCopy(src); return; }
        Sandbox.check(this);
        LinearLayout form=col(); form.setPadding(dp(24),dp(8),dp(24),0); form.addView(text(t("How many fresh copies?","Колко нови копия?"),16,Look.INK,false));
        EditText qty=new EditText(this); qty.setText("1"); qty.setSelectAllOnFocus(true); qty.setSingleLine(true); qty.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); qty.setTextColor(Look.INK); form.addView(qty);
        form.addView(text(t("Each copy has its own app data. You can change its name and icon afterwards.","Всяко копие има свои данни. След това можеш да смениш името и иконата му."),13,Look.DIM,false));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(src.label).setView(form).setNegativeButton(t("Cancel","Отказ"),null).setPositiveButton(t("Create copies","Създай копия"),null).create(); dialog.show();
        dialog.getButton(-1).setOnClickListener(v -> { try { int count=Integer.parseInt(qty.getText().toString()); if(count<1) throw new NumberFormatException(); dialog.dismiss(); batch(src,count); } catch(NumberFormatException err) { qty.setError(t("Enter a positive number","Въведи положително число")); } });
    }
    private void batch(Apps.App src,int count) {
        working=true; cancel=new AtomicBoolean(); AtomicBoolean stop=cancel;
        ProgressDialog wait=new ProgressDialog(this); wait.setTitle(t("Creating copies","Създаване на копия")); wait.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL); wait.setMax(count); wait.setCancelable(true); wait.setOnCancelListener(d -> stop.set(true)); wait.setButton(-2,t("Stop after this copy","Спри след това копие"),(d,w) -> stop.set(true)); wait.show();
        jobs.submit(() -> {
            List<Apps.App> made=new ArrayList<>(); String problem=null;
            for(int i=0;i<count&&!stop.get()&&!Thread.currentThread().isInterrupted();i++) {
                try { made.add(Sandbox.create(this,src)); int progress=made.size(); runOnUiThread(() -> { if(!isDestroyed()) wait.setProgress(progress); }); }
                catch(Exception err) { problem=err.getMessage(); break; }
            }
            String failure=problem;
            runOnUiThread(() -> { working=false; if(isDestroyed()) return; wait.dismiss(); tab=0; render(); if(failure!=null) error(made.size()+t(" copies created.\n"," копия са създадени.\n")+failure); else if(made.size()==1) edit(made.get(0)); else toast(made.size()+t(" copies created"," копия са създадени")); });
        });
    }
    private void nativeCopy(Apps.App app) {
        if(!Profile.inside(this)&&Profile.other(this)==null) { setup(); return; }
        Intent intent=new Intent(Profile.ADD).addCategory(Intent.CATEGORY_DEFAULT).putExtra("pkg",app.pkg).putExtra("base",app.base).putExtra("splits",app.splits);
        if(Profile.owner(this)) intent.setComponent(new ComponentName(this,CloneActivity.class)); startActivity(intent);
    }
    private void setup() {
        new AlertDialog.Builder(this).setTitle(t("Work profile","Работен профил")).setMessage(t("Android will ask to create a separate work profile. This mode supports one extra copy per app. Use Sandbox in Settings for more copies.","Android ще поиска да създаде отделен работен профил. Този режим поддържа едно допълнително копие. Избери Пясъчник от Настройки за повече копия."))
            .setNegativeButton(t("Cancel","Отказ"),null).setPositiveButton(t("Continue","Продължи"),(d,w) -> { try { Profile.setup(this); } catch(Exception err) { error(err.getMessage()); } }).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data) { super.onActivityResult(request,result,data); if(request==10||request==30) { tab=0; render(); } }
    private void edit(Apps.App app) { startActivityForResult(new Intent(this,EditActivity.class).putExtra("key",app.key),30); }
    private void open(Apps.App app) {
        try {
            if(app.virt>=0) { Sandbox.open(this,app); return; }
            LauncherApps mgr=getSystemService(LauncherApps.class); List<LauncherActivityInfo> acts=mgr.getActivityList(app.pkg,app.user); if(acts.isEmpty()) throw new IllegalStateException(t("Turn on Work apps and refresh.","Включи работния профил и обнови.")); mgr.startMainActivity(acts.get(0).getComponentName(),app.user,null,null);
        } catch(RuntimeException err) { error(err.getMessage()); }
    }
    private void menu(Apps.App app) {
        String[] opts=app.virt>=0?new String[]{t("Open","Отвори"),t("Name & icon","Име и икона"),t("Add to home screen","Добави на началния екран"),t("Make another copy","Създай още едно копие"),t("Stop this copy","Спри това копие"),t("Reset its data","Изчисти данните му"),t("Delete this copy","Изтрий това копие")}:new String[]{t("Open","Отвори"),t("Name & icon","Име и икона"),t("Add to home screen","Добави на началния екран"),t("Android app settings","Настройки на приложението")};
        new AlertDialog.Builder(this).setTitle(app.label).setItems(opts,(d,w) -> {
            try {
                if(w==0) open(app); else if(w==1) edit(app); else if(w==2) Shortcuts.ask(this,app);
                else if(app.virt<0) { LauncherApps mgr=getSystemService(LauncherApps.class); List<LauncherActivityInfo> acts=mgr.getActivityList(app.pkg,app.user); if(!acts.isEmpty()) mgr.startAppDetailsActivity(acts.get(0).getComponentName(),app.user,null,null); }
                else if(w==3) { try { android.content.pm.ApplicationInfo info=getPackageManager().getApplicationInfo(app.pkg,0); Apps.App src=new Apps.App(); src.pkg=app.pkg; src.label=app.orig; src.orig=app.orig; src.base=info.sourceDir; src.splits=info.splitSourceDirs; batch(src,1); } catch(Exception err) { error(err.getMessage()); } }
                else if(w==4) { jobs.submit(() -> Sandbox.stop(this,app)); toast(t("Copy stopped","Копието е спряно")); }
                else confirm(app,w==6);
            } catch(Exception err) { error(err.getMessage()); }
        }).show();
    }
    private void confirm(Apps.App app,boolean remove) {
        new AlertDialog.Builder(this).setTitle((remove?t("Delete ","Изтриване на "):t("Reset ","Изчистване на "))+app.label+"?").setMessage(t("This removes this copy's saved data and login. Your other copies keep their data.","Това изтрива данните и акаунта само на това копие. Другите копия запазват данните си."))
            .setNegativeButton(t("Cancel","Отказ"),null).setPositiveButton(remove?t("Delete copy","Изтрий копието"):t("Reset data","Изчисти данните"),(d,w) -> jobs.submit(() -> { try { if(remove) Sandbox.remove(this,app); else Sandbox.reset(this,app); runOnUiThread(() -> { if(!isDestroyed()) reload(); }); } catch(Exception err) { runOnUiThread(() -> error(err.getMessage())); } })).show();
    }
    private void toggle(LinearLayout box,String label,String key,boolean fallback) {
        Switch sw=new Switch(this); sw.setText(label); sw.setTextColor(Look.INK); sw.setTextSize(16); sw.setPadding(0,dp(13),0,dp(13)); sw.setChecked(prefs.getBoolean(key,fallback)); sw.setOnCheckedChangeListener((v,on) -> prefs.edit().putBoolean(key,on).apply()); box.addView(sw);
    }
    private void settings() {
        ScrollView scroll=new ScrollView(this); LinearLayout box=col(); scroll.addView(box); content.addView(scroll,new LinearLayout.LayoutParams(-1,-1)); box.addView(text(t("Midnight purple","Среднощно лилаво"),21,Look.INK,true)); gap(box,8);
        LinearLayout colors=row(); for(int color:new int[]{Look.COLORS[0],Look.COLORS[1],Look.COLORS[2],Look.COLORS[3]}) { Button b=new Button(this); b.setContentDescription(t("Accent color","Цвят на акцента")); b.setBackgroundTintList(ColorStateList.valueOf(color)); b.setOnClickListener(v -> { prefs.edit().putInt("accent",color).apply(); render(); }); colors.addView(b,new LinearLayout.LayoutParams(0,dp(48),1)); } box.addView(colors); gap(box,10);
        toggle(box,t("Compact app rows","Компактни редове"),"compact",false); toggle(box,t("Newest copies first","Най-новите копия първи"),"newest",false); toggle(box,t("Badges on new copies","Значки на новите копия"),"badges",true); toggle(box,t("Show system apps","Показвай системни приложения"),"system",false); gap(box,8);
        boolean work=prefs.getBoolean("profileMode",false);
        box.addView(button(t("New copies: ","Нови копия: ")+(work?t("Work profile","Работен профил"):t("Sandbox","Пясъчник")),false,() -> new AlertDialog.Builder(this).setTitle(t("Choose how to clone","Избери как да клонираш")).setSingleChoiceItems(new String[]{t("Sandbox · multiple copies","Пясъчник · множество копия"),t("Work profile · one extra copy","Работен профил · едно допълнително копие")},work?1:0,(d,w) -> { prefs.edit().putBoolean("profileMode",w==1).apply(); d.dismiss(); render(); }).setNegativeButton(t("Cancel","Отказ"),null).show())); gap(box,8);
        if(!Profile.inside(this)) box.addView(button(Profile.other(this)==null?t("Set up work profile","Настрой работен профил"):t("Open work profile","Отвори работния профил"),false,() -> { if(Profile.other(this)==null) setup(); else Profile.open(this); })); gap(box,8);
        box.addView(button(t("App permissions","Разрешения на приложението"),false,() -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))))); gap(box,8);
        box.addView(button(t("How it works","Как работи"),false,() -> new AlertDialog.Builder(this).setTitle("App Cloner").setMessage(t("Choose an app and enter how many copies you want. Sandbox has no fixed clone-count limit; available storage and memory still matter.\n\nHold a copy or use its menu to change its name, icon, badge and note. Favorites stay at the top. Add each copy to your home screen with its own look.\n\nSome apps do not work inside a sandbox, especially apps that require device integrity checks. The work profile remains available for one extra native copy.\n\nResetting or deleting a copy removes its saved data. Uninstalling App Cloner removes its sandbox copies.","Избери приложение и въведи колко копия искаш. Пясъчникът няма зададен лимит за броя копия; свободното място и паметта все пак имат значение.\n\nЗадръж копие или отвори менюто му, за да смениш името, иконата, значката и бележката. Любимите са най-отгоре.\n\nНякои приложения не работят в пясъчник. Работният профил остава наличен за едно допълнително копие.\n\nИзчистването или изтриването на копие премахва данните му. Деинсталирането на App Cloner премахва копията в пясъчника.")).setPositiveButton("OK",null).show()));
        gap(box,16); box.addView(text("Vyperia App Cloner 2.0.0",13,Look.DIM,false)); box.addView(text(t("Names and icons apply to your clone cards and shortcuts.","Имената и иконите се показват при копията и преките пътища."),12,Look.DIM,false));
    }
    private void error(String value) { if(!isDestroyed()&&!isFinishing()) new AlertDialog.Builder(this).setTitle("App Cloner").setMessage(value).setPositiveButton("OK",null).show(); }
    private void toast(String value) { Toast.makeText(this,value,Toast.LENGTH_LONG).show(); }
    private class Rows extends BaseAdapter {
        public int getCount() { return shown.size(); } public Object getItem(int p) { return shown.get(p); } public long getItemId(int p) { return p; }
        public View getView(int pos,View old,ViewGroup parent) {
            LinearLayout wrap;
            if(old==null) {
                wrap=row(); wrap.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS); wrap.setBackground(shape(Look.CARD)); wrap.setPadding(dp(12),dp(prefs.getBoolean("compact",false)?8:14),dp(10),dp(prefs.getBoolean("compact",false)?8:14));
                ImageView icon=new ImageView(MainActivity.this); icon.setScaleType(ImageView.ScaleType.FIT_CENTER); wrap.addView(icon,new LinearLayout.LayoutParams(dp(46),dp(46)));
                LinearLayout labels=col(); labels.setPadding(dp(12),0,dp(8),0); TextView title=text("",16,Look.INK,true); title.setSingleLine(true); title.setEllipsize(android.text.TextUtils.TruncateAt.END); labels.addView(title); TextView note=text("",11,Look.DIM,false); note.setSingleLine(true); note.setEllipsize(android.text.TextUtils.TruncateAt.END); labels.addView(note); wrap.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
                Button more=button("⋮",false,() -> {}); more.setMinWidth(dp(46)); more.setMinimumWidth(dp(46)); wrap.addView(more,new LinearLayout.LayoutParams(dp(46),dp(46)));
            } else wrap=(LinearLayout)old;
            Apps.App app=shown.get(pos); ((ImageView)wrap.getChildAt(0)).setImageDrawable(app.icon); LinearLayout labels=(LinearLayout)wrap.getChildAt(1);
            ((TextView)labels.getChildAt(0)).setText((app.fav?"★ ":"")+app.label);
            String note=tab==1?app.pkg:Look.prefs(MainActivity.this).getString("note:"+app.key,"");
            if(note.isEmpty()) note=app.virt>=0?t("Sandbox copy ","Копие ")+app.num:t("Work profile","Работен профил"); ((TextView)labels.getChildAt(1)).setText(note);
            Button more=(Button)wrap.getChildAt(2); more.setText(tab==0?"⋮":"+"); more.setContentDescription(tab==0?"Options for "+app.label:"Clone "+app.label); more.setOnClickListener(v -> { try { if(tab==0) menu(app); else make(app); } catch(Exception err) { error(err.getMessage()); } }); return wrap;
        }
    }
}
