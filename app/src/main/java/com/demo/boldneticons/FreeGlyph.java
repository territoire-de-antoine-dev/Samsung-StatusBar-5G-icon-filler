package com.demo.boldneticons;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.Locale;

/** Original fan pack 4.1: compact upright glyphs, shared cap height and natural widths.
 * Each outline is measured at the same reference font size; there is no per-slot
 * horizontal stretching. Every primary character has a 10dp visible cap height.
 */
final class FreeGlyph extends Drawable {
    private static final Typeface FACE=Typeface.create("sans-serif",Typeface.BOLD);
    private static final float CAP=10f, HEIGHT=16f, GAP=.55f, PAD=.4f;
    private static final class Shape {
        final Path path;final float width,height;
        Shape(char ch,float targetHeight) {
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setTypeface(FACE);p.setTextSize(1000f);
            Path raw=new Path();p.getTextPath(String.valueOf(ch),0,1,0,0,raw);
            RectF b=new RectF();raw.computeBounds(b,true);
            if(b.height()<=0||b.width()<=0)throw new IllegalArgumentException("Empty glyph");
            float scale=targetHeight/b.height();
            raw.offset(-b.left,-b.top);
            Matrix mat=new Matrix();mat.setScale(scale,scale);raw.transform(mat);
            path=raw;width=b.width()*scale;height=targetHeight;
        }
    }
    private static final class Line {
        final ArrayList<Shape> shapes=new ArrayList<>();
        final float width;
        Line(String text,float cap,float gap){
            float total=0;
            for(int i=0;i<text.length();i++){
                char ch=text.charAt(i);
                float height=ch=='e'?cap*.69f:ch=='+'?cap*.65f:cap;
                Shape shape=new Shape(ch,height);shapes.add(shape);
                total+=shape.width;if(i>0)total+=gap;
            }
            width=total;
        }
        void draw(Canvas c,Paint p,float left,float top,float cap,float gap){
            float x=left;
            for(Shape s:shapes){
                // Common baseline for letters and digits; smaller e and + aligned to it.
                int save=c.save();c.translate(x,top+cap-s.height);c.drawPath(s.path,p);c.restoreToCount(save);
                x+=s.width+gap;
            }
        }
    }
    private final float density,width,contentScale;
    private final Line main, sub;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int alpha=255;
    private ColorFilter filter;
    static Drawable create(Resources r,String name){return create(r,name,false);}
    static Drawable create(Resources r,String name,boolean reserve){
        return FreePack.owns(name)?new FreeGlyph(r.getDisplayMetrics().density,FreePack.key(name),reserve):null;
    }
    private FreeGlyph(float density,String key,boolean reserve){
        this.density=density;
        // Reserve a consistent lower strip for separate traffic arrows, if requested.
        this.contentScale=reserve?.72f:1f;
        boolean cd="5g_cd".equals(key);
        String label=cd?"5G":"4ge".equals(key)?"4Ge":"4ge_plus".equals(key)?"4Ge+":"h_plus".equals(key)?"H+":key.toUpperCase(Locale.ROOT);
        main=new Line(label,CAP,GAP);
        sub=cd?new Line("CD",4.4f,.42f):null;
        width=(Math.max(main.width,sub==null?0:sub.width)+2*PAD)*contentScale;
    }
    @Override public int getIntrinsicWidth(){return Math.max(1,Math.round(width*density));}
    @Override public int getIntrinsicHeight(){return Math.max(1,Math.round(HEIGHT*density));}
    @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){filter=f;invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public void draw(Canvas canvas){
        Rect b=getBounds();if(b.isEmpty())return;
        float scale=Math.min(b.width()/width,b.height()/HEIGHT);
        int save=canvas.save();
        canvas.translate(b.left+(b.width()-width*scale)/2,b.top+(b.height()-HEIGHT*scale)/2);
        canvas.scale(scale*contentScale,scale*contentScale);
        paint.setColor(Color.WHITE);paint.setAlpha(alpha);paint.setColorFilter(filter);paint.setStyle(Paint.Style.FILL);
        float center=width/contentScale/2;
        if(sub!=null){
            // CD is one tightly spaced line centered under the junction of 5 and G.
            main.draw(canvas,paint,center-main.width/2,.35f,CAP,GAP);
            sub.draw(canvas,paint,center-sub.width/2,11.05f,4.4f,.42f);
        }else{
            main.draw(canvas,paint,center-main.width/2,(HEIGHT-CAP)/2,CAP,GAP);
        }
        canvas.restoreToCount(save);
    }
}
