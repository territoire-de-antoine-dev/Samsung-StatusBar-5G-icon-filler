package com.demo.boldneticons;
import static com.demo.boldneticons.RadioLabelPolicy.*;
import static com.demo.boldneticons.N78Policy.NR_UP;
import static com.demo.boldneticons.N78Policy.NR_DOWN;
public final class RadioLabelPolicyTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(isN28(28,156510,0));check(!isN28(78,156510,0));check(!isN28(28,643392,0));
        check(choose(true,true,2,1,2,2,NR_UP,13,true)==ADVANCED);
        check(choose(true,false,1,1,2,2,NR_UP,13,true)==EVOLUTION);
        check(choose(true,false,0,0,2,2,NR_DOWN,13,true)==EVOLUTION);
        check(choose(true,false,0,0,1,1,NR_DOWN,13,true)==NORMAL);
        check(choose(true,false,1,0,2,2,NR_UP,13,true)==NORMAL);
        check(choose(true,false,0,0,2,2,NR_UP,13,true)==NORMAL);
        check(choose(false,true,1,0,2,2,NR_UP,13,true)==NORMAL);
        check(choose(true,false,1,1,2,2,NR_UP,13,false)==NORMAL);
        check(wideHigh(0,0,0,3,70000));
        check(!wideHigh(0,0,0,3,0));
        check(!wideHigh(0,156510,0,3,70000));
        check(!wideHigh(28,0,0,3,70000));
        check(!wideHigh(0,0,0,3,10000));
        check(lowNarrow(0,0,0,1,10000));
        check(!lowNarrow(0,643392,0,1,10000));
        check(!lowNarrow(0,0,0,3,10000));
        check(freeWide(true,true,1,1,NR_UP,3));
        check(!freeWide(true,false,1,1,NR_UP,3));
        check(!freeWide(true,true,1,1,NR_UP,1));
        check(!freeWide(false,true,1,1,NR_UP,3));
        check(freeLow(true,true,1,1,NR_UP,1));
        check(!freeLow(true,true,2,1,NR_UP,1));
        check(choose(true,false,0,0,2,2,NR_DOWN,13,false)==NORMAL);
        System.out.println("Automatic label policy tests passed");
    }
}
