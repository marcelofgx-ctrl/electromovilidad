import uy.electromovilidad.lab.PublicStatus;
public class PublicStatusTest {
 public static void main(String[] args) {
  assert PublicStatus.normalize("Available",0).equals("AVAILABLE");
  assert PublicStatus.normalize("Busy",1).equals("OCCUPIED");
  assert PublicStatus.normalize("Charging",1).equals("CHARGING");
  assert PublicStatus.normalize("Unavaliable",2).equals("UNAVAILABLE");
  assert PublicStatus.normalize("Error",3).equals("FAULT");
  assert PublicStatus.normalize("Unrecognized",0).equals("UNKNOWN");
  assert PublicStatus.normalize(null,1).equals("UNKNOWN");
  System.out.println("7 status checks OK");
 }
}
