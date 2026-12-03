package com.demo.boldneticons;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Free-inspired original rounded lettering. All capitals and digits use the
 * same 10dp ink height and 1.7dp stroke, with no overlapping or italic glyphs.
 * Drawing happens only when generating the cached static icon bitmap.
 */
final class FreeGlyph extends Drawable {
    static final float CAP=10f, HEIGHT=16f, STROKE=1.7f, GAP=.8f, PAD=.4f;
    private static final float SPEED_WIDTH=4.9f, SPEED_GAP=1.05f;
    private final float density,width,contentScale;
    private final boolean speed;
    private final Glyph[] glyphs;
    private final float mainWidth;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int alpha=255;
    private ColorFilter filter;
    private static final class Glyph {
        final Path path;final float width,weight;
        Glyph(Path path,float width,float weight){this.path=path;this.width=width;this.weight=weight;}
    }
    // Rounded geometric centerlines; uniform stroke and open counters.
    private static Glyph shape(char ch){
        Path p=new Path();float w=6.6f,weight=STROKE;
        switch(ch){
            case '5':
                p.moveTo(5.65f,.85f);p.lineTo(1.45f,.85f);p.lineTo(.95f,4.65f);
                p.cubicTo(2.15f,3.8f,5.75f,3.8f,5.75f,6.6f);
                p.cubicTo(5.75f,9.6f,2.4f,9.85f,.85f,8.0f);break;
            case 'G':
                w=7.2f;
                p.moveTo(6.12f,2.0f);p.cubicTo(5.45f,1.15f,4.7f,.85f,3.55f,.85f);
                p.cubicTo(1.8f,.85f,.85f,2.6f,.85f,5);
                p.cubicTo(.85f,7.5f,1.95f,9.15f,3.75f,9.15f);
                p.cubicTo(5.55f,9.15f,6.35f,7.95f,6.35f,6.1f);
                p.lineTo(6.35f,5.25f);p.lineTo(3.95f,5.25f);break;
            case '4':
                w=6.9f;p.moveTo(4.5f,.85f);p.lineTo(.85f,6.2f);p.lineTo(6.05f,6.2f);
                p.moveTo(4.8f,.85f);p.lineTo(4.8f,9.15f);break;
            case '3':
                p.moveTo(1.0f,1.8f);p.cubicTo(2.3f,.85f,3.2f,.85f,3.6f,.85f);
                p.cubicTo(6.3f,.85f,6.35f,4.9f,3.3f,4.9f);
                p.cubicTo(6.45f,4.9f,6.55f,9.15f,3.4f,9.15f);
                p.cubicTo(2.25f,9.15f,1.5f,8.8f,.85f,8.15f);break;
            case '2':
                p.moveTo(.9f,2.2f);p.cubicTo(1.4f,1.25f,2.45f,.85f,3.45f,.85f);
                p.cubicTo(6.5f,.85f,6.45f,3.95f,4.45f,5.55f);
                p.lineTo(.85f,9.15f);p.lineTo(5.75f,9.15f);break;
            case '1':
                w=4.9f;p.moveTo(.85f,2.45f);p.lineTo(2.45f,.85f);p.lineTo(2.45f,9.15f);break;
            case 'H':
                w=6.9f;p.moveTo(.85f,.85f);p.lineTo(.85f,9.15f);
                p.moveTo(6.05f,.85f);p.lineTo(6.05f,9.15f);
                p.moveTo(.85f,5);p.lineTo(6.05f,5);break;
            case 'E':
                w=6.15f;p.moveTo(5.3f,.85f);p.lineTo(.85f,.85f);p.lineTo(.85f,9.15f);p.lineTo(5.3f,9.15f);
                p.moveTo(.85f,5);p.lineTo(4.7f,5);break;
            case 'X':
                w=6.65f;p.moveTo(.85f,.85f);p.lineTo(5.8f,9.15f);
                p.moveTo(5.8f,.85f);p.lineTo(.85f,9.15f);break;
            case 'e':
                w=5.2f;weight=1.4f;
                p.moveTo(.7f,6.85f);p.lineTo(4.5f,6.85f);
                p.cubicTo(4.5f,5.0f,3.8f,4.0f,2.6f,4.0f);
                p.cubicTo(.2f,4.0f,.2f,9.3f,2.8f,9.3f);
                p.cubicTo(3.5f,9.3f,4.0f,9.05f,4.35f,8.7f);break;
            case '+':
                w=4.9f;weight=1.45f;
                p.moveTo(.725f,5);p.lineTo(4.175f,5);
                p.moveTo(2.45f,3.275f);p.lineTo(2.45f,6.725f);break;
            default:throw new IllegalArgumentException("Unknown Free glyph");
        }
        return new Glyph(p,w,weight);
    }
    static Drawable create(Resources r,String name){return create(r,name,false);}
    static Drawable create(Resources r,String name,boolean reserve){
        return FreePack.owns(name)?new FreeGlyph(r.getDisplayMetrics().density,FreePack.key(name),reserve):null;
    }
    private FreeGlyph(float density,String key,boolean reserve){
        this.density=density;contentScale=reserve?.72f:1f;
        speed="5g_speed".equals(key);
        String label=speed?"5G":FreePack.text(key);
        glyphs=new Glyph[label.length()];float total=0;
        for(int i=0;i<glyphs.length;i++){
            glyphs[i]=shape(label.charAt(i));total+=glyphs[i].width+(i==0?0:GAP);
        }
        mainWidth=total;
        width=(mainWidth+(speed?SPEED_GAP+SPEED_WIDTH:0)+2*PAD)*contentScale;
    }
    @Override public int getIntrinsicWidth(){return Math.max(1,Math.round(width*density));}
    @Override public int getIntrinsicHeight(){return Math.max(1,Math.round(HEIGHT*density));}
    @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){filter=f;invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    private void drawSpeed(Canvas c,float x){
        // Plus above three short speed strokes in a single suffix column.
        // Old design used 33.8dp; this uses 21.35dp at the same cap height.
        paint.setStrokeWidth(1.25f);
        c.drawLine(x+.75f,2.15f,x+4.15f,2.15f,paint);
        c.drawLine(x+2.45f,.75f,x+2.45f,3.55f,paint);
        paint.setStrokeWidth(1.0f);
        c.drawLine(x+1.2f,5.5f,x+3.75f,5.5f,paint);
        c.drawLine(x+.5f,7.25f,x+4.4f,7.25f,paint);
        c.drawLine(x+1.2f,9.0f,x+3.75f,9.0f,paint);
    }
    @Override public void draw(Canvas canvas){
        Rect b=getBounds();if(b.isEmpty())return;
        float scale=Math.min(b.width()/width,b.height()/HEIGHT);
        int save=canvas.save();
        canvas.translate(b.left+(b.width()-width*scale)/2,b.top+(b.height()-HEIGHT*scale)/2);
        canvas.scale(scale*contentScale,scale*contentScale);
        canvas.translate(0,(HEIGHT-CAP)/2);
        paint.setColor(Color.WHITE);paint.setAlpha(alpha);paint.setColorFilter(filter);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
        float x=PAD;
        for(Glyph glyph:glyphs){
            int part=canvas.save();canvas.translate(x,0);
            paint.setStrokeWidth(glyph.weight);canvas.drawPath(glyph.path,paint);canvas.restoreToCount(part);
            x+=glyph.width+GAP;
        }
        if(speed)drawSpeed(canvas,PAD+mainWidth+SPEED_GAP);
        canvas.restoreToCount(save);
    }
}
