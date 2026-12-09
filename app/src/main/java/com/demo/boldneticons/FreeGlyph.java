package com.demo.boldneticons;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.Locale;

/** Original fan pack 4.5 (restores 4.1 typography): compact upright glyphs, shared cap height and natural widths.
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
    private static final float SPEED_GAP=.85f, SPEED_WIDTH=4.2f, PLUS_HEIGHT=5.6f;
    private final Line main;
    private final Shape speedPlus;
    private final boolean speedLeft;
    // Measured from the supplied 491x159 logo, thresholded red connected components.
    // Coordinates are normalized to the first bar's leftmost extent (x=14)
    // and the 5's cap top (y=15). Third stroke is longest; fourth returns right.
    private static final float LEFT_UNIT=CAP/132f;
    private static final int[][] LEFT_STROKES={
        {72,-3,51,19},
        {42,34,68,19},
        {0,73,84,19},
        {30,108,68,19}
    };
    private final float leftTextOffset;
    private static float fittedLeftOffset(Shape five){
        // Keep the entire measured pattern rigid. Tuck it against the actual
        // upright Free digit, without intersecting the glyph at any stroke.
        final int precision=128;
        Path scaled=new Path(five.path);
        Matrix matrix=new Matrix();matrix.setScale(precision,precision);scaled.transform(matrix);
        Region ink=new Region();ink.setPath(scaled,new Region(-2,-2,(int)Math.ceil(five.width*precision)+2,(int)Math.ceil(CAP*precision)+2));
        float offset=0f;
        for(int[] s:LEFT_STROKES){
            Region strip=new Region(ink);
            int y0=(int)Math.floor(s[1]*LEFT_UNIT*precision),y1=(int)Math.ceil((s[1]+s[3])*LEFT_UNIT*precision);
            strip.op(new Rect(-2,y0,(int)Math.ceil(five.width*precision)+2,y1),Region.Op.INTERSECT);
            if(!strip.isEmpty()){
                float right=(s[0]+s[2])*LEFT_UNIT;
                offset=Math.max(offset,right+.48f-strip.getBounds().left/(float)precision);
            }
        }
        // Keep the original text position only as far right as necessary.
        return Math.max(offset,0f);
    }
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
        boolean speed="5g_speed".equals(key);
        speedLeft="5g_speed_left".equals(key);
        String label=speed?"5G":FreePack.text(key);
        if(speedLeft)label="5G";
        main=new Line(label,CAP,GAP);
        speedPlus=(speed||speedLeft)?new Shape('+',PLUS_HEIGHT):null;
        leftTextOffset=speedLeft?fittedLeftOffset(main.shapes.get(0)):0f;
        width=(main.width+(speed?2*SPEED_GAP+speedPlus.width+SPEED_WIDTH:speedLeft?leftTextOffset+SPEED_GAP+speedPlus.width:0)+2*PAD)*contentScale;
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
        if(speedLeft){
            // Four staggered rounded strokes on the left, drawn at native output scale.
            // Same Free 5G and plus outlines, cap height and optical baseline as before.
            float top=(HEIGHT-CAP)/2;
            float x=PAD;
            for(int[] stroke:LEFT_STROKES)
                drawSpeedStroke(canvas,x+stroke[0]*LEFT_UNIT,top+stroke[1]*LEFT_UNIT,stroke[2]*LEFT_UNIT,stroke[3]*LEFT_UNIT);
            float textX=PAD+leftTextOffset;
            main.draw(canvas,paint,textX,top,CAP,GAP);
            int part=canvas.save();
            canvas.translate(textX+main.width+SPEED_GAP,top+(CAP-PLUS_HEIGHT)/2);
            canvas.drawPath(speedPlus.path,paint);
            canvas.restoreToCount(part);
        }else if(speedPlus!=null){
            // Same 5G typography, same cap height and baseline as the plain 5G.
            // Plus and three short speed strokes sit side-by-side, not stacked.
            float top=(HEIGHT-CAP)/2;
            main.draw(canvas,paint,PAD,top,CAP,GAP);
            float plusX=PAD+main.width+SPEED_GAP;
            int part=canvas.save();
            canvas.translate(plusX,top+(CAP-PLUS_HEIGHT)/2);
            canvas.drawPath(speedPlus.path,paint);
            canvas.restoreToCount(part);
            float x=plusX+speedPlus.width+SPEED_GAP;
            float y=top+CAP/2;
            // Keep the stroke thickness large enough to survive status-bar rasterization.
            canvas.drawRoundRect(x+.55f,y-2.95f,x+3.5f,y-1.65f,.65f,.65f,paint);
            canvas.drawRoundRect(x+.2f,y-.65f,x+SPEED_WIDTH,y+.65f,.65f,.65f,paint);
            canvas.drawRoundRect(x,y+1.65f,x+3.1f,y+2.95f,.65f,.65f,paint);
        }else{
            main.draw(canvas,paint,center-main.width/2,(HEIGHT-CAP)/2,CAP,GAP);
        }
        canvas.restoreToCount(save);
    }
    private void drawSpeedStroke(Canvas c,float x,float y,float length,float thickness){
        c.drawRoundRect(x,y,x+length,y+thickness,thickness/2f,thickness/2f,paint);
    }
}
