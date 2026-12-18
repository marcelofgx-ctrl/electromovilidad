import uy.electromovilidad.lab.LiveRules;
public class LiveRulesTest {
    public static void main(String[] a){
        long t=1797539434626L;
        assert LiveRules.fresh(t,t);assert LiveRules.fresh(t,t+120000);
        assert !LiveRules.fresh(t,t+120001);assert !LiveRules.fresh(t,t-1);assert !LiveRules.fresh(0,t);
        assert LiveRules.counts(16,5,9,2,0);assert LiveRules.counts(2,1,1,0,0);
        assert !LiveRules.counts(16,5,9,0,0);assert !LiveRules.counts(18,-1,17,2,0);
        assert !LiveRules.counts(0,0,0,0,0);assert !LiveRules.counts(600,600,0,0,0);
        assert LiveRules.minutes(t-13*60000,t)==13;assert LiveRules.minutes(t-59999,t)==0;
        assert !LiveRules.validStart(t+1,t);assert !LiveRules.validStart(0,t);
        assert LiveRules.live("en_vivo",true,t,t,0);
        assert !LiveRules.live("anterior",true,t,t,0);
        assert !LiveRules.live("en_vivo",false,t,t,0);
        assert !LiveRules.live("en_vivo",true,t,t,-1);
        assert !LiveRules.live("en_vivo",true,t,t,121);
        assert !LiveRules.live("en_vivo",true,t,t+14040000,14040);
        assert !LiveRules.live("en_vivo",true,t,t+14040000,0);
        assert !LiveRules.live("en_vivo",true,t,t-1000,0);
        assert LiveRules.live("en_vivo",true,t,t+120000,120);
        System.out.println("LiveRules: 24 assertions OK");
    }
}
