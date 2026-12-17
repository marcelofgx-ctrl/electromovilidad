package uy.electromovilidad.lab;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final String OFFICIAL="https://movilidad.ute.com.uy/api/v1/station/status/map";
    private static final String INK="#143B36", SUB="#526C66", GREEN="#087C68", SURFACE="#F1F7F4", WHITE="#FFFFFF";
    private final Handler h=new Handler(Looper.getMainLooper());
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Map<String,Occupation.State> states=new HashMap<>();
    private List<Connector> entries=new ArrayList<>();
    private LinearLayout root, list, metrics, filters;
    private TextView info, heading, sync, gps;
    private ScrollView scroll;
    private Location loc; private LocationManager lm;
    private boolean active, loading, error, suspicious; private int generation, filter=0, limit=20; private long lastSuccess=0;
    private final Runnable tick=new Runnable(){public void run(){if(active){refresh();h.postDelayed(this,60000);}}};
    private final LocationListener listener=new LocationListener(){public void onLocationChanged(Location l){loc=l;render();}};
    static class Connector {String id,name,type,status,address=""; double lat,lon,kw; long observed; int count=1;}
    static class Station {String name,address; double lat,lon; List<Connector> groups=new ArrayList<>(); int free,busy,down,unknown; }
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    int color(String s){return Color.parseColor(s);}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable shape(String a,String b,int radius,String stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{color(a),color(b)});d.setCornerRadius(dp(radius));if(stroke!=null)d.setStroke(dp(1),color(stroke));return d;}
    TextView text(String s,int size,String c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color(c));t.setFontFeatureSettings("tnum");if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(-1,dp(n)));}
    void weight(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    TextView action(String s,String bg,String fg,Runnable r){TextView v=text(s,13,fg,true);v.setGravity(Gravity.CENTER);pad(v,12,12);v.setMinHeight(dp(48));v.setBackground(shape(bg,bg,15,null));v.setOnClickListener(w->r.run());v.setFocusable(true);v.setContentDescription(s);return v;}
    void marginAdd(LinearLayout p,View v,int bottom){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(bottom);p.addView(v,lp);}
    @Override public void onCreate(Bundle b){super.onCreate(b);lm=(LocationManager)getSystemService(LOCATION_SERVICE);
        getWindow().setStatusBarColor(color(SURFACE));getWindow().setNavigationBarColor(color(SURFACE));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(true);root=column();root.setBackgroundColor(color(SURFACE));pad(root,16,16);scroll.addView(root);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(i.left,i.top,i.right,i.bottom);return in;});
        LinearLayout top=row();top.addView(new BoltView(this),new LinearLayout.LayoutParams(dp(48),dp(48)));LinearLayout brand=column();brand.setPadding(dp(10),0,0,0);weight(top,brand);brand.addView(text("ELECTROMOVILIDAD",19,INK,true));brand.addView(text("Uruguay  •  Red pública",12,SUB,false));root.addView(top);space(root,14);
        LinearLayout hero=column();pad(hero,18,17);hero.setBackground(shape("#073D38","#148A75",25,null));hero.setElevation(dp(3));
        hero.addView(text("TU PRÓXIMA RECARGA",11,"#A9E9D7",true));space(hero,5);hero.addView(text("Energía cerca de vos",26,WHITE,true));space(hero,9);
        info=text("Conectando con UTE…",13,"#DDF9EF",false);hero.addView(info);space(hero,13);
        LinearLayout buttons=row();gps=action("Mi ubicación","#DDF4EB","#11594C",()->location());sync=action("Actualizar","#FFFFFF","#075C4F",()->refresh());weight(buttons,gps);View gap=new View(this);buttons.addView(gap,new LinearLayout.LayoutParams(dp(8),1));weight(buttons,sync);hero.addView(buttons);root.addView(hero);space(root,15);
        metrics=row();root.addView(metrics);space(root,18);heading=text("Puntos cercanos",21,INK,true);root.addView(heading);space(root,9);
        HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);filters=row();hs.addView(filters);root.addView(hs);space(root,12);list=column();root.addView(list);render();
    }
    static final class BoltView extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        BoltView(android.content.Context c){super(c);setContentDescription("Electromovilidad");}
        @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();p.setShader(new LinearGradient(0,0,w,h,Color.rgb(8,85,73),Color.rgb(23,168,139),Shader.TileMode.CLAMP));c.drawRoundRect(0,0,w,h,w*.27f,w*.27f,p);p.setShader(null);p.setColor(Color.WHITE);Path path=new Path();path.moveTo(w*.56f,h*.15f);path.lineTo(w*.25f,h*.55f);path.lineTo(w*.47f,h*.55f);path.lineTo(w*.40f,h*.85f);path.lineTo(w*.76f,h*.43f);path.lineTo(w*.53f,h*.43f);path.close();c.drawPath(path,p);}
    }
    void location(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);return;}try{lm.removeUpdates(listener);for(String provider:lm.getProviders(true)){Location l=lm.getLastKnownLocation(provider);if(l!=null&&System.currentTimeMillis()-l.getTime()<300000&&(loc==null||l.getTime()>loc.getTime()))loc=l;if(provider.equals(LocationManager.GPS_PROVIDER)||provider.equals(LocationManager.NETWORK_PROVIDER))lm.requestLocationUpdates(provider,30000,40,listener);}render();}catch(Exception e){render();}}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10&&(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED))location();else render();}
    @Override protected void onStart(){super.onStart();active=true;h.post(tick);if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)location();else if(!getPreferences(0).getBoolean("askedLocation",false)){getPreferences(0).edit().putBoolean("askedLocation",true).apply();location();}}
    @Override protected void onStop(){active=false;h.removeCallbacks(tick);try{lm.removeUpdates(listener);}catch(Exception ignored){}super.onStop();}
    @Override protected void onDestroy(){generation++;io.shutdownNow();super.onDestroy();}
    void refresh(){if(loading)return;loading=true;int g=generation;render();io.execute(()->{try{List<Connector> data=fetchOfficial();h.post(()->{if(g!=generation)return;loading=false;error=false;lastSuccess=System.currentTimeMillis();accept(data);});}catch(Exception e){h.post(()->{if(g!=generation)return;loading=false;error=true;states.clear();render();});}});}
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

    void accept(List<Connector> data){Set<String> names=new HashSet<>();long total=0,busy=0;for(Connector c:data){names.add(c.name+"|"+c.lat+"|"+c.lon);total+=c.count;if(Occupation.busy(c.status))busy+=c.count;}suspicious=FeedQuality.suspicious(names.size(),total,busy);if(suspicious){states.clear();entries=data;render();return;}Set<String> present=new HashSet<>();for(Connector c:data){present.add(c.id);states.put(c.id,Occupation.observe(states.get(c.id),c.status,c.observed));}states.keySet().retainAll(present);entries=data;render();}
    boolean hasLocation(){return loc!=null&&System.currentTimeMillis()-loc.getTime()<300000;}
    double distance(Station s){return Occupation.distance(loc.getLatitude(),loc.getLongitude(),s.lat,s.lon);}
    String status(Connector c){Occupation.State s=states.get(c.id);return FeedQuality.visibleStatus(suspicious,!error&&Occupation.fresh(s,System.currentTimeMillis()),s==null?"UNKNOWN":s.status);}
    List<Station> stations(){Map<String,Station> map=new LinkedHashMap<>();for(Connector c:entries){String key=c.name+"|"+c.lat+"|"+c.lon;Station s=map.get(key);if(s==null){s=new Station();s.name=c.name;s.address=c.address;s.lat=c.lat;s.lon=c.lon;map.put(key,s);}s.groups.add(c);switch(status(c)){case "AVAILABLE":s.free+=c.count;break;case "CHARGING":case "OCCUPIED":s.busy+=c.count;break;case "FAULT":case "UNAVAILABLE":s.down+=c.count;break;default:s.unknown+=c.count;}}List<Station> result=new ArrayList<>(map.values());if(hasLocation())result.sort(Comparator.comparingDouble(this::distance));else result.sort(Comparator.comparing(s->s.name));return result;}
    void metric(String value,String label,String tint,String bg){LinearLayout card=column();pad(card,10,11);card.setBackground(shape(WHITE,bg,17,"#DCE9E3"));TextView n=text(value,26,tint,true);card.addView(n);card.addView(text(label,11,SUB,true));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(0,0,dp(metrics.getChildCount()<2?6:0),0);metrics.addView(card,lp);}
    String label(String status){switch(status){case "AVAILABLE":return "Disponible";case "CHARGING":return "Cargando";case "OCCUPIED":return "Ocupado";case "FAULT":return "En falla";case "UNAVAILABLE":return "No disponible";default:return "Sin confirmar";}}
    String tint(String status){if(status.equals("AVAILABLE"))return "#08794E";if(Occupation.busy(status))return "#9D600A";if(status.equals("FAULT")||status.equals("UNAVAILABLE"))return "#A63B42";return SUB;}
    String soft(String status){if(status.equals("AVAILABLE"))return "#E4F6EA";if(Occupation.busy(status))return "#FFF1DB";if(status.equals("FAULT")||status.equals("UNAVAILABLE"))return "#FBE9EB";return "#EAF0EE";}
    void stationCard(Station s){LinearLayout card=column();pad(card,15,14);card.setBackground(shape(WHITE,"#FAFDFC",22,"#DCE8E2"));card.setElevation(dp(1));LinearLayout titleRow=row();LinearLayout names=column();weight(titleRow,names);names.addView(text(s.name,19,INK,true));names.addView(text(s.address,12,SUB,false));if(hasLocation()){TextView d=text(String.format(Locale.US,"%.1f km",distance(s)),15,GREEN,true);pad(d,8,6);d.setBackground(shape("#E0F3EA","#E0F3EA",12,null));titleRow.addView(d);}card.addView(titleRow);space(card,11);
        LinearLayout summary=row();if(suspicious||error){summary.addView(text("Estado sin confirmar",13,SUB,true));}else{summary.addView(text(s.free+" libres",13,"#08794E",true));summary.addView(text("  ·  "+s.busy+" ocupados",13,"#9D600A",true));if(s.down>0)summary.addView(text("  ·  "+s.down+" no disp.",12,"#A63B42",true));if(s.unknown>0)summary.addView(text("  ·  "+s.unknown+" sin datos",12,SUB,true));}card.addView(summary);space(card,8);
        for(Connector c:s.groups){String st=status(c);LinearLayout line=column();pad(line,12,10);line.setBackground(shape(soft(st),soft(st),13,null));LinearLayout lr=row();String power=Double.isFinite(c.kw)&&c.kw>0?String.format(Locale.US," · %.0f kW",c.kw):"";weight(lr,text(c.count+" × "+c.type+power,14,INK,true));lr.addView(text(label(st),13,tint(st),true));line.addView(lr);
            if(Occupation.busy(st)){Occupation.State obs=states.get(c.id);if(obs!=null){space(line,5);line.addView(text(Occupation.minutes(obs)==0?"Ocupación detectada recién":Occupation.minutes(obs)+" min de ocupación observada",20,tint(st),true));line.addView(text("Grupo de conectores · inicio de carga desconocido",11,SUB,false));}}
            marginAdd(card,line,5);
        }
        marginAdd(list,card,10);
    }
    void render(){if(info==null)return;List<Station> all=stations();boolean fresh=!suspicious&&!error&&lastSuccess>0&&System.currentTimeMillis()-lastSuccess<=Occupation.MAX_GAP;String clock=lastSuccess>0?new java.text.SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(new Date(lastSuccess)):"—";
        info.setText(error?"Sin conexión con UTE · estados desconocidos":suspicious?"UTE informa toda la red ocupada · dato anómalo sin confirmar · "+clock:loading?(fresh?"Actualizando · última consulta "+clock:"Consultando datos de UTE…"):fresh?"● Datos UTE · "+all.size()+" estaciones · "+clock:"Sin datos recientes · tocá Actualizar");sync.setText(loading?"Consultando…":"Actualizar");gps.setText(hasLocation()?"Ubicación activa":"Mi ubicación");
        heading.setText(hasLocation()?"Puntos más cercanos":"Estaciones · activá ubicación");metrics.removeAllViews();int nearFree=0,nearBusy=0,nearDown=0;for(Station s:all){if(hasLocation()&&distance(s)>10)continue;nearFree+=s.free;nearBusy+=s.busy;nearDown+=s.down;}metric(fresh?""+nearFree:"—","Libres","#08794E","#E5F5EB");metric(fresh?""+nearBusy:"—","Ocupados","#9D600A","#FFF3DF");metric(fresh?""+nearDown:"—","No disponibles","#A63B42","#FBEAEC");
        filters.removeAllViews();String[] labels={"Todos","Disponibles","Ocupados","No disponibles"};for(int i=0;i<labels.length;i++){final int x=i;TextView chip=action(labels[i],filter==i?"#0C7765":"#E2EDE8",filter==i?WHITE:INK,()->{filter=x;limit=20;render();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.rightMargin=dp(7);filters.addView(chip,lp);}
        list.removeAllViews();list.addView(text((hasLocation()?"Indicadores a 10 km · distancia en línea recta":"Indicadores de toda la red · sin ubicación")+" · consulta cada minuto con la app abierta",12,SUB,false));space(list,9);
        int matching=0;for(Station s:all){if(filter==1&&s.free==0||filter==2&&s.busy==0||filter==3&&s.down==0)continue;if(matching++<limit)stationCard(s);}
        if(matching==0){LinearLayout empty=column();pad(empty,18,22);empty.setBackground(shape(WHITE,WHITE,18,"#DCE8E2"));empty.addView(text(error?"No se pudo consultar UTE":loading?"Buscando estaciones…":suspicious?"Disponibilidad sin confirmar":"No hay puntos para este filtro",17,INK,true));empty.addView(text(error?"Reintentá desde Actualizar. No mostramos disponibilidad inventada.":"Seleccioná Todos para ver el listado completo.",13,SUB,false));list.addView(empty);}
        if(matching>limit)list.addView(action("Ver más estaciones ("+(matching-limit)+")","#DCEFE7",GREEN,()->{limit+=20;render();}));
        space(list,12);list.addView(text("Fuente: mapa público UTE · 0.4.0 LAB. La ocupación es observada, no duración exacta de una sesión.",11,SUB,false));
    }
}
