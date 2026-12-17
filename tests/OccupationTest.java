import uy.electromovilidad.lab.Occupation;
public class OccupationTest {
 public static void main(String[] args) {
  long t=1000000L;
  var a=Occupation.observe(null,"CHARGING",t); assert !a.observedTransition;
  var b=Occupation.observe(a,"CHARGING",t+60000); assert Occupation.minutes(b)==1;
  var c=Occupation.observe(b,"AVAILABLE",t+120000); assert Occupation.released(b,c);
  var d=Occupation.observe(c,"CHARGING",t+180000); assert d.observedTransition;
  var e=Occupation.observe(d,"CHARGING",t+500000); assert !e.observedTransition && Occupation.minutes(e)==0;
  assert !Occupation.fresh(d,t+500000); assert Occupation.observe(d,"AVAILABLE",t)==d;
  assert !Occupation.released(d,Occupation.observe(d,"AVAILABLE",t+500000));
  assert !Occupation.observe(d,"OCCUPIED",t+240000).observedTransition;
  assert Math.abs(Occupation.distance(0,0,0,1)-111.19)<0.1;
  System.out.println("10 comprobaciones OK");
 }
}
