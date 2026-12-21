package com.vyperia.appcloner;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.UserManager;
import java.io.File;
import java.io.FileOutputStream;
import java.security.MessageDigest;

final class Look {
    static final int BG=Color.rgb(13,9,24), CARD=Color.rgb(27,19,43), INK=Color.rgb(244,237,255), DIM=Color.rgb(172,157,196), PURPLE=Color.rgb(180,154,255);
    static final int[] COLORS={0xFFB49AFF,0xFF9064EE,0xFFD19AFF,0xFFED9ED0,0xFF98B5FF,0xFF88C7DC,0xFFE4AF83,0xFFBCB4D3};
    static SharedPreferences prefs(Context ctx) { return ctx.getSharedPreferences("looks",0); }
    static String key(Context ctx, Apps.App app) { return (app.virt >= 0 ? "v"+app.virt : "w"+ctx.getSystemService(UserManager.class).getSerialNumberForUser(app.user)) + ":"+app.pkg; }
    static String base(Apps.App app) { return app.virt >= 0 ? app.orig+" "+app.num : app.orig; }
    static int accent(Context ctx) { return ctx.getSharedPreferences("cloner",0).getInt("accent",PURPLE); }
    static File file(Context ctx,String key) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.getBytes("UTF-8"));
            StringBuilder name = new StringBuilder();
            for (byte b : hash) name.append(String.format(java.util.Locale.ROOT,"%02x",b & 255));
            return new File(new File(ctx.getFilesDir(),"icons"),name+".png");
        } catch (Exception err) { throw new IllegalStateException(err); }
    }
    static Bitmap read(Context ctx,Uri uri) throws Exception {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.getContentResolver(),uri),(dec,info,src) -> {
            dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            float scale=Math.min(1f,512f/Math.max(w,h));
            dec.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
        });
    }
    static void save(Context ctx,String key,Bitmap bmp) throws Exception {
        File dest=file(ctx,key); dest.getParentFile().mkdirs();
        File temp=new File(dest.getParentFile(),dest.getName()+".tmp");
        try (FileOutputStream out=new FileOutputStream(temp)) { if (!bmp.compress(Bitmap.CompressFormat.PNG,100,out)) throw new java.io.IOException("The picture could not be saved."); }
        java.nio.file.Files.move(temp.toPath(),dest.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
    static void apply(Context ctx,Apps.App app) {
        if (app.orig == null) app.orig=app.label;
        if (app.raw == null) app.raw=app.icon;
        app.key=key(ctx,app);
        SharedPreferences p=prefs(ctx);
        app.label=p.getString("name:"+app.key,base(app));
        app.color=p.getInt("color:"+app.key,accent(ctx));
        app.style=p.getInt("style:"+app.key,0);
        app.badge=p.getBoolean("badge:"+app.key,ctx.getSharedPreferences("cloner",0).getBoolean("badges",true));
        app.fav=p.getBoolean("fav:"+app.key,false);
        app.icon=new BitmapDrawable(ctx.getResources(),draw(ctx,app,144));
    }
    static Bitmap draw(Context ctx,Apps.App app,int size) {
        Bitmap image=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(image); Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        if (app.style == 1) {
            pen.setColor(app.color); c.drawRoundRect(0,0,size,size,size*.15f,size*.15f,pen);
            pen.setColor(BG); pen.setTypeface(Typeface.DEFAULT_BOLD); pen.setTextAlign(Paint.Align.CENTER); pen.setTextSize(size*.52f);
            String letter=app.label.isEmpty()?"?":new String(Character.toChars(app.label.codePointAt(0)));
            c.drawText(letter,size*.5f,size*.68f,pen);
        } else {
            Bitmap pic=app.style == 2 ? BitmapFactory.decodeFile(file(ctx,app.key).getPath()):null;
            if (pic != null) {
                float scale=Math.min((float)size/pic.getWidth(),(float)size/pic.getHeight());
                float w=pic.getWidth()*scale,h=pic.getHeight()*scale;
                c.drawBitmap(pic,null,new android.graphics.RectF((size-w)/2,(size-h)/2,(size+w)/2,(size+h)/2),pen);
            } else if (app.raw != null) { app.raw.setBounds(0,0,size,size); app.raw.draw(c); }
        }
        if (app.badge) {
            pen.setColor(app.color); c.drawRoundRect(size*.59f,size*.59f,size*.99f,size*.99f,size*.08f,size*.08f,pen);
            pen.setColor(BG); pen.setTypeface(Typeface.DEFAULT_BOLD); pen.setTextAlign(Paint.Align.CENTER); pen.setTextSize(size*.26f);
            String badge=app.virt >= 0 ? String.valueOf(app.num):"W";
            if (badge.length()>3) { pen.setTextSize(size*.18f); }
            c.drawText(badge,size*.79f,size*.89f,pen);
        }
        return image;
    }
    static Apps.App find(Context ctx,String key) {
        for (Apps.App app : Apps.clones(ctx)) if (app.key.equals(key)) return app;
        throw new IllegalArgumentException("This clone was not found.");
    }
}
