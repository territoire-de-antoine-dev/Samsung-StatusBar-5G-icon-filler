package com.demo.boldneticons;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Upright, monochrome vector artwork in logical dp; no opaque background or decoration. */
final class FreeGlyph extends Drawable {
    private static final Typeface FACE=Typeface.create("sans-serif",Typeface.BOLD);
    private final String key;
    private final float density, width, height;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    private int alpha=255;
    private ColorFilter filter;
    static Drawable create(Resources r,String name){
        return FreePack.owns(name)?new FreeGlyph(r.getDisplayMetrics().density,FreePack.key(name)):null;
    }
    private FreeGlyph(float density,String key){
        this.density=density;this.key=key;
        if("5g_cd".equals(key)){width=15;height=16;}
        else if("internet".equals(key)){width=17;height=15;}
        else if("internet_plus".equals(key)){width=21;height=15;}
        else if("h_plus".equals(key)){width=19;height=12;}
        else if(key.length()==1){width=10;height=12;}
        else {width=18;height=12;}
    }
    @Override public int getIntrinsicWidth(){return Math.max(1,Math.round(width*density));}
    @Override public int getIntrinsicHeight(){return Math.max(1,Math.round(height*density));}
    @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){filter=f;invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    private void resetPaint(){
        paint.setColor(Color.WHITE);paint.setAlpha(alpha);paint.setColorFilter(filter);
        paint.setStyle(Paint.Style.FILL);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
    }
    @Override public void draw(Canvas canvas){
        Rect b=getBounds();if(b.isEmpty())return;
        float scale=Math.min(b.width()/width,b.height()/height);
        int save=canvas.save();
        canvas.translate(b.left+(b.width()-width*scale)/2,b.top+(b.height()-height*scale)/2);
        canvas.scale(scale,scale);resetPaint();
        if("5g_cd".equals(key)){
            // Two columns: C sits directly beneath 5 and D directly beneath G.
            text(canvas,"5",0.15f,0.2f,7.15f,9.5f);
            text(canvas,"G",7.55f,0.2f,7.3f,9.5f);
            text(canvas,"C",1.3f,10.5f,4.85f,5.25f);
            text(canvas,"D",8.65f,10.5f,4.85f,5.25f);
        }else if(key.startsWith("internet")){
            internet(canvas,"internet_plus".equals(key));
        }else{
            String value="h_plus".equals(key)?"H+":key.toUpperCase(java.util.Locale.ROOT);
            text(canvas,value,0.5f,0.8f,width-1,height-1.6f);
        }
        canvas.restoreToCount(save);
    }
    private void text(Canvas c,String value,float x,float y,float w,float h){
        paint.setStyle(Paint.Style.FILL);paint.setTypeface(FACE);paint.setTextSize(100);
        paint.setTextAlign(Paint.Align.LEFT);
        Rect ink=new Rect();paint.getTextBounds(value,0,value.length(),ink);
        if(ink.isEmpty())return;
        float factor=Math.min(w/ink.width(),h/ink.height());
        int save=c.save();
        c.translate(x+(w-ink.width()*factor)/2,y+(h-ink.height()*factor)/2);
        c.scale(factor,factor);c.drawText(value,-ink.left,-ink.top,paint);
        c.restoreToCount(save);
    }
    private void internet(Canvas c,boolean plus){
        // Three waves over a vertical I; globe to its lower right. No slash, no letters.
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.15f);
        Path path=new Path();
        path.moveTo(0.9f,3.8f);path.quadTo(5.2f,-0.5f,9.5f,3.8f);c.drawPath(path,paint);
        path.reset();path.moveTo(2.2f,5.6f);path.quadTo(5.2f,2.4f,8.2f,5.6f);c.drawPath(path,paint);
        path.reset();path.moveTo(3.55f,7.3f);path.quadTo(5.2f,5.6f,6.85f,7.3f);c.drawPath(path,paint);
        paint.setStyle(Paint.Style.FILL);
        c.drawRoundRect(4.4f,8.6f,6.0f,14.4f,0.25f,0.25f,paint);
        // Keep latitude/longitude strokes thick enough at small status bar sizes.
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(0.95f);
        float cx=12.3f,cy=10.4f,r=4f;
        c.drawCircle(cx,cy,r,paint);
        c.drawOval(cx-1.75f,cy-r,cx+1.75f,cy+r,paint);
        c.drawLine(cx-3.45f,cy-1.9f,cx+3.45f,cy-1.9f,paint);
        c.drawLine(cx-3.45f,cy+1.9f,cx+3.45f,cy+1.9f,paint);
        if(plus){
            paint.setStrokeWidth(1.1f);
            c.drawLine(18.2f,5.2f,20.5f,5.2f,paint);
            c.drawLine(19.35f,4.05f,19.35f,6.35f,paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }
}
