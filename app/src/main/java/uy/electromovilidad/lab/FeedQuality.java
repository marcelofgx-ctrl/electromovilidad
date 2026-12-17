package uy.electromovilidad.lab;

/** Conservative quality gate; a uniform busy response is suspicious, not proof of an outage. */
public final class FeedQuality {
    private FeedQuality() {}
    public static boolean suspicious(long stations,long total,long busy) {
        return stations >= 30 && total >= 50 && busy == total;
    }
    public static String visibleStatus(boolean suspicious,boolean fresh,String status) {
        return suspicious || !fresh ? "UNKNOWN" : status;
    }
}
