package com.demo.boldneticons;
public final class SamsungBandSampleTest {
    private static void check(String raw,String expected){
        SamsungBandSample s=new SamsungBandSample();s.accept(raw);
        if(!expected.equals(s.report()))throw new AssertionError(s.report());
    }
    public static void main(String[] args){
        check("NR_BAND: n78\nNR_ARFCN: 643392\nGUTI: private","NR_BAND=n78 NR_ARFCN=643392");
        check("NR_BAND: n28\nNR_ARFCN: 156510","NR_BAND=n28 NR_ARFCN=156510");
        check("NR_BAND: n78\nNR_ARFCN: 156510","incomplet ou contradictoire");
        check("NR_BAND: n78\nNR_BAND: n28\nNR_ARFCN: 643392","incomplet ou contradictoire");
        check("LTE RRC:CONN BAND:28 BW:10\nNR_BAND: n78","incomplet ou contradictoire");
        SamsungBandSample a=new SamsungBandSample();a.accept("NR_BAND: n78\nNR_ARFCN: 643392\nNR_SB Status: LTE+NR");
        if(a.activeBand()!=78||a.activeChannel()!=643392)throw new AssertionError("explicit NSA n78");
        SamsungBandSample b=new SamsungBandSample();b.accept("NR_BAND: n28\nNR_ARFCN: 156510\nNR_SB Status: LTE+NR");
        if(b.activeBand()!=28)throw new AssertionError("explicit NSA n28");
        SamsungBandSample c=new SamsungBandSample();c.accept("NR_BAND: n78\nNR_ARFCN: 643392");
        if(c.activeBand()!=0)throw new AssertionError("missing NR status");
        c.accept("NR_SB Status: LTE");if(c.activeBand()!=0)throw new AssertionError("LTE only");
        c.accept("NR_SB Status: LTE+NR");if(c.activeBand()!=0)throw new AssertionError("contradictory status");
        System.out.println("Samsung diagnostic filter tests passed");
    }
}
