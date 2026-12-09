package com.demo.boldneticons;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Continuous outline glyphs, not enlarged screenshot pixels. One antialiased path per label. */
final class VzwEnhancedGlyph extends Drawable {
    private static final Typeface FACE=Typeface.create(Typeface.create("sans-serif-black",Typeface.NORMAL),900,true);
    private final Path path;
    private final float width,density;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    private int alpha=255;
    private ColorFilter filter;
    static Drawable create(Resources r,String name){
        return VzwEnhancedPack.owns(name)?new VzwEnhancedGlyph(r.getDisplayMetrics().density,VzwEnhancedPack.label(name)):null;
    }
    private VzwEnhancedGlyph(float density,String text){
        this.density=density;
        Path combined=new Path();float x=0;
        Paint font=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        font.setTypeface(FACE);font.setTextSize(1000f);
        for(int i=0;i<text.length();i++){
            char ch=text.charAt(i);
            Path raw=new Path();
            font.getTextPath(text,i,i+1,0,0,raw);
            RectF box=new RectF();raw.computeBounds(box,true);
            if(box.height()<=0||box.width()<=0)continue;
            // Keep optical cap height and weight consistent. Plus is centered, not stretched.
            float cap=ch=='+'?6.5f:10f, s=cap/box.height();
            raw.offset(-box.left,-box.top);Matrix matrix=new Matrix();matrix.setScale(s,s);raw.transform(matrix);
            raw.offset(x,(10f-cap)*.5f);combined.addPath(raw);
            x+=box.width()*s+.38f;
        }
        RectF ink=new RectF();combined.computeBounds(ink,true);
        combined.offset(.5f-ink.left,3f-ink.top);
        path=combined;width=Math.max(1f,ink.width()+1f);
    }
    @Override public int getIntrinsicWidth(){return Math.max(1,Math.round(width*density));}
    @Override public int getIntrinsicHeight(){return Math.max(1,Math.round(16f*density));}
    @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){filter=f;invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public void draw(Canvas c){
        Rect b=getBounds();if(b.isEmpty())return;
        float s=Math.min(b.width()/width,b.height()/16f);
        int save=c.save();c.translate(b.left+(b.width()-width*s)*.5f,b.top+(b.height()-16f*s)*.5f);c.scale(s,s);
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);paint.setAlpha(alpha);paint.setColorFilter(filter);
        c.drawPath(path,paint);c.restoreToCount(save);
    }
}
