package com.vyperia.appcloner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditActivity extends Activity {
    private Apps.App app;
    private EditText name,notes;
    private ImageView preview;
    private Bitmap picture;
    private java.io.File pending;
    private boolean busy;
    private final ExecutorService jobs=Executors.newSingleThreadExecutor();
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private TextView text(String value,int size) { TextView v=new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(Look.INK); return v; }
    private Button button(String value,Runnable task) {
        Button b=new Button(this); b.setText(value); b.setAllCaps(false); b.setTextColor(Look.BG); b.setBackgroundTintList(ColorStateList.valueOf(Look.accent(this))); b.setOnClickListener(v -> task.run()); return b;
    }
    private void space(LinearLayout box) { android.view.View v=new android.view.View(this); box.addView(v,new LinearLayout.LayoutParams(1,dp(14))); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try { app=Look.find(this,getIntent().getStringExtra("key")); }
        catch (RuntimeException err) { finish(); return; }
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Look.BG);
        getWindow().setStatusBarColor(Look.BG); getWindow().setNavigationBarColor(Look.BG);
        if (android.os.Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,insets) -> { android.graphics.Insets pad=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime()); v.setPadding(dp(20)+pad.left,dp(12)+pad.top,dp(20)+pad.right,dp(12)+pad.bottom); return insets; });
        } else root.setPadding(dp(20),dp(16),dp(20),dp(16));
        setContentView(root);
        LinearLayout head=new LinearLayout(this); head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=text("Make it yours",25); title.setTypeface(Typeface.DEFAULT_BOLD); head.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        head.addView(button("Save",this::save)); root.addView(head);
        ScrollView scroll=new ScrollView(this); LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); scroll.addView(box); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        preview=new ImageView(this); preview.setScaleType(ImageView.ScaleType.FIT_CENTER); LinearLayout.LayoutParams icon=new LinearLayout.LayoutParams(dp(100),dp(100)); icon.gravity=Gravity.CENTER; icon.setMargins(0,dp(22),0,dp(22)); box.addView(preview,icon);
        box.addView(text("Clone name",14)); name=new EditText(this); name.setTextColor(Look.INK); name.setSingleLine(true); name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)}); name.setText(app.label); box.addView(name);
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int a,int c,int f) { }
            @Override public void onTextChanged(CharSequence s,int a,int b,int c) { app.label=s.toString(); draw(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        space(box); box.addView(text("Icon",17));
        LinearLayout choices=new LinearLayout(this);
        choices.addView(button("Original",() -> { app.style=0; picture=null; draw(); }),new LinearLayout.LayoutParams(0,dp(52),1));
        choices.addView(button("Letter",() -> { app.style=1; picture=null; draw(); }),new LinearLayout.LayoutParams(0,dp(52),1));
        choices.addView(button("Photo…",() -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),20)),new LinearLayout.LayoutParams(0,dp(52),1));
        box.addView(choices); space(box); box.addView(text("Badge and tile color",17));
        for (int row=0;row<2;row++) {
            LinearLayout palette=new LinearLayout(this);
            for(int col=0;col<4;col++) {
                int color=Look.COLORS[row*4+col]; Button pick=new Button(this); pick.setContentDescription("Color "+(row*4+col+1)); pick.setBackgroundTintList(ColorStateList.valueOf(color));
                pick.setOnClickListener(v -> { app.color=color; draw(); }); palette.addView(pick,new LinearLayout.LayoutParams(0,dp(52),1));
            }
            box.addView(palette);
        }
        space(box);
        Switch badge=new Switch(this); badge.setText("Show clone badge"); badge.setTextColor(Look.INK); badge.setTextSize(16); badge.setPadding(0,dp(12),0,dp(12)); badge.setChecked(app.badge); badge.setOnCheckedChangeListener((v,on) -> { app.badge=on; draw(); }); box.addView(badge);
        Switch fav=new Switch(this); fav.setText("Favorite · keep at the top"); fav.setTextColor(Look.INK); fav.setTextSize(16); fav.setPadding(0,dp(12),0,dp(12)); fav.setChecked(app.fav); fav.setOnCheckedChangeListener((v,on) -> app.fav=on); box.addView(fav);
        space(box); box.addView(text("Note",14)); notes=new EditText(this); notes.setTextColor(Look.INK); notes.setHintTextColor(Look.DIM); notes.setHint("Optional reminder for this copy"); notes.setText(Look.prefs(this).getString("note:"+app.key,"")); notes.setMaxLines(4); box.addView(notes);
        space(box); TextView hint=text("Your name and icon appear in App Cloner and on its home screen shortcut.",13); hint.setTextColor(Look.DIM); box.addView(hint);
        if(state!=null) { name.setText(state.getString("name",app.label)); notes.setText(state.getString("note","")); app.style=state.getInt("style",app.style); app.color=state.getInt("color",app.color); app.badge=state.getBoolean("badge",app.badge); app.fav=state.getBoolean("fav",app.fav); String saved=state.getString("picture"); if(saved!=null) { pending=new java.io.File(getCacheDir(),saved); picture=android.graphics.BitmapFactory.decodeFile(pending.getPath()); } }
        draw();
    }
    private void draw() {
        if(preview==null) return;
        if(picture!=null&&app.style==2) preview.setImageBitmap(picture); else preview.setImageBitmap(Look.draw(this,app,256));
    }
    @Override protected void onActivityResult(int req,int result,Intent data) {
        super.onActivityResult(req,result,data);
        if(req!=20||result!=RESULT_OK||data==null||data.getData()==null) return;
        Uri uri=data.getData();
        jobs.execute(() -> {
            try {
                Bitmap bmp=Look.read(this,uri); java.io.File file=new java.io.File(getCacheDir(),"edit-"+Look.file(this,app.key).getName());
                try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)) { bmp.compress(Bitmap.CompressFormat.PNG,100,out); }
                runOnUiThread(() -> { if(isDestroyed()) return; pending=file; picture=bmp; app.style=2; draw(); });
            }
            catch(Exception err) { runOnUiThread(() -> error("This picture could not be loaded.")); }
        });
    }
    private void save() {
        if(busy) return;
        String label=name.getText().toString().trim();
        if(label.isEmpty()) { name.setError("Choose a name"); return; }
        app.label=label; String note=notes.getText().toString(); busy=true;
        jobs.execute(() -> {
            try {
                if(picture!=null&&app.style==2) Look.save(this,app.key,picture);
                boolean ok=Look.prefs(this).edit().putString("name:"+app.key,app.label).putInt("style:"+app.key,app.style).putInt("color:"+app.key,app.color).putBoolean("badge:"+app.key,app.badge).putBoolean("fav:"+app.key,app.fav).putString("note:"+app.key,note).commit();
                if(!ok) throw new IllegalStateException("The changes could not be saved.");
                Look.apply(this,app); Shortcuts.refresh(this,app);
                runOnUiThread(() -> { busy=false; setResult(RESULT_OK); finish(); });
            } catch(Exception err) { runOnUiThread(() -> { busy=false; error(err.getMessage()); }); }
        });
    }
    private void error(String value) { if(!isFinishing()&&!isDestroyed()) new AlertDialog.Builder(this).setTitle("App Cloner").setMessage(value).setPositiveButton("OK",null).show(); }
    @Override protected void onSaveInstanceState(Bundle state) {
        if(app!=null) { state.putString("name",name.getText().toString()); state.putString("note",notes.getText().toString()); state.putInt("style",app.style); state.putInt("color",app.color); state.putBoolean("badge",app.badge); state.putBoolean("fav",app.fav); if(pending!=null) state.putString("picture",pending.getName()); }
        super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy() { if(isFinishing()&&pending!=null) pending.delete(); jobs.shutdown(); super.onDestroy(); }
}
