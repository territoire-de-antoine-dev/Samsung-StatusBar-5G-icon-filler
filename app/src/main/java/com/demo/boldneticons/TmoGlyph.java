package com.demo.boldneticons;

import android.content.res.Resources;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;

/** Static bitmap artwork; only the UC layer is immune to normal drawable tint. */
final class TmoGlyph {
    static Drawable create(Resources r,String name){
        TmoPack.Image im=TmoPack.render(name);if(im==null)return null;
        Bitmap b=Bitmap.createBitmap(im.pixels,im.width,im.height,Bitmap.Config.ARGB_8888);
        b.setDensity(480); // source artwork 42px = 14dp
        BitmapDrawable d=new BitmapDrawable(r,b);d.setFilterBitmap(true);d.setAntiAlias(true);return d;
    }
    static Drawable.ConstantState colorState(Resources r,Bitmap image){
        int w=image.getWidth(),h=image.getHeight();int[] base=new int[w*h],accent=new int[w*h];
        image.getPixels(base,0,w,0,0,w,h);
        // Identify the accent from the most opaque colored pixel, then preserve its exact palette color across resampling and tint.
        int accentRgb=TmoPack.MAGENTA,bestAlpha=-1;
        for(int p:base){int a=p>>>24;if(a>bestAlpha&&a>0&&Color.red(p)>Color.green(p)+24){bestAlpha=a;accentRgb=Color.blue(p)<64?TmoPack.FREE_RED:TmoPack.MAGENTA;}}
        for(int i=0;i<base.length;i++){
            int p=base[i],a=p>>>24;if(a==0){base[i]=0;continue;}
            if(Color.red(p)>Color.green(p)+24){accent[i]=(a<<24)|accentRgb;base[i]=0;}
            else base[i]=(a<<24)|0xFFFFFF;
        }
        Bitmap b=Bitmap.createBitmap(base,w,h,Bitmap.Config.ARGB_8888),c=Bitmap.createBitmap(accent,w,h,Bitmap.Config.ARGB_8888);
        b.setDensity(image.getDensity());c.setDensity(image.getDensity());
        return new UcState(r,b,c);
    }
    private static final class UcState extends Drawable.ConstantState{
        final Resources res;final Bitmap main,uc;
        UcState(Resources res,Bitmap main,Bitmap uc){this.res=res;this.main=main;this.uc=uc;}
        @Override public Drawable newDrawable(){return new UcDrawable(res,this);}
        @Override public Drawable newDrawable(Resources r){return new UcDrawable(r==null?res:r,this);}
        @Override public int getChangingConfigurations(){return 0;}
    }
    private static final class UcDrawable extends Drawable {
        final BitmapDrawable main,uc;final UcState state;
        private int alpha=255;
        UcDrawable(Resources r,UcState state){
            this.state=state;
            main=new BitmapDrawable(r,state.main);uc=new BitmapDrawable(r,state.uc);
            main.setFilterBitmap(true);uc.setFilterBitmap(true);main.setAntiAlias(true);uc.setAntiAlias(true);
        }
        @Override protected void onBoundsChange(Rect b){main.setBounds(b);uc.setBounds(b);}
        @Override public void draw(Canvas c){main.draw(c);uc.draw(c);}
        @Override public int getIntrinsicWidth(){return main.getIntrinsicWidth();}
        @Override public int getIntrinsicHeight(){return main.getIntrinsicHeight();}
        @Override public void setAlpha(int a){alpha=a;main.setAlpha(a);uc.setAlpha(a);invalidateSelf();}
        @Override public int getAlpha(){return alpha;}
        @Override public void setColorFilter(ColorFilter f){main.setColorFilter(f);invalidateSelf();}
        @Override public ColorFilter getColorFilter(){return main.getColorFilter();}
        @Override public void setTint(int tint){main.setTint(tint);invalidateSelf();}
        @Override public void setTintList(ColorStateList t){main.setTintList(t);invalidateSelf();}
        @Override public void setTintMode(PorterDuff.Mode m){main.setTintMode(m);invalidateSelf();}
        @Override public void setTintBlendMode(BlendMode m){if(android.os.Build.VERSION.SDK_INT>=29){main.setTintBlendMode(m);invalidateSelf();}}
        @Override public boolean isStateful(){return main.isStateful();}
        @Override protected boolean onStateChange(int[] s){boolean changed=main.setState(s);if(changed)invalidateSelf();return changed;}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        @Override public ConstantState getConstantState(){return state;}
    }
}
