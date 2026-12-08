package com.demo.boldneticons;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

/**
 * Two independently sized 4.8.1 artworks. An actual radio transition replaces
 * only the ImageView currently holding this exact drawable, allowing Android
 * to remeasure its intrinsic size normally. No hooks on view methods.
 */
final class N78Drawable extends Drawable {
    static final class State extends ConstantState {
        final Resources resources;final ConstantState normal,advanced;final N78Monitor monitor;
        State(Resources r,ConstantState n,ConstantState a,N78Monitor m){resources=r;normal=n;advanced=a;monitor=m;}
        @Override public Drawable newDrawable(){return newDrawable(resources);}
        @Override public Drawable newDrawable(Resources r){
            Resources use=r==null?resources:r;
            Drawable normalDrawable=normal.newDrawable(use).mutate();
            try{return new N78Drawable(this,normalDrawable,advanced.newDrawable(use).mutate(),monitor.isN78Active());}
            catch(Throwable t){monitor.renderFailure();return normalDrawable;}
        }
        @Override public int getChangingConfigurations(){return normal.getChangingConfigurations()|advanced.getChangingConfigurations();}
    }
    private final State state;
    private final Drawable normal,advanced;
    // Stable intrinsic dimensions for each instance, just like a static drawable.
    private final boolean allocatedAdvanced;
    private boolean showingAdvanced,failed;
    private int alpha=255;
    private ColorStateList tint;
    private boolean tintSet,filterSet,modeSet,blendSet;
    private ColorFilter filter;
    private PorterDuff.Mode mode;
    private BlendMode blend;

    private N78Drawable(State state,Drawable normal,Drawable advanced,boolean active){
        this.state=state;this.normal=normal;this.advanced=advanced;
        allocatedAdvanced=showingAdvanced=active;
        state.monitor.track(this);
    }

    /** Called on the main executor on state transitions only. */
    boolean refresh(boolean next){
        if(failed||showingAdvanced==next)return false;
        // Update this instance too, even if a replacement is installed.
        showingAdvanced=next;
        Drawable.Callback cb=getCallback();
        if(cb instanceof ImageView){
            ImageView view=(ImageView)cb;
            if(view.getDrawable()==this)try{
                Resources r=view.getResources();
                N78Drawable replacement=new N78Drawable(state,state.normal.newDrawable(r).mutate(),state.advanced.newDrawable(r).mutate(),next);
                copyPresentation(replacement);
                // Replace, rather than mutate intrinsic dimensions of a live instance.
                // ImageView itself requests layout if the new artwork has a different size.
                view.setImageDrawable(replacement);
                if(view.getDrawable()==replacement){
                    invalidateSelf();
                    return true;
                }
            }catch(Throwable ignored){
                // A vendor-specific view may reject replacement; preserve its bounds.
            }
        }
        // Unsupported/wrapped renderer: no forced layout or ancestor traversal.
        // Fit proportionally to the existing bounds, never stretch the artwork.
        showingAdvanced=next;
        updateChildBounds(getBounds());
        invalidateSelf();
        return false;
    }
    private void copyPresentation(N78Drawable dst){
        if(tintSet)dst.setTintList(tint);
        if(modeSet)dst.setTintMode(mode);
        if(blendSet&&android.os.Build.VERSION.SDK_INT>=29)dst.setTintBlendMode(blend);
        if(filterSet)dst.setColorFilter(filter);
        dst.setAlpha(alpha);dst.setState(getState());dst.setLevel(getLevel());
        dst.setLayoutDirection(getLayoutDirection());dst.setVisible(isVisible(),false);
    }
    private static void fit(Drawable d,Rect bounds){
        int w=d.getIntrinsicWidth(),h=d.getIntrinsicHeight();
        if(w<=0||h<=0||bounds.isEmpty()){d.setBounds(bounds);return;}
        if(w==bounds.width()&&h==bounds.height()){d.setBounds(bounds);return;}
        double scale=Math.min((double)bounds.width()/w,(double)bounds.height()/h);
        int dw=Math.max(1,Math.min(bounds.width(),(int)Math.round(w*scale)));
        int dh=Math.max(1,Math.min(bounds.height(),(int)Math.round(h*scale)));
        int left=bounds.left+(bounds.width()-dw)/2,top=bounds.top+(bounds.height()-dh)/2;
        d.setBounds(left,top,left+dw,top+dh);
    }
    private void updateChildBounds(Rect b){
        fit(normal,b);fit(advanced,b);
    }
    @Override public void draw(Canvas c){
        // Authoritative radio state, including elapsed-time expiry after deep sleep.
        // Never paint a retired/cached UC solely from a stale local boolean.
        if(!failed&&state.monitor.isN78Active()){
            try{advanced.draw(c);return;}
            catch(Throwable t){failed=true;state.monitor.renderFailure();}
        }
        normal.draw(c);
    }
    @Override protected void onBoundsChange(Rect b){updateChildBounds(b);}
    @Override public int getIntrinsicWidth(){return (allocatedAdvanced?advanced:normal).getIntrinsicWidth();}
    @Override public int getIntrinsicHeight(){return (allocatedAdvanced?advanced:normal).getIntrinsicHeight();}
    @Override public void setAlpha(int a){alpha=a;normal.setAlpha(a);advanced.setAlpha(a);invalidateSelf();}
    @Override public int getAlpha(){return alpha;}
    @Override public void setColorFilter(ColorFilter f){filter=f;filterSet=true;normal.setColorFilter(f);advanced.setColorFilter(f);invalidateSelf();}
    @Override public ColorFilter getColorFilter(){return normal.getColorFilter();}
    @Override public void setTint(int value){setTintList(ColorStateList.valueOf(value));}
    @Override public void setTintList(ColorStateList value){tint=value;tintSet=true;normal.setTintList(value);advanced.setTintList(value);invalidateSelf();}
    @Override public void setTintMode(PorterDuff.Mode value){mode=value;modeSet=true;blendSet=false;normal.setTintMode(value);advanced.setTintMode(value);invalidateSelf();}
    @Override public void setTintBlendMode(BlendMode value){if(android.os.Build.VERSION.SDK_INT>=29){blend=value;blendSet=true;modeSet=false;normal.setTintBlendMode(value);advanced.setTintBlendMode(value);invalidateSelf();}}
    @Override public boolean isStateful(){return normal.isStateful()||advanced.isStateful();}
    @Override protected boolean onStateChange(int[] s){boolean n=normal.setState(s),a=advanced.setState(s);if(n||a)invalidateSelf();return n||a;}
    @Override protected boolean onLevelChange(int level){boolean n=normal.setLevel(level),a=advanced.setLevel(level);if(n||a)invalidateSelf();return n||a;}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public ConstantState getConstantState(){return state;}
}
