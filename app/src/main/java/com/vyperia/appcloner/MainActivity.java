package com.vyperia.appcloner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

public class MainActivity extends Activity {
    private final int bg = Color.rgb(17,21,18), card = Color.rgb(28,34,29), ink = Color.rgb(240,245,237), dim = Color.rgb(158,174,157), lime = Color.rgb(190,237,112);
    private final ExecutorService jobs = Executors.newSingleThreadExecutor();
    private final List<Apps.App> all = new ArrayList<>(), shown = new ArrayList<>();
    private final Rows rows = new Rows();
    private LinearLayout root, content;
    private EditText search;
    private TextView status, empty;
    private ListView list;
    private SharedPreferences prefs;
    private int tab, load;
    private boolean loading, bgLang;
    private boolean wasReady;
    private java.util.concurrent.Future<?> task;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("cloner", 0);
        bgLang = prefs.getString("lang", Locale.getDefault().getLanguage()).equals("bg");
        if (state != null) tab = state.getInt("tab", 0);
        try { if (Profile.owner(this)) Profile.configure(this); else Profile.refresh(this); }
        catch (RuntimeException err) { toast(err.getMessage()); }
        render();
    }
    @Override protected void onResume() {
        super.onResume();
        boolean ready = Profile.inside(this) || Profile.other(this) != null;
        if (content != null && ready != wasReady) render();
        else if (content != null && tab != 2 && !loading) reload();
    }
    @Override protected void onSaveInstanceState(Bundle state) { state.putInt("tab", tab); super.onSaveInstanceState(state); }
    @Override protected void onDestroy() { load++; jobs.shutdownNow(); super.onDestroy(); }
    private String t(String en, String bg) { return bgLang ? bg : en; }
    private int dp(float num) { return Math.round(num * getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable draw = new GradientDrawable();
        draw.setColor(color); draw.setCornerRadius(dp(8));
        if (stroke != 0) draw.setStroke(dp(1), stroke);
        return draw;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setFontFeatureSettings("kern");
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }
    private Button button(String label, boolean primary, Runnable action) {
        Button btn = new Button(this);
        btn.setText(label); btn.setTextSize(14); btn.setAllCaps(false);
        btn.setMinHeight(dp(46)); btn.setMinimumHeight(dp(46));
        btn.setTextColor(primary ? bg : ink);
        btn.setBackgroundTintList(ColorStateList.valueOf(primary ? lime : Color.rgb(46,57,46)));
        btn.setPadding(dp(14), 0, dp(14), 0);
        btn.setOnClickListener(v -> { v.animate().scaleX(.97f).scaleY(.97f).setDuration(70).withEndAction(() -> v.animate().scaleX(1).scaleY(1).setDuration(110)); try { action.run(); } catch (RuntimeException err) { error(err.getMessage()); } });
        return btn;
    }
    private LinearLayout col() { LinearLayout view = new LinearLayout(this); view.setOrientation(LinearLayout.VERTICAL); return view; }
    private LinearLayout row() { LinearLayout view = new LinearLayout(this); view.setGravity(Gravity.CENTER_VERTICAL); return view; }
    private void gap(LinearLayout view, int size) { view.addView(new View(this), new LinearLayout.LayoutParams(1, dp(size))); }
    private void render() {
        root = col(); root.setBackgroundColor(bg);
        root.setPadding(dp(20),0,dp(20),0);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets pads = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(dp(20) + pads.left, dp(12) + pads.top, dp(20) + pads.right, dp(8) + pads.bottom);
            } else v.setPadding(dp(20), dp(12), dp(20), dp(8));
            return insets;
        });
        setContentView(root); root.requestApplyInsets();
        LinearLayout head = row();
        LinearLayout titles = col();
        TextView brand = text("VYPERIA", 11, lime, true); brand.setLetterSpacing(.17f); titles.addView(brand);
        titles.addView(text(t("App Cloner", "Клониране на приложения"), 27, ink, true));
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(button(bgLang ? "EN" : "BG", false, () -> { bgLang = !bgLang; prefs.edit().putString("lang", bgLang ? "bg" : "en").apply(); render(); }));
        root.addView(head); gap(root,14);
        LinearLayout summary = col(); summary.setPadding(dp(16),dp(15),dp(16),dp(15)); summary.setBackground(shape(card,Color.rgb(54,69,50)));
        boolean ready = Profile.inside(this) || Profile.other(this) != null;
        wasReady = ready;
        summary.addView(text(ready ? t("Your clone space", "Твоето място за копия") : t("Two accounts. One phone.", "Два акаунта. Един телефон."), 20, ink, true));
        gap(summary,6);
        status = text(ready ? t("Separate apps, logins and data.", "Отделни приложения, акаунти и данни.") : t("Make a fresh copy of an app and sign in with another account.", "Създай ново копие на приложение и влез с друг акаунт."),14,dim,false);
        summary.addView(status); gap(summary,10);
        if (!ready) summary.addView(button(t("Set up clone space", "Създай място за копия"),true,this::setup));
        else if (!Profile.inside(this)) summary.addView(button(t("Open clone space", "Отвори копията"),false,() -> Profile.open(this)));
        else summary.addView(text(t("You are inside the clone space", "Намираш се при копията"),12,lime,true));
        root.addView(summary); gap(root,14);
        content = col(); root.addView(content, new LinearLayout.LayoutParams(-1,0,1));
        if (tab == 2) settings(); else appList();
        LinearLayout nav = row(); nav.setPadding(0,dp(10),0,0);
        String[] tabs = {t("Clones", "Копия"),t("Add apps", "Добави"),t("Settings", "Настройки")};
        for (int i=0;i<tabs.length;i++) {
            final int pick = i;
            Button btn = button(tabs[i], tab == i, () -> { tab = pick; all.clear(); shown.clear(); render(); });
            LinearLayout.LayoutParams opts = new LinearLayout.LayoutParams(0,dp(50),1); opts.setMargins(i == 0 ? 0 : dp(5),0,0,0);
            nav.addView(btn,opts);
        }
        root.addView(nav);
    }
    private void appList() {
        LinearLayout line = row();
        line.addView(text(tab == 0 ? t("Your clones", "Твоите копия") : t("Choose an app", "Избери приложение"),19,ink,true),new LinearLayout.LayoutParams(0,-2,1));
        Button refresh = button(t("Refresh", "Обнови"),false,this::reload); line.addView(refresh);
        content.addView(line); gap(content,8);
        search = new EditText(this); search.setSingleLine(true); search.setTextColor(ink); search.setTextSize(15);
        search.setHint(t("Search apps or package names", "Търси приложения или пакети")); search.setHintTextColor(dim);
        search.setPadding(dp(14),0,dp(14),0); search.setBackground(shape(card,0));
        content.addView(search,new LinearLayout.LayoutParams(-1,dp(48))); gap(content,8);
        empty = text(t("Loading apps…", "Зареждане…"),15,dim,false); empty.setGravity(Gravity.CENTER); empty.setPadding(dp(12),dp(24),dp(12),dp(24));
        content.addView(empty);
        list = new ListView(this); list.setDividerHeight(0); list.setDivider(null); list.setClipToPadding(false); list.setPadding(0,0,0,dp(6)); list.setAdapter(rows);
        content.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        list.setOnItemClickListener((p,v,pos,id) -> { Apps.App app = shown.get(pos); if (tab == 0) menu(app); else cloneApp(app); });
        list.setOnItemLongClickListener((p,v,pos,id) -> { if (tab == 0) menu(shown.get(pos)); else cloneApp(shown.get(pos)); return true; });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int a,int c,int f) { }
            @Override public void onTextChanged(CharSequence s,int a,int b,int c) { filter(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        reload();
    }
    private void reload() {
        if (tab == 2 || jobs.isShutdown()) return;
        int run = ++load, page = tab;
        loading = true; if (empty != null) { empty.setVisibility(View.VISIBLE); empty.setText(t("Loading apps…", "Зареждане…")); }
        if (task != null) task.cancel(true);
        task = jobs.submit(() -> {
            try {
                List<Apps.App> found = page == 0 ? Apps.clones(this) : Apps.available(this);
                runOnUiThread(() -> {
                    if (isDestroyed() || run != load || page != tab) return;
                    loading = false; all.clear(); all.addAll(found); filter();
                    if (page == 0 && (Profile.inside(this) || Profile.other(this) != null)) status.setText(found.size() + (found.size() == 1 ? t(" clone · separate logins and data", " копие · отделни акаунти и данни") : t(" clones · separate logins and data", " копия · отделни акаунти и данни")));
                });
            } catch (RuntimeException err) {
                runOnUiThread(() -> { if (!isDestroyed() && run == load) { loading = false; all.clear(); shown.clear(); rows.notifyDataSetChanged(); empty.setText(t("Could not load apps. Turn on Work apps and tap Refresh.\n", "Включи работния профил и натисни Обнови.\n") + err.getMessage()); empty.setVisibility(View.VISIBLE); } });
            }
        });
    }
    private void filter() {
        if (search == null || tab == 2) return;
        String word = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (Apps.App app : all) if (app.label.toLowerCase(Locale.ROOT).contains(word) || app.pkg.toLowerCase(Locale.ROOT).contains(word)) shown.add(app);
        rows.notifyDataSetChanged();
        empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        if (!loading) empty.setText(!word.isEmpty() ? t("No apps match your search.", "Няма съвпадения.") : tab == 0 ? t("No clones yet.\nTap Add apps to make your first copy.", "Все още няма копия.\nНатисни Добави, за да създадеш първото.") : t("No apps found.\nOpen the personal copy of App Cloner to choose an installed app.", "Няма намерени приложения.\nОтвори личното копие на App Cloner и избери приложение."));
    }
    private void setup() {
        new AlertDialog.Builder(this).setTitle(t("Set up a separate space", "Създаване на отделно място"))
            .setMessage(t("Android will create a work profile managed by App Cloner. It holds the new app copies and their data. You approve setup on the next Android screen.\n\nThis gives you one extra copy of each app. An existing work profile cannot be replaced here.", "Android ще създаде работен профил, управляван от App Cloner. Той съдържа копията и техните данни. Потвърди на следващия екран.\n\nПолучаваш едно допълнително копие на приложение. Съществуващ работен профил няма да бъде заменен."))
            .setPositiveButton(t("Continue", "Продължи"),(d,w) -> { try { Profile.setup(this); } catch (RuntimeException err) { error(err.getMessage()); } }).setNegativeButton(t("Cancel", "Отказ"),null).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if (request == 10) { render(); if (result != RESULT_OK && Profile.other(this) == null) toast(t("Setup was not completed.", "Настройката не е завършена.")); }
    }
    private void cloneApp(Apps.App app) {
        if (!Profile.inside(this) && Profile.other(this) == null) { setup(); return; }
        Intent intent = new Intent(Profile.ADD).addCategory(Intent.CATEGORY_DEFAULT).putExtra("pkg",app.pkg).putExtra("base",app.base).putExtra("splits",app.splits);
        if (Profile.owner(this)) intent.setComponent(new ComponentName(this,CloneActivity.class));
        try { startActivity(intent); }
        catch (RuntimeException err) { error(t("Could not reach the clone space. Turn on Work apps, or use Open clone space and choose the app there.\n", "Копията са недостъпни. Включи работния профил или отвори копията и избери приложението там.\n") + err.getMessage()); }
    }
    private void menu(Apps.App app) {
        String[] opts = Profile.owner(this) ? new String[]{t("Open clone", "Отвори копието"),t("Add to home screen", "Добави на началния екран"),t("App settings", "Настройки на приложението"),t("Reset clone data", "Изчисти данните на копието"),t("Uninstall clone", "Премахни копието")} : new String[]{t("Open clone", "Отвори копието"),t("Add to home screen", "Добави на началния екран"),t("App settings", "Настройки на приложението")};
        new AlertDialog.Builder(this).setTitle(app.label).setItems(opts,(d,w) -> {
            try {
                LauncherApps mgr = getSystemService(LauncherApps.class);
                List<LauncherActivityInfo> acts = mgr.getActivityList(app.pkg,app.user);
                if (acts.isEmpty()) throw new IllegalStateException(t("This clone is unavailable. Turn on Work apps and refresh.", "Копието е недостъпно. Включи работния профил и обнови."));
                if (w == 0) mgr.startMainActivity(acts.get(0).getComponentName(),app.user,null,null);
                if (w == 1) Shortcuts.ask(this,app);
                if (w == 2) mgr.startAppDetailsActivity(acts.get(0).getComponentName(),app.user,null,null);
                if (w == 3) reset(app);
                if (w == 4) startActivity(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+app.pkg)));
            } catch (RuntimeException err) { error(err.getMessage()); }
        }).show();
    }
    private void reset(Apps.App app) {
        new AlertDialog.Builder(this).setTitle(t("Reset ","Изчистване на ")+app.label+"?")
            .setMessage(t("This deletes the clone's login, settings and saved data. Your original app keeps its data.", "Това изтрива акаунта, настройките и данните на копието. Оригиналното приложение запазва данните си."))
            .setNegativeButton(t("Cancel", "Отказ"),null).setPositiveButton(t("Reset clone", "Изчисти копието"),(d,w) -> {
                try { Profile.dpm(this).clearApplicationUserData(Profile.admin(this),app.pkg,getMainExecutor(),(pkg,ok) -> toast(ok ? t("Clone data cleared", "Данните на копието са изчистени") : t("Could not clear this app's data", "Данните не могат да се изчистят"))); }
                catch (RuntimeException err) { error(err.getMessage()); }
            }).show();
    }
    private void settings() {
        ScrollView scroll = new ScrollView(this); LinearLayout box = col(); scroll.addView(box); content.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
        box.addView(text(t("Make yourself at home", "Направи го по твой вкус"),20,ink,true)); gap(box,12);
        Switch system = new Switch(this); system.setText(t("Show system apps", "Показвай системни приложения")); system.setTextColor(ink); system.setTextSize(16); system.setPadding(dp(12),dp(12),dp(12),dp(12)); system.setChecked(prefs.getBoolean("system",false));
        system.setOnCheckedChangeListener((v,on) -> prefs.edit().putBoolean("system",on).apply()); box.addView(system); gap(box,12);
        box.addView(button(t("How cloning works", "Как работи клонирането"),false,() -> new AlertDialog.Builder(this).setTitle(t("A second copy of your apps", "Второ копие на приложенията"))
            .setMessage(t("1. Set up the clone space.\n2. Choose an app under Add apps.\n3. Open the clone and sign in with another account.\n4. Tap a clone to add it to your home screen.\n\nAndroid normally allows one extra copy per app in this work profile. Apps keep their original signatures, but some services may still restrict second accounts or detect the same phone.\n\nApp updates are shared between copies; app data and logins stay separate. To pause all clones, turn off Work apps in your phone's quick settings.\n\nTo remove the whole space, use Android's Work profile settings. That deletes all clone data.","1. Създай мястото за копия.\n2. Избери приложение от Добави.\n3. Отвори копието и влез с друг акаунт.\n4. Натисни копие, за да го добавиш на началния екран.\n\nAndroid обикновено позволява едно допълнително копие на приложение. Някои услуги могат да ограничават втори акаунт или да разпознават същия телефон.\n\nАктуализациите на приложенията се споделят, но данните и акаунтите са отделни. Спри копията от Работен профил в бързите настройки.\n\nПремахването на работния профил от настройките на Android изтрива данните на всички копия."))
            .setPositiveButton("OK",null).show()));
        gap(box,8); box.addView(button(t("Android account settings", "Настройки на акаунтите в Android"),false,() -> startActivity(new Intent(Settings.ACTION_SYNC_SETTINGS))));
        if (!Profile.inside(this) && Profile.other(this) != null) { gap(box,8); box.addView(button(t("Manage inside clone space", "Управлявай копията"),false,() -> Profile.open(this))); }
        gap(box,18); TextView about = text(t("Vyperia App Cloner 1.0.0\nNo ads. No sign-up. Works without root.", "Vyperia App Cloner 1.0.0\nБез реклами и регистрация. Не изисква root."),13,dim,false); box.addView(about);
    }
    private void error(String value) { new AlertDialog.Builder(this).setTitle(t("App Cloner", "Клониране на приложения")).setMessage(value).setPositiveButton("OK",null).show(); }
    private void toast(String value) { Toast.makeText(this,value,Toast.LENGTH_LONG).show(); }
    private class Rows extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int pos) { return shown.get(pos); }
        @Override public long getItemId(int pos) { return pos; }
        @Override public View getView(int pos,View old,ViewGroup parent) {
            LinearLayout wrap;
            if (old == null) {
                wrap = row(); wrap.setPadding(dp(10),dp(11),dp(10),dp(11));
                ImageView icon = new ImageView(MainActivity.this); icon.setScaleType(ImageView.ScaleType.FIT_CENTER); wrap.addView(icon,new LinearLayout.LayoutParams(dp(46),dp(46)));
                LinearLayout labels = col(); labels.setPadding(dp(12),0,dp(8),0); labels.addView(text("",16,ink,true)); TextView pkg = text("",11,dim,false); pkg.setSingleLine(true); pkg.setEllipsize(android.text.TextUtils.TruncateAt.END); labels.addView(pkg);
                wrap.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
                TextView tag = text("",12,lime,true); tag.setGravity(Gravity.CENTER); tag.setPadding(dp(8),dp(8),dp(8),dp(8)); tag.setBackground(shape(card,0)); wrap.addView(tag);
            } else wrap = (LinearLayout)old;
            Apps.App app = shown.get(pos);
            ((ImageView)wrap.getChildAt(0)).setImageDrawable(app.icon);
            LinearLayout labels = (LinearLayout)wrap.getChildAt(1);
            ((TextView)labels.getChildAt(0)).setText(app.label); ((TextView)labels.getChildAt(1)).setText(app.pkg);
            ((TextView)wrap.getChildAt(2)).setText(tab == 0 ? t("Open", "Отвори") : app.cloned ? t("Added", "Добавено") : t("+ Clone", "+ Копие"));
            return wrap;
        }
    }
}
