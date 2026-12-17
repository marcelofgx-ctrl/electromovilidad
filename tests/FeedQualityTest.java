import uy.electromovilidad.lab.FeedQuality;
public class FeedQualityTest {
 public static void main(String[] args) {
  assert FeedQuality.suspicious(220,595,595);
  assert FeedQuality.suspicious(30,50,50);
  assert !FeedQuality.suspicious(220,595,594);
  assert !FeedQuality.suspicious(1,4,4);
  assert !FeedQuality.suspicious(220,0,0);
  assert FeedQuality.visibleStatus(true,true,"OCCUPIED").equals("UNKNOWN");
  assert FeedQuality.visibleStatus(false,false,"AVAILABLE").equals("UNKNOWN");
  assert FeedQuality.visibleStatus(false,true,"AVAILABLE").equals("AVAILABLE");
  assert FeedQuality.visibleStatus(false,true,"FAULT").equals("FAULT");
  assert FeedQuality.visibleStatus(false,true,"CHARGING").equals("CHARGING");
  System.out.println("10 feed quality checks OK");
 }
}
