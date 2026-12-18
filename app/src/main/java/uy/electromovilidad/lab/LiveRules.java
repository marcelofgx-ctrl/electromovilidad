package uy.electromovilidad.lab;
public final class LiveRules {
    private LiveRules(){}
    public static boolean fresh(long sampled,long now){return sampled>0&&now>=sampled&&now-sampled<=120000L;}
    public static boolean live(String source,boolean clearNotice,long sampled,long now,long reportedAgeSeconds){return "en_vivo".equals(source)&&clearNotice&&reportedAgeSeconds>=0&&reportedAgeSeconds<=120&&fresh(sampled,now);}
    public static boolean counts(int total,int free,int busy,int down,int unknown){return total>0&&total<=512&&free>=0&&busy>=0&&down>=0&&unknown>=0&&(long)free+busy+down+unknown==total;}
    public static boolean validStart(long start,long sampled){return start>0&&sampled>=start;}
    public static long minutes(long start,long sampled){if(!validStart(start,sampled))throw new IllegalArgumentException("Invalid session");return (sampled-start)/60000L;}
}
