package uy.electromovilidad.lab;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final String MAP="https://movilidad.ute.com.uy/mapa.html", NEAR="https://dondecargo.uy/", OFFICIAL="https://movilidad.ute.com.uy/api/v1/station/status/map";
    private final Handler h=new Handler(Looper.getMainLooper());
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Map<String,Occupation.State> states=new HashMap<>();
    private final Set<String> watched=new HashSet<>();
    private LinearLayout root, list; private TextView info; private boolean active, loading, demo; private int generation; private String endpoint=""; private Location loc; private LocationManager lm;
    private List<Connector> entries=new ArrayList<>();
    private final Runnable tick=new Runnable(){ public void run(){if(active){refresh();h.postDelayed(this,60000);}}};
    private final LocationListener listener=new LocationListener(){public void onLocationChanged(Location l){loc=l;render();}};
    static class Connector {String id,name,type,status,address=""; double lat,lon,kw; long observed; int count=1;}
    int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    int color(String s){return Color.parseColor(s);}
    TextView text(String s,int size,String c){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color(c));return t;}
    void pad(View v,int p){v.setPadding(dp(p),dp(p),dp(p),dp(p));}
    GradientDrawable bg(String c,int r){GradientDrawable d=new GradientDrawable();d.setColor(color(c));d.setCornerRadius(dp(r));return d;}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    void addButton(LinearLayout p,String label,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(color("#08665D"));b.setOnClickListener(v->action.run());p.addView(b);}
    @Override public void onCreate(Bundle b){super.onCreate(b);endpoint=OFFICIAL;lm=(LocationManager)getSystemService(LOCATION_SERVICE);
        ScrollView scroll=new ScrollView(this);root=col();pad(root,16);root.setBackgroundColor(color("#F2F8F5"));scroll.addView(root);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(16)+i.left,dp(16)+i.top,dp(16)+i.right,dp(16)+i.bottom);return in;});}
        TextView title=text("⚡ Electromovilidad",28,"#075D54");title.setTypeface(null,Typeface.BOLD);root.addView(title);root.addView(text("Uruguay · 0.2.0 LAB · Fuente: mapa público UTE",14,"#46655F"));
        addButton(root,"Mapa oficial de UTE",()->open(MAP));addButton(root,"Consultar cercanos · Dónde cargo",()->open(NEAR));
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(0);Button location=new Button(this);location.setAllCaps(false);location.setText("Mi ubicación");location.setOnClickListener(v->location());actions.addView(location,new LinearLayout.LayoutParams(0,-2,1));Button sync=new Button(this);sync.setAllCaps(false);sync.setText("Actualizar");sync.setOnClickListener(v->refresh());actions.addView(sync,new LinearLayout.LayoutParams(0,-2,1));root.addView(actions);
        
        info=text("",15,"#365951");pad(info,8);root.addView(info);list=col();root.addView(list);render();
    }
    void open(String u){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception e){Toast.makeText(this,"No hay aplicación para abrir el enlace",Toast.LENGTH_SHORT).show();}}
    void configure(){EditText input=new EditText(this);input.setSingleLine(true);input.setHint("https://servidor/estados.json");input.setText(endpoint);new AlertDialog.Builder(this).setTitle("Fuente autorizada de estados").setMessage("Solo un endpoint HTTPS compatible con el contrato JSON incluido. Dejar vacío para desactivar. No se envía tu ubicación.").setView(input).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{String s=input.getText().toString().trim();try{if(!s.isEmpty()){URL url=new URL(s);if(!url.getProtocol().equals("https")||url.getHost().isEmpty()||url.getUserInfo()!=null)throw new Exception();}endpoint=s;getPreferences(0).edit().putString("endpoint",s).apply();demo=false;reset();refresh();}catch(Exception e){Toast.makeText(this,"URL HTTPS inválida",Toast.LENGTH_LONG).show();}}).show();}
    void reset(){generation++;loading=false;entries.clear();states.clear();watched.clear();render();}
    void location(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);return;}try{for(String provider:lm.getProviders(true)){Location l=lm.getLastKnownLocation(provider);if(l!=null&&System.currentTimeMillis()-l.getTime()<120000&&(loc==null||l.getTime()>loc.getTime()))loc=l;if(provider.equals(LocationManager.GPS_PROVIDER)||provider.equals(LocationManager.NETWORK_PROVIDER))lm.requestLocationUpdates(provider,30000,100,listener);}render();}catch(Exception e){info.setText("Ubicación no disponible");}}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10&&(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED))location();}
    @Override protected void onStart(){super.onStart();active=true;h.post(tick);if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)location();else if(!getPreferences(0).getBoolean("askedLocation",false)){getPreferences(0).edit().putBoolean("askedLocation",true).apply();location();}}
    @Override protected void onStop(){active=false;h.removeCallbacks(tick);try{lm.removeUpdates(listener);}catch(Exception ignored){}super.onStop();}
    @Override protected void onDestroy(){generation++;io.shutdownNow();super.onDestroy();}
    void refresh(){if(loading)return;if(demo){long now=System.currentTimeMillis();Connector c=new Connector();c.id="demo-1";c.name="Estación ficticia · prueba";c.type="CCS2";c.kw=60;c.lat=-34.85;c.lon=-56.1;c.status="CHARGING";c.observed=now;accept(Collections.singletonList(c));return;}if(endpoint.isEmpty()){render();return;}loading=true;int g=generation;String url=endpoint;info.setText("Consultando fuente configurada…");io.execute(()->{try{List<Connector> data=fetchOfficial();h.post(()->{if(g!=generation)return;loading=false;accept(data);});}catch(Exception e){h.post(()->{if(g!=generation)return;loading=false;entries.clear();states.clear();render();info.setText("UTE sin respuesta o datos inválidos. Estado desconocido; tocá Actualizar para reintentar.");});}});}
    List<Connector> fetch(String url)throws Exception{HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(10000);conn.setReadTimeout(10000);conn.setRequestProperty("Accept","application/json");try{if(conn.getResponseCode()!=200)throw new IOException();ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>3000000)throw new IOException();out.write(b,0,n);}}JSONObject obj=new JSONObject(out.toString("UTF-8"));long observed=obj.getLong("observedAt");long now=System.currentTimeMillis();if(observed>now||now-observed>Occupation.MAX_GAP)throw new IOException();JSONArray arr=obj.getJSONArray("connectors");List<Connector> result=new ArrayList<>();Set<String> ids=new HashSet<>();for(int i=0;i<arr.length();i++){JSONObject j=arr.getJSONObject(i);Connector c=new Connector();c.id=j.getString("id");if(c.id.isEmpty()||!ids.add(c.id))throw new IOException();c.name=j.getString("station");c.type=j.optString("type","No informado");c.kw=j.optDouble("kw",0);c.lat=j.getDouble("lat");c.lon=j.getDouble("lon");if(!Double.isFinite(c.lat)||!Double.isFinite(c.lon)||Math.abs(c.lat)>90||Math.abs(c.lon)>180)throw new IOException();c.status=j.getString("status");if(!Arrays.asList("AVAILABLE","CHARGING","OCCUPIED","FAULT","UNKNOWN").contains(c.status))c.status="UNKNOWN";c.observed=observed;result.add(c);}return result;}finally{conn.disconnect();}}
    // Public map groups, not physical connector IDs or individual charge sessions.
    List<Connector> fetchOfficial()throws Exception {
        HttpURLConnection conn=(HttpURLConnection)new URL(OFFICIAL).openConnection();
        conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(30000);
        conn.setRequestProperty("Accept","application/json");conn.setRequestProperty("uniqueKeyUser","nginx");
        conn.setRequestProperty("Cache-Control","no-cache");conn.setUseCaches(false);
        try {
            if(conn.getResponseCode()!=200||conn.getHeaderFieldInt("Age",0)>120)throw new IOException("Stale or unavailable");
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            try(InputStream in=conn.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>4000000)throw new IOException("Too large");out.write(b,0,n);}}
            JSONObject obj=new JSONObject(out.toString("UTF-8"));if(!obj.optBoolean("success",false))throw new IOException("Invalid response");
            JSONArray arr=obj.getJSONArray("data");if(arr.length()==0)throw new IOException("Empty station list");
            long observed=System.currentTimeMillis();Map<String,Connector> result=new LinkedHashMap<>();
            for(int i=0;i<arr.length();i++){
                JSONObject station=arr.getJSONObject(i);String name=station.getString("name");double lat=station.getDouble("lat"),lon=station.getDouble("lng");
                if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)continue;
                JSONArray groups=station.getJSONArray("connectorStatusAcc");
                String base=station.optString("source","")+"|"+name+"|"+lat+"|"+lon;
                String address=station.optString("address","")+", "+station.optString("city","")+", "+station.optString("department","");
                if(groups.length()==0){Connector c=new Connector();c.id=base+"|unknown";c.name=name;c.lat=lat;c.lon=lon;c.type="Sin información";c.address=address;c.status="UNKNOWN";c.observed=observed;result.put(c.id,c);continue;}
                for(int j=0;j<groups.length();j++){
                    JSONObject row=groups.getJSONObject(j);int count=row.getInt("count");if(count<=0)continue;
                    String type=row.optString("type","No informado");double kw=row.optDouble("power",0);String status=PublicStatus.normalize(row.optString("statusDetail",""),row.optInt("status",-1));
                    String id=base+"|"+type+"|"+kw+"|"+row.optBoolean("hose")+"|"+status;
                    Connector existing=result.get(id);if(existing!=null){existing.count+=count;continue;}
                    Connector c=new Connector();c.id=id;c.name=name;c.address=address;c.lat=lat;c.lon=lon;c.type=type;c.kw=kw;c.status=status;c.count=count;c.observed=observed;result.put(id,c);
                }
            }
            if(result.isEmpty())throw new IOException("No usable station rows");
            for(Connector c:result.values())c.id+="|"+c.count;
            return new ArrayList<>(result.values());
        }finally{conn.disconnect();}
    }
    void accept(List<Connector> data){Set<String> present=new HashSet<>();for(Connector c:data){present.add(c.id);Occupation.State old=states.get(c.id),next=Occupation.observe(old,c.status,c.observed);if(next==old)c.status=old.status;states.put(c.id,next);if(!demo&&watched.contains(c.id)&&Occupation.released(old,next)){watched.remove(c.id);notifyFree(c);}}states.keySet().retainAll(present);entries=new ArrayList<>(data);render();}
    void notifyFree(Connector c){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){Toast.makeText(this,c.name+" disponible",Toast.LENGTH_LONG).show();return;}NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("free","Cargadores libres",NotificationManager.IMPORTANCE_DEFAULT));nm.notify(c.id.hashCode(),new Notification.Builder(this,"free").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Cargador disponible").setContentText(c.name+" · "+c.type).setAutoCancel(true).build());}
    void render(){if(info==null)return;list.removeAllViews();if(demo)info.setText("DEMOSTRACIÓN · Datos ficticios · No usar para viajar");else if(endpoint.isEmpty())info.setText("Fuente automática pendiente de validación. Los botones superiores abren consultas públicas reales. No se muestran estados inventados.");else info.setText("Mapa público UTE · "+entries.size()+" grupos de conectores · Actualización cada minuto con la app abierta. Distancias en línea recta. Si no hay ubicación, orden por nombre.");List<Connector> sorted=new ArrayList<>(entries);boolean has=loc!=null&&System.currentTimeMillis()-loc.getTime()<120000;if(has)sorted.sort(Comparator.comparingDouble(c->Occupation.distance(loc.getLatitude(),loc.getLongitude(),c.lat,c.lon)));else sorted.sort(Comparator.comparing(c->c.name));for(Connector c:sorted){Occupation.State s=states.get(c.id);boolean fresh=Occupation.fresh(s,System.currentTimeMillis());String status=fresh?s.status:"UNKNOWN";String label="Sin datos recientes",tint="#526966";switch(status){case "AVAILABLE":label="Disponible";tint="#087B48";break;case "CHARGING":label="Cargando";tint="#9A6007";break;case "OCCUPIED":label="Ocupado";tint="#9A6007";break;case "FAULT":label="En falla";tint="#A83333";break;case "UNAVAILABLE":label="No disponible";tint="#A83333";break;}LinearLayout card=col();pad(card,14);card.setBackground(bg("#FFFFFF",16));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(10);list.addView(card,cp);TextView name=text(c.name,19,"#183D36");name.setTypeface(null,Typeface.BOLD);card.addView(name);if(!c.address.isEmpty())card.addView(text(c.address,13,"#526966"));card.addView(text(c.count+" × "+c.type+(c.kw>0?" · "+c.kw+" kW":"")+(has?String.format(Locale.US," · %.1f km",Occupation.distance(loc.getLatitude(),loc.getLongitude(),c.lat,c.lon)):""),14,"#526966"));card.addView(text(label,19,tint));if(fresh&&Occupation.busy(status)){card.addView(text(Occupation.minutes(s)+" min con igual cantidad ocupada en las consultas",20,tint));card.addView(text("No identifica una sesión individual; inicio real desconocido.",13,"#526966"));card.addView(text("Tiempo restante: no informado",14,"#526966"));}if(s!=null)card.addView(text("Última consulta: "+new java.text.SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(new Date(s.seen)),13,"#526966"));if(!demo){addButton(card,"Navegar con Maps",()->open("https://www.google.com/maps/dir/?api=1&destination="+c.lat+","+c.lon));addButton(card,"Navegar con Waze",()->open("https://waze.com/ul?ll="+c.lat+","+c.lon+"&navigate=yes"));}}
    }
}
