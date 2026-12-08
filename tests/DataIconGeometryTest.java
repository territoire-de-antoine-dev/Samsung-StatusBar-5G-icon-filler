package com.demo.boldneticons;
public final class DataIconGeometryTest {
    public static void main(String[] args){
        DataIconGeometry g=DataIconGeometry.centered(30,48,90,30,36,2,126);
        if(g.width!=112||g.height!=48||g.inkHeight!=36||g.inkWidth!=108||g.top!=6||g.left!=2)throw new AssertionError("wide 5G+");
        DataIconGeometry small=DataIconGeometry.centered(30,48,20,30,36,2,126);
        if(small.width!=30||small.top!=6||small.inkWidth!=24||small.left!=3)throw new AssertionError("small label");
        DataIconGeometry capped=DataIconGeometry.centered(30,48,300,30,36,2,126);
        if(capped.width!=126||capped.inkWidth>122||capped.inkHeight>36||Math.abs(2*capped.top+capped.inkHeight-capped.height)>1)throw new AssertionError("width cap");
        for(int w=1;w<=100;w+=3)for(int h=1;h<=70;h+=3)for(int iw=1;iw<=100;iw+=7){
            DataIconGeometry x=DataIconGeometry.centered(w,h,iw,30,36,2,126);
            if(x.width<w||x.height!=h||x.left<0||x.top<0||x.left+x.inkWidth>x.width||x.top+x.inkHeight>x.height||Math.abs(2*x.top+x.inkHeight-h)>1)throw new AssertionError("bounds");
        }
        // Independent legacy slots: the 5G icon must not inherit the UC width.
        DataIconGeometry normal=DataIconGeometry.centered(30,48,42,30,36,2,126);
        DataIconGeometry advanced=DataIconGeometry.centered(30,48,87,30,36,2,126);
        if(normal.width!=54||advanced.width!=108||normal.inkHeight!=36||advanced.inkHeight!=36||normal.top!=advanced.top)
            throw new AssertionError("independent legacy geometry");
        System.out.println("Data label geometry tests passed");
    }
}
