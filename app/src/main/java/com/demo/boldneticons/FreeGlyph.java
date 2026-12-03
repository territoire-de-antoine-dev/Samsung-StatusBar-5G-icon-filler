package com.demo.boldneticons;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.Locale;

/** Original fan pack 4.3: compact upright glyphs, shared cap height and natural widths.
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
    private final Line main;
    private final boolean speed;
    private final Path speedPath;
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
        speed="5g_speed".equals(key);
        String label="4ge".equals(key)?"4Ge":"4ge_plus".equals(key)?"4Ge+":"h_plus".equals(key)?"H+":key.toUpperCase(Locale.ROOT);
        main=speed?null:new Line(label,CAP,GAP);
        speedPath=speed?createSpeedPath():null;
        width=((speed?CAP*3.30f:main.width)+2*PAD)*contentScale;
    }
    // Hand-traced approximation of the approved 5G+ reference on a 330 x 100 grid.
    // The main glyphs deliberately share the same 100-unit cap height.
    private static Path createSpeedPath(){
        Path p=new Path();
        // Slight forward lean and rounded lower bowl of the reference numeral 5.
        p.moveTo(18,3);p.lineTo(75,3);p.lineTo(72,21);p.lineTo(34,21);
        p.lineTo(29,37);p.cubicTo(48,27,73,34,78,56);
        p.cubicTo(84,84,65,100,38,100);p.cubicTo(15,100,0,85,0,66);
        p.lineTo(23,66);p.cubicTo(23,74,29,79,38,79);
        p.cubicTo(51,79,57,69,53,60);p.cubicTo(49,49,35,48,25,58);
        p.lineTo(4,53);p.close();
        // Geometric G, open at the upper right, with a flat horizontal bar.
        p.moveTo(171,31);p.lineTo(147,31);
        p.cubicTo(139,20,126,17,115,22);p.cubicTo(97,29,92,44,96,60);
        p.cubicTo(100,77,115,82,129,76);p.cubicTo(138,72,144,65,147,60);
        p.lineTo(118,60);p.lineTo(122,42);p.lineTo(171,42);
        p.lineTo(171,54);p.cubicTo(171,81,151,100,123,100);
        p.cubicTo(93,100,75,79,75,51);p.cubicTo(75,24,97,0,126,0);
        p.cubicTo(147,0,165,12,171,31);p.close();
        // Forward-leaning plus, centered on the capital letters.
        p.moveTo(199,26);p.lineTo(214,26);p.lineTo(211,41);p.lineTo(226,41);
        p.lineTo(223,56);p.lineTo(207,56);p.lineTo(203,72);p.lineTo(188,72);
        p.lineTo(192,56);p.lineTo(178,56);p.lineTo(181,41);p.lineTo(196,41);p.close();
        // Three rounded, staggered speed lines; the middle is the longest.
        p.addRoundRect(225,6,301,24,9,9,Path.Direction.CW);
        p.addRoundRect(234,40,330,58,9,9,Path.Direction.CW);
        p.addRoundRect(215,74,304,92,9,9,Path.Direction.CW);
        return p;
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
        if(speed){
            // Static outline, monochrome and transparent; no animated effects.
            canvas.translate(PAD,(HEIGHT-CAP)/2);
            canvas.scale(CAP/100f,CAP/100f);
            canvas.drawPath(speedPath,paint);
        }else{
            main.draw(canvas,paint,center-main.width/2,(HEIGHT-CAP)/2,CAP,GAP);
        }
        canvas.restoreToCount(save);
    }
}
