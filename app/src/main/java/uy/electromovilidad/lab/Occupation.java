package uy.electromovilidad.lab;
public final class Occupation {
    public static final long MAX_GAP = 150_000L;
    public static final class State {
        public final String status; public final long since, seen; public final boolean observedTransition;
        public State(String status,long since,long seen,boolean observedTransition) { this.status=status; this.since=since; this.seen=seen; this.observedTransition=observedTransition; }
    }
    public static boolean busy(String s) { return "CHARGING".equals(s)||"OCCUPIED".equals(s); }
    public static State observe(State prev,String status,long now) {
        boolean continuous=prev!=null && now>prev.seen && now-prev.seen<=MAX_GAP;
        if(prev!=null && now<=prev.seen) return prev;
        if (continuous && prev.status.equals(status)) return new State(status,prev.since,now,prev.observedTransition);
        return new State(status,now,now,continuous && "AVAILABLE".equals(prev.status) && busy(status));
    }
    public static boolean released(State old,State current) { return old!=null && busy(old.status) && "AVAILABLE".equals(current.status) && current.seen>old.seen && current.seen-old.seen<=MAX_GAP; }
    public static long minutes(State s) { return Math.max(0,(s.seen-s.since)/60_000L); }
    public static boolean fresh(State s,long now) { return s!=null && now>=s.seen && now-s.seen<=MAX_GAP; }
    public static double distance(double a,double b,double c,double d) { double p=Math.toRadians(c-a),q=Math.toRadians(d-b); double h=Math.pow(Math.sin(p/2),2)+Math.cos(Math.toRadians(a))*Math.cos(Math.toRadians(c))*Math.pow(Math.sin(q/2),2); return 6371*2*Math.asin(Math.sqrt(Math.min(1,h))); }
}
