package com.demo.boldneticons;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** A fixed-size label with two pre-rendered states. All Android tint/alpha updates are forwarded. */
final class N78Drawable extends Drawable {
    static final class State extends ConstantState {
        final Resources resources;final ConstantState normal,advanced;final N78Monitor monitor;
        State(Resources r,ConstantState n,ConstantState a,N78Monitor m){resources=r;normal=n;advanced=a;monitor=m;}
        @Override public Drawable newDrawable(){return newDrawable(resources);}
        @Override public Drawable newDrawable(Resources r){
            Resources use=r==null?resources:r;
            Drawable normalDrawable=normal.newDrawable(use).mutate();
            try{return new N78Drawable(this,normalDrawable,advanced.newDrawable(use).mutate());}
            catch(Throwable t){monitor.renderFailure();return normalDrawable;}
        }
        @Override public int getChangingConfigurations(){return normal.getChangingConfigurations()|advanced.getChangingConfigurations();}
    }
    private final State state;
    private final Drawable normal,advanced;
    private boolean failed;
    private int alpha=255;
    private N78Drawable(State state,Drawable normal,Drawable advanced){
        this.state=state;this.normal=normal;this.advanced=advanced;
        state.monitor.track(this);
    }
    @Override public void draw(Canvas c){
        if(!failed&&state.monitor.isN78Active()){
            try{advanced.draw(c);return;}
            catch(Throwable t){failed=true;state.monitor.renderFailure();}
        }
        normal.draw(c);
    }
    @Override protected void onBoundsChange(Rect b){normal.setBounds(b);advanced.setBounds(b);}
    @Override public int getIntrinsicWidth(){return normal.getIntrinsicWidth();}
    @Override public int getIntrinsicHeight(){return normal.getIntrinsicHeight();}
    @Override public void setAlpha(int a){alpha=a;normal.setAlpha(a);advanced.setAlpha(a);invalidateSelf();}
    @Override public int getAlpha(){return alpha;}
    @Override public void setColorFilter(ColorFilter f){normal.setColorFilter(f);advanced.setColorFilter(f);invalidateSelf();}
    @Override public ColorFilter getColorFilter(){return normal.getColorFilter();}
    @Override public void setTint(int tint){normal.setTint(tint);advanced.setTint(tint);invalidateSelf();}
    @Override public void setTintList(ColorStateList tint){normal.setTintList(tint);advanced.setTintList(tint);invalidateSelf();}
    @Override public void setTintMode(PorterDuff.Mode mode){normal.setTintMode(mode);advanced.setTintMode(mode);invalidateSelf();}
    @Override public void setTintBlendMode(BlendMode mode){if(android.os.Build.VERSION.SDK_INT>=29){normal.setTintBlendMode(mode);advanced.setTintBlendMode(mode);invalidateSelf();}}
    @Override public boolean isStateful(){return normal.isStateful()||advanced.isStateful();}
    @Override protected boolean onStateChange(int[] s){boolean n=normal.setState(s),a=advanced.setState(s);if(n||a)invalidateSelf();return n||a;}
    @Override protected boolean onLevelChange(int level){boolean n=normal.setLevel(level),a=advanced.setLevel(level);if(n||a)invalidateSelf();return n||a;}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public ConstantState getConstantState(){return state;}
}
