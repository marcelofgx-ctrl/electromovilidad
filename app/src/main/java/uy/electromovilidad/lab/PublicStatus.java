package uy.electromovilidad.lab;
import java.util.Locale;
public final class PublicStatus {
    private PublicStatus(){}
    public static String normalize(String raw,int code){
        String s=raw==null?"":raw.trim().toLowerCase(Locale.ROOT);
        if(s.equals("available")||s.equals("disponible"))return "AVAILABLE";
        if(s.equals("busy")||s.equals("occupied")||s.equals("ocupado"))return "OCCUPIED";
        if(s.equals("charging")||s.equals("cargando"))return "CHARGING";
        if(s.equals("error")||s.equals("faulted")||s.equals("fault"))return "FAULT";
        if(s.equals("unavailable")||s.equals("unavaliable")||s.equals("no-comm")||s.equals("no communication")||s.equals("no disponible"))return "UNAVAILABLE";
        return "UNKNOWN";
    }
}
