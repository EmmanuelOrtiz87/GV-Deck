package app.gentlevanguard.deck;

import android.app.KeyguardManager;
import android.os.*;
import org.json.*;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;

/** Stream metadata from the paired LAN origin. Only subscriptions can reconnect. */
final class BoardTransport {
    interface Listener {
        void catalog(String folder, JSONArray entries);
        void result(boolean ok);
        void offline(String message);
    }
    private final android.content.Context app;
    private final android.net.Network network;
    private volatile String origin;
    private final Listener listener;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService reader=Executors.newSingleThreadExecutor();
    private final ExecutorService writer=Executors.newSingleThreadExecutor();
    private volatile int epoch;
    private volatile boolean closed;
    private volatile HttpsURLConnection stream;
    private boolean busy, offline;
    private String folder, client;
    private JSONArray entries;

    BoardTransport(android.app.Activity app,String origin,Listener listener) {
        this(app,origin,listener,null);
    }

    private BoardTransport(android.content.Context app,String origin,Listener listener,android.net.Network network) {
        this.network=network;
        this.app=app;
        this.origin=origin;
        this.listener=listener;
    }

    // A scheduled read is bound to the Wi-Fi network selected by Android. It has
    // no activity, listener, subscription, refresh-token flow or command input.
    static JSONObject snapshot(android.content.Context app,android.net.Network network) throws IOException, JSONException {
        if(network==null) throw new IOException();
        BoardTransport client=new BoardTransport(app,PcSession.origin(app),null,network);
        try { return client.live(null); }
        finally { client.close(); }
    }

    String route(){return origin;}
    void follow(String route){
        if(listener==null && network==null && route!=null) origin=route;
    }
    void start() { start(null); }
    void start(String resumeFolder) { subscribe(resumeFolder,false); }
    void select(String id) { subscribe(id,true); }
    void close() {
        closed=true;
        epoch++;
        disconnect();
        reader.shutdownNow();
        writer.shutdownNow();
    }
    private void disconnect() {
        HttpsURLConnection old=stream;
        if(old!=null) new Thread(old::disconnect,"Deck-close").start();
    }
    private boolean active(int n) { return !closed && epoch==n; }

    // Only the paired LAN endpoint can receive these calls. Never retry a command.
    JSONObject live(String action) throws IOException, JSONException {
        boolean control=action!=null;
        JSONObject request=new JSONObject();
        if(control) {
            if(app.getSystemService(KeyguardManager.class).isKeyguardLocked()
                || !app.getSystemService(PowerManager.class).isInteractive()) throw new IOException();
            request.put("id","media").put("action",action);
        }
        HttpsURLConnection c=open(!control?"/api/gv-live":"/api/gv-media",request,epoch,false);
        try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))) {
            StringBuilder body=new StringBuilder();
            char[] buf=new char[2048];
            int count;
            while((count=in.read(buf))!=-1) {
                if(body.length()+count>65536) throw new IOException();
                body.append(buf,0,count);
            }
            JSONObject data=new JSONObject(body.toString());
            if(!control && !closed && network==null) StatusWidget.publish(app.getApplicationContext(),data);
            return data;
        } finally { c.disconnect(); }
    }

    void report(JSONObject data, java.util.function.Consumer<String> callback){
        if(closed)return;
        int n=epoch;
        writer.execute(()->{
            String action="";
            HttpsURLConnection c=null;
            try {
                c=open("/api/gv-phone/panel",data,n,false);
                try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
                    action=new JSONObject(in.readLine()).optString("operation","");
                }
            } catch(IOException | JSONException | RuntimeException unavailable){
                // A failed poll must never replay a command.
            } finally { if(c!=null)c.disconnect(); }
            String result=action;
            main.post(()->callback.accept(active(n)?result:""));
        });
    }

    JSONObject exchange(JSONObject message) throws Exception {
        HttpsURLConnection c=open("/api/gv-studio",message,epoch,false);
        try(InputStream input=c.getInputStream(); ByteArrayOutputStream buffer=new ByteArrayOutputStream()){
            byte[] bytes=new byte[16384];
            for(int n;(n=input.read(bytes))!=-1;){
                if(buffer.size()+n>12582912)throw new IOException();
                buffer.write(bytes,0,n);
            }
            return new JSONObject(buffer.toString("UTF-8"));
        }finally{c.disconnect();}
    }

    static final class LoginRequired extends IOException {}
    private HttpsURLConnection open(String path,JSONObject body,int n,boolean watch) throws IOException {
        if(!PcSession.linked(app))throw new LoginRequired();
        String route=origin;
        String pin=PcSession.fingerprint(app);
        URL url=new URL(route+path);
        HttpsURLConnection c=PcSession.request(app,route,url,network);
        if(watch) stream=c;
        try {
            c.setConnectTimeout(4500);
            c.setReadTimeout(11000);
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setRequestMethod("POST");
            c.setRequestProperty("Content-Type","application/json");
            c.setRequestProperty("Accept-Encoding","identity");
            c.setDoOutput(true);
            byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(bytes.length);
            if(!active(n)) throw new InterruptedIOException();
            try(OutputStream out=c.getOutputStream()) {
                if(!active(n) || !route.equals(origin)) throw new InterruptedIOException();
                out.write(bytes);
            }
            int code=c.getResponseCode();
            if(code==401 || code==403) throw new LoginRequired();
            if(code!=200) throw new IOException();
            if(watch && active(n))PcSession.remember(app,route,pin);
            return c;
        } catch(IOException | RuntimeException e) {
            c.disconnect();
            throw e;
        }
    }

    private synchronized void subscribe(String id,boolean manual) {
        if(closed) return;
        int n=++epoch;
        entries=null;
        disconnect();
        reader.execute(()->{
            String current=id;
            boolean discover=false;
            boolean report=manual;
            while(active(n)) {
                boolean login=false,certificate=false;
                try {
                    JSONObject body=new JSONObject().put("folder",current==null ? JSONObject.NULL : current)
                        .put("manual",report).put("artwork",app instanceof DeckActivity);
                    HttpsURLConnection c=open("/api/gv-board",body,n,true);
                    try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))) {
                        String line;
                        while(active(n) && (line=in.readLine())!=null) {
                            if(line.isEmpty()) continue;
                            JSONObject frame=new JSONObject(line);
                            String next=frame.getString("folder"), owner=frame.getString("client");
                            JSONArray keys=frame.getJSONArray("entries");
                            JSONObject art=frame.optJSONObject("art");
                            java.util.Map<String,android.graphics.Bitmap> loaded=new java.util.HashMap<>();
                            if(art!=null) for(java.util.Iterator<String> it=art.keys();it.hasNext() && loaded.size()<48;){
                                String ref=it.next(), encoded=art.optString(ref,"");
                                if(encoded.length()>44000)continue;
                                try{
                                    byte[] bytes=android.util.Base64.decode(encoded,0);
                                    android.graphics.BitmapFactory.Options opt=new android.graphics.BitmapFactory.Options();
                                    opt.inJustDecodeBounds=true;
                                    android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
                                    if(opt.outWidth<=0 || opt.outHeight<=0 || opt.outWidth>256 || opt.outHeight>256)continue;
                                    loaded.put(ref,android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length));
                                }catch(IllegalArgumentException malformed){ /* retain fallback */ }
                            }
                            current=next;
                            discover=false;
                            report=false;
                            main.post(()->{
                                if(!active(n)) return;
                                offline=false;
                                folder=next;
                                client=owner;
                                icons=loaded;
                                entries=keys;
                                listener.catalog(next,keys);
                            });
                        }
                    }
                } catch(LoginRequired e) { login=true; }
                catch(javax.net.ssl.SSLException invalid){certificate=Connections.identityFailure(invalid);}
                catch(IOException | JSONException | RuntimeException e) { /* reconnect read-only stream */ }
                finally {
                    if(stream!=null) stream.disconnect();
                    stream=null;
                }
                if(!active(n)) return;
                String message=login ? "Sesión vencida · Volvé a vincular" : certificate ? "Certificado distinto · Revisá la PC" :
                    Connections.USB.equals(origin) ? "USB · Revisá Conectar USB en Windows" : "Wi-Fi · Buscando la PC…";
                boolean terminal=login || certificate;
                main.post(()->{
                    if(!active(n) || (offline && !terminal)) return;
                    entries=null;
                    offline=true;
                    listener.offline(message);
                });
                if(login || app instanceof WidgetPress || !app.getSharedPreferences("deck",0).getBoolean("retry",true)) return;
                if(certificate || !PcSession.linked(app)) return;
                // Only retry the read subscription. A route never receives a queued button press.
                boolean auto=app.getSharedPreferences("deck",0).getBoolean("switchRoute",true);
                String candidate=origin;
                if(auto && !Connections.USB.equals(origin)){
                    candidate=Connections.USB;
                }else if(auto || !Connections.USB.equals(origin)){
                    String lan=PcSession.origin(app);
                    String found=discover || !auto || lan.isEmpty() || Connections.USB.equals(lan)
                        ? Discovery.find(app,lan) : null;
                    discover=!discover;
                    if(found!=null) candidate=found;
                    else if(lan.startsWith("https://")) candidate=lan;
                }
                if(!active(n)) return;
                if(!candidate.equals(origin)){
                    synchronized(this){ if(!active(n)) return; origin=candidate; }
                }
                try { Thread.sleep(auto?750:2200); }
                catch(InterruptedException e) { Thread.currentThread().interrupt(); return; }
            }
        });
    }

    private boolean pinned(String key,String digest) {
        if(app instanceof DeckActivity && digest.equals(app.getSharedPreferences("boardStyles",0)
                .getString(BoardDesign.permission(PcSession.fingerprint(app),key),null))) return true;
        if(!(app instanceof WidgetPress) && !digest.equals(app.getSharedPreferences("boardStyles",0).getString("direct:"+key,null))) return false;
        String[] keys=app.getResources().getStringArray(R.array.keys);
        String[] pins=app.getResources().getStringArray(R.array.digests);
        for(int i=0;i<keys.length && i<pins.length;i++)
            if(key.equals(keys[i]) && digest.equals(pins[i]) && WidgetPress.allowed(app,i+1)) return true;
        return false;
    }

    private java.util.Map<String,android.graphics.Bitmap> icons=java.util.Collections.emptyMap();
    android.graphics.Bitmap icon(String id){return icons.get(id);}
    void previewClose(java.util.function.Consumer<JSONObject> callback){
        int n=epoch;
        writer.execute(()->{
            JSONObject value=null;
            HttpsURLConnection c=null;
            try{
                c=open("/api/gv-board",new JSONObject().put("previewClose",true),n,false);
                try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
                    value=new JSONObject(in.readLine());
                }
            }catch(IOException|JSONException|RuntimeException unavailable){ /* fail closed */ }
            finally{if(c!=null)c.disconnect();}
            JSONObject preview=value;
            main.post(()->{if(active(n))callback.accept(preview);});
        });
    }
    void press(String key,String pin){press(key,pin,null);}
    void press(String key,String pin,String token) {
        if(closed || busy) return;
        boolean ready=app instanceof DeckActivity && ((DeckActivity)app).isResumedForBoard()
                || app instanceof WidgetPress && pin!=null && ((WidgetPress)app).ready();
        if(entries!=null && ready && !app.getSystemService(KeyguardManager.class).isKeyguardLocked()
                && app.getSystemService(PowerManager.class).isInteractive() && key.startsWith("b/"+folder+"/")) {
            for(int i=0;i<entries.length();i++) {
                JSONObject entry=entries.optJSONObject(i);
                if(entry==null || !key.equals(entry.optString("key"))) continue;
                String digest=entry.optString("digest");
                if(!digest.matches("[0-9a-f]{64}") || (pin!=null && (!pin.equals(digest) || "close".equals(entry.optString("window")) || !pinned(key,pin)))) break;
                int n=epoch;
                String target=folder, owner=client;
                busy=true;
                writer.execute(()->{
                    boolean ok=false;
                    HttpsURLConnection c=null;
                    try {
                        JSONObject body=new JSONObject().put("folderId",target).put("widgetId",key.substring(key.lastIndexOf('/')+1))
                            .put("widgetDigest",digest).put("triggerType","onShortPress").put("clientId",owner);
                        if(token!=null)body.put("windowToken",token);
                        c=open("/api/actions/widget",body,n,false);
                        try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))) {
                            ok=new JSONObject(in.readLine()).optBoolean("success");
                        }
                    } catch(IOException | JSONException | RuntimeException e) { /* never replay a press */ }
                    finally { if(c!=null) c.disconnect(); }
                    boolean accepted=ok;
                    main.post(()->{ busy=false; if(!closed) listener.result(accepted); });
                });
                return;
            }
        }
        listener.result(false);
    }
}
