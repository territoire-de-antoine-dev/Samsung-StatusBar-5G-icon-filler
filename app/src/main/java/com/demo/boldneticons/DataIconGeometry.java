package com.demo.boldneticons;

/** Pure pixel geometry for standalone RAT labels only. */
final class DataIconGeometry {
    final int width,height,left,top,inkWidth,inkHeight;
    private DataIconGeometry(int width,int height,int left,int top,int iw,int ih){
        this.width=width;this.height=height;this.left=left;this.top=top;inkWidth=iw;inkHeight=ih;
    }
    static int commonWidth(int w,int h,int normalW,int normalH,int advancedW,int advancedH,int targetHeight,int sidePadding,int maxWidth){
        DataIconGeometry low=centered(w,h,normalW,normalH,targetHeight,sidePadding,maxWidth);
        DataIconGeometry high=centered(w,h,advancedW,advancedH,targetHeight,sidePadding,maxWidth);
        return Math.max(low.width,high.width);
    }
    static DataIconGeometry centered(int w,int h,int iw,int ih,int targetHeight,int sidePadding,int maxWidth){
        if(w<=0||h<=0||iw<=0||ih<=0)throw new IllegalArgumentException("Invalid dimensions");
        int pad=Math.max(0,sidePadding);
        int height=Math.max(1,Math.min(h, targetHeight));
        int limit=Math.max(w,maxWidth);
        int available=Math.max(1,limit-2*pad);
        double scale=Math.min((double)height/ih,(double)available/iw);
        int dw=Math.max(1,Math.min(available,(int)Math.round(iw*scale)));
        int dh=Math.max(1,Math.min(height,(int)Math.round(ih*scale)));
        int width=Math.max(w,Math.min(limit,dw+2*pad));
        return new DataIconGeometry(width,h,(width-dw)/2,(h-dh)/2,dw,dh);
    }
}
