package uy.electromovilidad.lab;

import android.Manifest;
import android.app.*;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.location.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

/** Native LAB dashboard. Catalogue is independent of live station status. */
public class MainActivity extends Activity {
    static final String INK="#163D3A", MUTED="#58716E", GREEN="#087B61", RED="#BC394F", AMBER="#B57915", GRAY="#748482", WHITE="#FFFFFF", BG="#EFF5F2";
    static final String MAP="https://movilidad.ute.com.uy/api/v1/station/status/map";
    static final ZoneId UY=ZoneId.of("America/Montevideo");
    static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm:ss").withZone(UY);
    final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService io=Executors.newFixedThreadPool(2);
    final ArrayList<Station> stations=new ArrayList<>();
    LinearLayout root,body,heroInfo; TextView refreshButton, statusText, locationButton; EditText search;
    LocationManager lm; Location location; Station selected; Detail detail; boolean active,loadingCatalogue,loadingDetail,preview;
    int selectionGeneration; String catalogueMessage="Consultando inventario público UTE…", detailMessage="Sin fuente de detalle autorizada";
    static class Station {
        String name,address; double lat=Double.NaN,lon=Double.NaN; int providerId=-1;
        final TreeMap<String,Integer> inventory=new TreeMap<>();
        Station(String n,String a){name=n;address=a;}
        int count(){int sum=0;for(int n:inventory.values())sum+=n;return sum;}
    }
    static class Group {
        String type; int kw,total,free,busy,down,unknown; final ArrayList<Long> starts=new ArrayList<>();
    }
    static class Detail {
        long sampled; boolean live; final ArrayList<Group> groups=new ArrayList<>();
        int total(){int n=0;for(Group g:groups)n+=g.total;return n;}
        int free(){int n=0;for(Group g:groups)n+=g.free;return n;}
        int busy(){int n=0;for(Group g:groups)n+=g.busy;return n;}
        int down(){int n=0;for(Group g:groups)n+=g.down;return n;}
        int unknown(){int n=0;for(Group g:groups)n+=g.unknown;return n;}
    }
    final Runnable tick=new Runnable(){public void run(){if(active){if(selected!=null&&!preview)refreshDetail(false);else if(selected==null)renderBody();ui.postDelayed(this,60000);}}};
    final LocationListener listener=new LocationListener(){public void onLocationChanged(Location l){location=l;if(selected==null)renderBody();}};
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    int c(String hex){return Color.parseColor(hex);}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    TextView text(String s,int size,String color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(c(color));t.setFontFeatureSettings("tnum");if(bold)t.setTypeface(Typeface.create("sans-serif-medium",0));t.setIncludeFontPadding(false);return t;}
    void pad(View v,int h,int vert){v.setPadding(dp(h),dp(vert),dp(h),dp(vert));}
    void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    void add(LinearLayout l,View v,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(bottom);l.addView(v,p);}
    void weight(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    void hgap(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(dp(n),1));}
    void line(LinearLayout l){View v=new View(this);v.setBackgroundColor(c("#E1E9E4"));l.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    TextView action(String s,String color,boolean primary,Runnable callback){TextView t=text(s,13,primary?WHITE:color,true);t.setGravity(Gravity.CENTER);pad(t,12,13);t.setMinHeight(dp(46));t.setBackground(new Finish(primary?color:"#FFFFFF",primary?"#0B4D45":"#E8F1ED",15));t.setOnClickListener(v->callback.run());t.setFocusable(true);return t;}
    LinearLayout card(){LinearLayout l=col();pad(l,15,15);l.setBackground(new Finish("#FFFFFF","#ECF3EF",21));l.setElevation(dp(2));return l;}
    @Override public void onCreate(Bundle state){super.onCreate(state);lm=(LocationManager)getSystemService(LOCATION_SERVICE);
        getWindow().setStatusBarColor(c(BG));getWindow().setNavigationBarColor(c(BG));getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=col();pad(root,15,15);root.setBackgroundColor(c(BG));scroll.addView(root);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets a=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);return in;});
        LinearLayout top=row();top.addView(new Jewel(this,GREEN,0),new LinearLayout.LayoutParams(dp(42),dp(42)));hgap(top,10);LinearLayout brand=col();weight(top,brand);brand.addView(text("ELECTROMOVILIDAD",19,INK,true));gap(brand,4);brand.addView(text("Uruguay · 0.5.0 LAB",11,MUTED,false));top.addView(action("Fuente",GREEN,false,this::configure));add(root,top,14);
        LinearLayout hero=col();hero.setBackground(new Finish("#123B43","#0B7864",24));pad(hero,16,15);
        hero.addView(text("ENERGÍA EN MOVIMIENTO",11,"#C6F4DB",true));
        gap(hero,5);hero.addView(text("Tu próxima recarga",25,WHITE,true));hero.addView(new Hero(this),new LinearLayout.LayoutParams(-1,dp(105)));
        statusText=text(catalogueMessage,12,"#E5F6EB",false);hero.addView(statusText);gap(hero,9);
        LinearLayout actions=row();locationButton=action("Mi ubicación",GREEN,false,this::locate);refreshButton=action("Actualizar",GREEN,true,()->{if(selected==null)loadCatalogue();else if(!preview)refreshDetail(true);});weight(actions,locationButton);hgap(actions,8);weight(actions,refreshButton);hero.addView(actions);add(root,hero,13);
        body=col();root.addView(body);
        Station barradas=new Station("Plaza Paul Harris","Barradas y Av. Italia");barradas.providerId=226;barradas.inventory.put("CCS2 · 60 kW",16);barradas.inventory.put("CCS2 · 90 kW",2);stations.add(barradas);
        renderBody();loadCatalogue();
    }
    @Override protected void onStart(){super.onStart();active=true;ui.postDelayed(tick,60000);if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)locate();}
    @Override protected void onStop(){active=false;ui.removeCallbacks(tick);try{lm.removeUpdates(listener);}catch(Exception ignored){}super.onStop();}
    @Override protected void onDestroy(){selectionGeneration++;io.shutdownNow();super.onDestroy();}
    void locate(){if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},10);return;}try{for(String p:lm.getProviders(true)){Location l=lm.getLastKnownLocation(p);if(l!=null&&(location==null||l.getTime()>location.getTime()))location=l;if(p.equals(LocationManager.GPS_PROVIDER)||p.equals(LocationManager.NETWORK_PROVIDER))lm.requestLocationUpdates(p,30000,40,listener);}}catch(Exception ignored){}renderBody();}
    @Override public void onRequestPermissionsResult(int req,String[] permissions,int[] result){super.onRequestPermissionsResult(req,permissions,result);if(req==10&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)locate();}
    boolean hasLoc(){return location!=null&&System.currentTimeMillis()-location.getTime()<300000;}
    double distance(Station s){return hasLoc()&&Double.isFinite(s.lat)&&Double.isFinite(s.lon)?Occupation.distance(location.getLatitude(),location.getLongitude(),s.lat,s.lon):Double.POSITIVE_INFINITY;}
    static String read(String url,boolean ute)throws Exception{
        URL parsed=new URL(url);if(!"https".equals(parsed.getProtocol())||parsed.getUserInfo()!=null)throw new IOException("Se requiere HTTPS");
        HttpURLConnection conn=(HttpURLConnection)parsed.openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(12000);conn.setReadTimeout(20000);conn.setUseCaches(false);conn.setRequestProperty("Accept","application/json");conn.setRequestProperty("Cache-Control","no-cache");conn.setRequestProperty("User-Agent","Electromovilidad-LAB/0.5");if(ute)conn.setRequestProperty("uniqueKeyUser","nginx");
        try{int status=conn.getResponseCode();if(status!=200)throw new IOException("HTTP "+status);ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>4000000)throw new IOException("Respuesta demasiado grande");out.write(b,0,n);}}return out.toString("UTF-8");}finally{conn.disconnect();}
    }
    void loadCatalogue(){if(loadingCatalogue)return;loadingCatalogue=true;catalogueMessage="Consultando inventario público UTE…";renderBody();io.execute(()->{try{
        JSONObject j=new JSONObject(read(MAP,true));if(!j.optBoolean("success"))throw new IOException("Respuesta inválida");JSONArray data=j.getJSONArray("data");ArrayList<Station> out=new ArrayList<>();
        for(int i=0;i<data.length();i++){JSONObject s=data.getJSONObject(i);String name=s.getString("name");Station a=new Station(name,s.optString("address",""));a.lat=s.optDouble("lat",Double.NaN);a.lon=s.optDouble("lng",Double.NaN);if(name.toLowerCase(Locale.ROOT).contains("paul harris"))a.providerId=226;
            JSONArray gs=s.optJSONArray("connectorStatusAcc");if(gs!=null)for(int k=0;k<gs.length();k++){JSONObject g=gs.getJSONObject(k);int count=g.optInt("count",0);if(count<=0)continue;String key=g.optString("type","Conector")+" · "+Math.round(g.optDouble("power",0))+" kW";a.inventory.put(key,a.inventory.getOrDefault(key,0)+count);}out.add(a);}
        if(out.isEmpty())throw new IOException("Inventario vacío");ui.post(()->{if(isDestroyed())return;stations.clear();stations.addAll(out);loadingCatalogue=false;catalogueMessage=out.size()+" estaciones · inventario UTE, no disponibilidad";if(selected==null)renderBody();});
        }catch(Exception e){ui.post(()->{if(isDestroyed())return;loadingCatalogue=false;catalogueMessage="Inventario UTE no actualizado · catálogo local limitado";renderBody();});}});}
    String endpoint(){return getPreferences(0).getString("authorizedEndpoint","");}
    void configure(){LinearLayout layout=col();pad(layout,20,12);layout.addView(text("Proveedor de detalle autorizado",16,INK,true));gap(layout,8);layout.addView(text("URL HTTPS de solo lectura que permita reutilización. Use {id} para Barradas (226) o {name} para el nombre de la estación. No se incluyen claves de otros servicios.",13,MUTED,false));gap(layout,8);EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);e.setHint("https://…/{id}");e.setText(endpoint());layout.addView(e);
        new AlertDialog.Builder(this).setTitle("Fuente de datos · LAB").setView(layout).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{String url=e.getText().toString().trim();if(!url.isEmpty()&&(!url.startsWith("https://")||!(url.contains("{id}")||url.contains("{name}")))){Toast.makeText(this,"URL HTTPS con {id} o {name} requerida",Toast.LENGTH_LONG).show();return;}getPreferences(0).edit().putString("authorizedEndpoint",url).apply();selectionGeneration++;loadingDetail=false;detail=null;detailMessage=url.isEmpty()?"Sin fuente de detalle autorizada":"Fuente configurada · consulta pendiente";if(selected!=null&&!preview)refreshDetail(true);else renderBody();}).show();
    }
    void select(Station a){selected=a;selectionGeneration++;preview=false;detail=null;loadingDetail=false;detailMessage="Sin fuente de detalle autorizada";renderBody();refreshDetail(true);}
    void back(){selectionGeneration++;selected=null;detail=null;preview=false;loadingDetail=false;renderBody();}
    @Override public void onBackPressed(){if(selected!=null)back();else super.onBackPressed();}
    void refreshDetail(boolean manual){if(selected==null||preview||loadingDetail)return;String template=endpoint();if(template.isEmpty()){detail=null;detailMessage="Detalle en vivo no habilitado · acceso autorizado pendiente";renderBody();return;}
        Station a=selected;if(template.contains("{id}")&&a.providerId<0){detail=null;detailMessage="Identificador no disponible para este proveedor";renderBody();return;}
        loadingDetail=true;final int gen=selectionGeneration;detailMessage="Consultando estado y tiempos…";renderBody();
        io.execute(()->{try{String url=template.replace("{id}",String.valueOf(a.providerId)).replace("{name}",URLEncoder.encode(a.name,"UTF-8"));Detail next=parseDetail(new JSONObject(read(url,false)),a.providerId,System.currentTimeMillis());ui.post(()->{if(isDestroyed()||gen!=selectionGeneration)return;loadingDetail=false;detail=next;detailMessage=next.live?"Detalle actualizado":"Datos anteriores o incompletos · estados ocultos";renderBody();});}catch(Exception e){ui.post(()->{if(isDestroyed()||gen!=selectionGeneration)return;loadingDetail=false;detail=null;detailMessage="No se pudo actualizar el detalle"+(e.getMessage()!=null&&e.getMessage().startsWith("HTTP ")?" · "+e.getMessage():"");renderBody();});}});
    }
    static Detail parseDetail(JSONObject j,int expected,long now)throws Exception{
        if(expected>=0&&j.optInt("estacion_id",-1)!=expected)throw new IOException("Estación incorrecta");
        Detail d=new Detail();d.sampled=Instant.parse(j.getString("conectores_consultados_en")).toEpochMilli();d.live="en_vivo".equals(j.optString("fuente"))&&j.isNull("aviso")&&LiveRules.fresh(d.sampled,now)&&j.optLong("antiguedad_s",Long.MAX_VALUE)<=120;
        JSONArray arr=j.getJSONArray("conectores");if(arr.length()==0)throw new IOException("Sin conectores");
        for(int i=0;i<arr.length();i++){JSONObject x=arr.getJSONObject(i);Group g=new Group();g.type=x.getString("tipo");g.kw=x.getInt("potencia_kw");g.total=x.getInt("cantidad");g.free=x.getInt("disponibles");g.busy=x.getInt("cargando");int no=x.getInt("no_disponible"),sin=x.getInt("sin_comunicacion");if(no<0||sin<0)throw new IOException("Estados inválidos");g.down=no+sin;g.unknown=x.getInt("desconocidos");
            if(!LiveRules.counts(g.total,g.free,g.busy,g.down,g.unknown))throw new IOException("Conteos inconsistentes");JSONArray times=x.optJSONArray("ocupados_desde");if(times!=null)for(int k=0;k<times.length();k++){try{long t=OffsetDateTime.parse(times.getString(k)).toInstant().toEpochMilli();if(LiveRules.validStart(t,d.sampled))g.starts.add(t);}catch(Exception ignored){}}
            Collections.sort(g.starts);if(g.starts.size()>g.busy)throw new IOException("Sesiones inconsistentes");d.groups.add(g);}
        return d;
    }
    void renderBody(){if(body==null)return;body.removeAllViews();statusText.setText(selected==null?catalogueMessage:preview?"Vista de diseño · registro histórico":detailMessage);locationButton.setText(hasLoc()?"Ubicación activa":"Mi ubicación");refreshButton.setText(loadingCatalogue||loadingDetail?"Consultando…":"Actualizar");refreshButton.setEnabled(!loadingCatalogue&&!loadingDetail&&!preview);
        if(selected==null){renderCatalogue();return;}renderStation();}
    void renderCatalogue(){
        body.addView(text("Estaciones cercanas",22,INK,true));gap(body,5);body.addView(text("Elegí una estación para consultar su detalle. El inventario no indica disponibilidad.",12,MUTED,false));gap(body,12);
        search=new EditText(this);search.setSingleLine(true);search.setHint("Buscar estación o dirección");search.setTextSize(15);pad(search,13,11);search.setBackground(new Finish(WHITE,"#E8F2EC",15));add(body,search,10);
        LinearLayout items=col();body.addView(items);Runnable fill=()->{items.removeAllViews();ArrayList<Station> sorted=new ArrayList<>(stations);sorted.sort(Comparator.comparingDouble(this::distance).thenComparing(a->a.name));String q=search.getText().toString().toLowerCase(Locale.ROOT);int count=0;for(Station a:sorted){if(!(a.name+" "+a.address).toLowerCase(Locale.ROOT).contains(q))continue;if(count++>=100)break;LinearLayout k=card();LinearLayout r=row();r.addView(new Jewel(this,GREEN,0),new LinearLayout.LayoutParams(dp(37),dp(37)));hgap(r,9);LinearLayout desc=col();weight(r,desc);desc.addView(text(a.name,17,INK,true));gap(desc,4);desc.addView(text(a.address,12,MUTED,false));if(Double.isFinite(distance(a)))r.addView(text(String.format(Locale.US,"%.1f km",distance(a)),13,GREEN,true));k.addView(r);gap(k,9);k.addView(text(a.count()+" conectores · "+String.join(" / ",a.inventory.keySet()),12,MUTED,false));gap(k,8);k.addView(action("Ver disponibilidad y tiempos",GREEN,false,()->select(a)));add(items,k,10);}if(count==0)items.addView(text("No hay estaciones para esta búsqueda",14,MUTED,false));};search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){fill.run();}public void afterTextChanged(Editable e){}});fill.run();
        add(body,action("Vista de diseño · Barradas (histórica)",GREEN,false,this::showPreview),10);body.addView(text("LAB: no se presentan estados del mapa agrupado como disponibilidad confirmada.",11,MUTED,false));
    }
    void showPreview(){Station a=new Station("Plaza Paul Harris","Barradas y Av. Italia");a.providerId=226;selected=a;selectionGeneration++;loadingDetail=false;preview=true;detail=new Detail();detail.sampled=Instant.parse("2026-12-17T21:30:34Z").toEpochMilli();detail.live=false;Group g=new Group();g.type="CCS2";g.kw=90;g.total=2;g.free=1;g.busy=1;g.starts.add(OffsetDateTime.parse("2026-12-17T17:56:50-03:00").toInstant().toEpochMilli());detail.groups.add(g);Group h=new Group();h.type="CCS2";h.kw=60;h.total=16;h.free=5;h.busy=9;h.down=2;for(String s:new String[]{"17:50:01","17:53:29","18:02:19","18:07:23","18:07:45","18:08:15","18:16:35","18:16:47","18:18:53"})h.starts.add(OffsetDateTime.parse("2026-12-17T"+s+"-03:00").toInstant().toEpochMilli());detail.groups.add(h);renderBody();}
    void renderStation(){add(body,action("‹ Estaciones",GREEN,false,this::back),10);body.addView(text(selected.name,24,INK,true));gap(body,5);body.addView(text(selected.address,13,MUTED,false));gap(body,12);
        boolean valid=detail!=null&&(preview||detail.live&&LiveRules.fresh(detail.sampled,System.currentTimeMillis()));
        LinearLayout label=card();label.addView(text(preview?"REGISTRO HISTÓRICO · NO ES EN VIVO":valid?"DETALLE EN VIVO":"ESTADO ACTUAL SIN CONFIRMAR",12,preview?AMBER:valid?GREEN:GRAY,true));gap(label,6);label.addView(text(preview?"Consulta registrada el 17/12/2026 a las 18:30:34. Vista de diseño únicamente.":valid?"Dato de "+CLOCK.format(Instant.ofEpochMilli(detail.sampled))+" · duración al momento de la consulta":detailMessage,13,MUTED,false));add(body,label,12);
        LinearLayout metrics=row();metric(metrics,valid?detail.free():-1,"Libres",GREEN,0);hgap(metrics,6);metric(metrics,valid?detail.busy():-1,"Cargando",RED,1);hgap(metrics,6);metric(metrics,valid?detail.down():-1,"No disp.",AMBER,2);add(body,metrics,12);
        if(!valid){LinearLayout k=card();k.addView(text("Conectores instalados",17,INK,true));gap(k,8);for(Map.Entry<String,Integer> e:selected.inventory.entrySet()){k.addView(text(e.getValue()+" × "+e.getKey(),14,MUTED,false));gap(k,6);}k.addView(text("No hay una lectura actual verificada. No se muestran cantidades libres ni minutos estimados.",13,MUTED,false));add(body,k,12);return;}
        LinearLayout panel=card();panel.addView(text("Panorama de la estación",18,INK,true));gap(panel,6);panel.addView(text(detail.total()+" conectores · "+detail.unknown()+" sin confirmar",12,MUTED,false));gap(panel,9);panel.addView(new DotGrid(this,detail),new LinearLayout.LayoutParams(-1,dp(26*((detail.total()+7)/8)+14)));gap(panel,9);panel.addView(text("Verde: libre · Rojo: cargando · Ámbar: no disponible · Gris: sin confirmar",11,MUTED,false));add(body,panel,12);
        for(Group g:detail.groups){LinearLayout k=card();k.addView(text(g.type+" · "+g.kw+" kW",19,INK,true));gap(k,5);k.addView(text(g.total+" conectores · "+g.free+" libres · "+g.busy+" cargando · "+g.down+" no disp.",12,MUTED,false));gap(k,10);for(int i=0;i<g.free;i++)stateRow(k,"Disponible","Conector libre",GREEN,0,"");for(long start:g.starts)stateRow(k,"Cargando","Desde "+CLOCK.format(Instant.ofEpochMilli(start)),RED,1,LiveRules.minutes(start,detail.sampled)+" min");for(int i=g.starts.size();i<g.busy;i++)stateRow(k,"Cargando","Inicio no informado",RED,1,"—");for(int i=0;i<g.down;i++)stateRow(k,"No disponible","Falla o sin comunicación",AMBER,2,"");for(int i=0;i<g.unknown;i++)stateRow(k,"Sin confirmar","No hay dato de estado",GRAY,3,"");add(body,k,12);}
        body.addView(text("Sesiones agrupadas por tipo y potencia; no identifican el conector físico. No se estima el tiempo restante.",11,MUTED,false));
    }
    void metric(LinearLayout parent,int n,String label,String color,int icon){LinearLayout k=col();k.setGravity(Gravity.CENTER);pad(k,4,11);k.setBackground(new Finish(WHITE,"#E6EFEB",18));k.setElevation(dp(2));Jewel j=new Jewel(this,n<0?GRAY:color,icon);k.addView(j,new LinearLayout.LayoutParams(dp(34),dp(34)));gap(k,6);k.addView(text(n<0?"—":String.valueOf(n),28,n<0?GRAY:color,true));gap(k,5);k.addView(text(label,11,MUTED,true));weight(parent,k);}
    void stateRow(LinearLayout parent,String name,String desc,String color,int icon,String elapsed){LinearLayout r=row();pad(r,8,9);r.setBackground(new Finish(WHITE,"#EDF3EF",13));r.addView(new Jewel(this,color,icon),new LinearLayout.LayoutParams(dp(37),dp(37)));hgap(r,9);LinearLayout t=col();weight(r,t);t.addView(text(name,14,INK,true));gap(t,4);t.addView(text(desc,11,MUTED,false));if(!elapsed.isEmpty()){LinearLayout time=row();time.addView(new ClockFace(this,color),new LinearLayout.LayoutParams(dp(22),dp(22)));hgap(time,5);time.addView(text(elapsed,17,color,true));r.addView(time);}add(parent,r,5);}
    // Drawn vector finishes: fine grain, edge light, radial gemstone sheen and engraved symbols.
    final class Finish extends Drawable {
        final Paint p=new Paint(3);final int a,b;final float radius;Finish(String start,String end,int r){a=c(start);b=c(end);radius=dp(r);}
        @Override public void draw(Canvas canvas){RectF r=new RectF(getBounds());Path clip=new Path();clip.addRoundRect(r,radius,radius,Path.Direction.CW);canvas.save();canvas.clipPath(clip);p.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,new int[]{a,blend(a,b,.28f),b},null,Shader.TileMode.CLAMP));canvas.drawRect(r,p);p.setShader(null);p.setColor(0x20FFFFFF);canvas.drawOval(r.left-r.width()*.3f,r.top-r.height()*.55f,r.right+r.width()*.15f,r.top+r.height()*.42f,p);p.setColor(0x10000000);Random rng=new Random(45);int count=Math.min(1800,(int)(r.width()*r.height()/130));for(int i=0;i<count;i++){float x=r.left+rng.nextFloat()*r.width(),y=r.top+rng.nextFloat()*r.height();canvas.drawCircle(x,y,.55f,p);}canvas.restore();p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(0x406F9A90);r.inset(dp(.5f),dp(.5f));canvas.drawRoundRect(r,radius,radius,p);p.setStyle(Paint.Style.FILL);}
        public void setAlpha(int a){}public void setColorFilter(ColorFilter f){}public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static int blend(int a,int b,float t){return Color.rgb((int)(Color.red(a)*(1-t)+Color.red(b)*t),(int)(Color.green(a)*(1-t)+Color.green(b)*t),(int)(Color.blue(a)*(1-t)+Color.blue(b)*t));}
    class Jewel extends View{final Paint p=new Paint(3);final int color,icon;Jewel(Context ctx,String col,int i){super(ctx);color=c(col);icon=i;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}protected void onDraw(Canvas x){float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2,r=Math.min(w,h)*.43f;p.setShader(new RadialGradient(cx-r*.35f,cy-r*.45f,r*1.6f,new int[]{blend(color,Color.WHITE,.62f),color,blend(color,Color.BLACK,.40f)},new float[]{0,.52f,1},Shader.TileMode.CLAMP));x.drawCircle(cx,cy,r,p);p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(r*.055f);p.setColor(0xBFFFFFFF);x.drawCircle(cx,cy,r*.89f,p);p.setStyle(Paint.Style.FILL);p.setColor(0x36FFFFFF);x.drawOval(cx-r*.57f,cy-r*.73f,cx+r*.43f,cy-r*.16f,p);p.setColor(Color.WHITE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(r*.16f);if(icon==0){p.setStyle(Paint.Style.STROKE);Path a=new Path();a.moveTo(cx-r*.42f,cy);a.lineTo(cx-r*.1f,cy+r*.3f);a.lineTo(cx+r*.45f,cy-r*.36f);x.drawPath(a,p);p.setStyle(Paint.Style.FILL);}else if(icon==1){Path a=new Path();a.moveTo(cx+r*.1f,cy-r*.6f);a.lineTo(cx-r*.44f,cy+r*.07f);a.lineTo(cx-r*.03f,cy+r*.07f);a.lineTo(cx-r*.13f,cy+r*.59f);a.lineTo(cx+r*.48f,cy-r*.1f);a.lineTo(cx+r*.08f,cy-r*.1f);a.close();x.drawPath(a,p);}else if(icon==2){x.drawRoundRect(cx-r*.08f,cy-r*.5f,cx+r*.08f,cy+r*.12f,r*.08f,r*.08f,p);x.drawCircle(cx,cy+r*.37f,r*.09f,p);}else{x.drawCircle(cx,cy,r*.13f,p);}}}
    class ClockFace extends View{final Paint p=new Paint(3);final int color;ClockFace(Context ctx,String s){super(ctx);color=c(s);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}protected void onDraw(Canvas canvas){float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.82f;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1.5f));p.setStrokeCap(Paint.Cap.ROUND);p.setColor(color);canvas.drawCircle(x,y,r,p);canvas.drawLine(x,y,x,y-r*.58f,p);canvas.drawLine(x,y,x+r*.43f,y+r*.24f,p);p.setStyle(Paint.Style.FILL);canvas.drawCircle(x,y,dp(1.2f),p);}}
    class DotGrid extends View{final Detail detail;final Paint p=new Paint(3);DotGrid(Context c,Detail d){super(c);detail=d;setContentDescription("Distribución de estados por grupo de potencia");}protected void onDraw(Canvas canvas){int i=0;float cell=getWidth()/8f,r=Math.min(cell*.34f,dp(10));for(Group g:detail.groups){for(int k=0;k<g.total;k++){int color=c(k<g.free?GREEN:k<g.free+g.busy?RED:k<g.free+g.busy+g.down?AMBER:GRAY);float x=(i%8+.5f)*cell,y=dp(14)+(i/8)*dp(26);p.setShader(new RadialGradient(x-r*.35f,y-r*.4f,r*1.6f,new int[]{blend(color,Color.WHITE,.6f),color,blend(color,Color.BLACK,.35f)},null,Shader.TileMode.CLAMP));canvas.drawCircle(x,y,r,p);p.setShader(null);p.setColor(0xAFFFFFFF);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(.7f));canvas.drawCircle(x,y,r*.87f,p);p.setStyle(Paint.Style.FILL);i++;}}}}
    class Hero extends View{final Paint p=new Paint(3);Hero(Context ctx){super(ctx);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}protected void onDraw(Canvas canvas){canvas.save();canvas.scale(getWidth()/320f,getHeight()/105f);p.setShader(new LinearGradient(0,0,320,105,new int[]{0x0023D5BA,0x5552D5C4,0x0076F2CB},null,Shader.TileMode.CLAMP));canvas.drawRoundRect(0,8,320,99,16,16,p);p.setShader(null);p.setColor(0x226FFFE6);for(int i=0;i<6;i++)canvas.drawOval(-55+i*18,76-i*7,320+i*11,111-i*5,p);
        p.setShader(new LinearGradient(244,7,285,88,new int[]{0xFFE3F4E9,0xFF73B9A8,0xFF195B54},null,Shader.TileMode.CLAMP));canvas.drawRoundRect(248,7,287,91,7,7,p);p.setShader(null);p.setColor(0xFF143F40);canvas.drawRoundRect(254,15,281,38,4,4,p);p.setColor(0xFF87E5BD);canvas.drawRoundRect(258,20,277,29,2,2,p);p.setColor(0xFFA5F8D2);p.setStrokeWidth(3);p.setStyle(Paint.Style.STROKE);Path cable=new Path();cable.moveTo(285,30);cable.cubicTo(315,34,317,95,275,94);cable.lineTo(205,94);cable.lineTo(205,77);canvas.drawPath(cable,p);p.setStyle(Paint.Style.FILL);
        Path car=new Path();car.moveTo(15,70);car.lineTo(37,64);car.lineTo(61,42);car.quadTo(70,34,84,34);car.lineTo(148,34);car.quadTo(159,34,171,45);car.lineTo(190,63);car.lineTo(212,68);car.quadTo(225,74,224,85);car.lineTo(211,91);car.lineTo(22,91);car.quadTo(13,86,15,70);p.setShader(new LinearGradient(10,36,220,93,new int[]{0xFFEDF9F1,0xFFB6D4C9,0xFF548C80},null,Shader.TileMode.CLAMP));canvas.drawPath(car,p);p.setShader(null);p.setColor(0xFF3C7779);Path windows=new Path();windows.moveTo(50,62);windows.lineTo(73,42);windows.lineTo(110,42);windows.lineTo(110,62);windows.close();windows.moveTo(116,42);windows.lineTo(147,42);windows.lineTo(173,62);windows.lineTo(116,62);windows.close();canvas.drawPath(windows,p);for(int x:new int[]{54,181}){p.setColor(0xFF193536);canvas.drawCircle(x,87,13,p);p.setColor(0xFF8DB7AD);canvas.drawCircle(x,87,7,p);}p.setColor(0xFFEEFAD3);canvas.drawRoundRect(192,68,216,72,2,2,p);canvas.restore();}}
}
