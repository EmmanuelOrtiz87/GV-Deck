package app.gentlevanguard.deck;

import android.app.KeyguardManager;
import android.os.*;
import android.webkit.CookieManager;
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
    private final String origin;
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

    BoardTransport(DeckActivity app,String origin,Listener listener) {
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

    void start() { subscribe(null,false); }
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

    static final class LoginRequired extends IOException {}
    private HttpsURLConnection open(String path,JSONObject body,int n,boolean watch) throws IOException {
        if(!origin.equals(PcSession.origin(app)) || !origin.startsWith("https://")
                || !origin.equals(Endpoint.origin(origin))) throw new LoginRequired();
        URL url=new URL(origin+path);
        HttpsURLConnection c;
        if(PcSession.linked(app)) c=PcSession.request(app,origin,url,network);
        else {
        String cookies=CookieManager.getInstance().getCookie(origin+"/");
        String prefix="md_access_"+url.getPort()+"=";
        String token=null;
        if(cookies!=null) for(String part:cookies.split(";")) {
            String cookie=part.trim();
            if(cookie.startsWith(prefix)) token=cookie.substring(prefix.length());
        }
        if(token==null || token.isEmpty()) throw new LoginRequired();
        c=(HttpsURLConnection)(network==null ? url.openConnection() : network.openConnection(url));
        c.setRequestProperty("Authorization","Bearer "+token);
        }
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
                if(!active(n)) throw new InterruptedIOException();
                out.write(bytes);
            }
            int code=c.getResponseCode();
            if(code==401 || code==403) throw new LoginRequired();
            if(code!=200) throw new IOException();
            return c;
        } catch(IOException | RuntimeException e) {
            c.disconnect();
            throw e;
        }
    }

    private void subscribe(String id,boolean manual) {
        if(closed) return;
        int n=++epoch;
        entries=null;
        disconnect();
        reader.execute(()->{
            String current=id;
            boolean report=manual;
            while(active(n)) {
                boolean login=false;
                try {
                    JSONObject body=new JSONObject().put("folder",current==null ? JSONObject.NULL : current)
                        .put("manual",report);
                    HttpsURLConnection c=open("/api/gv-board",body,n,true);
                    try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))) {
                        String line;
                        while(active(n) && (line=in.readLine())!=null) {
                            if(line.isEmpty()) continue;
                            JSONObject frame=new JSONObject(line);
                            String next=frame.getString("folder"), owner=frame.getString("client");
                            JSONArray keys=frame.getJSONArray("entries");
                            current=next;
                            report=false;
                            main.post(()->{
                                if(!active(n)) return;
                                offline=false;
                                folder=next;
                                client=owner;
                                entries=keys;
                                listener.catalog(next,keys);
                            });
                        }
                    }
                } catch(LoginRequired e) { login=true; }
                catch(IOException | JSONException | RuntimeException e) { /* reconnect read-only stream */ }
                finally {
                    if(stream!=null) stream.disconnect();
                    stream=null;
                }
                if(!active(n)) return;
                String message=login ? "Sesión pendiente" : "Sin conexión · Reintentando…";
                main.post(()->{
                    if(!active(n) || offline) return;
                    entries=null;
                    offline=true;
                    listener.offline(message);
                });
                if(login) return;
                try { Thread.sleep(2200); }
                catch(InterruptedException e) { Thread.currentThread().interrupt(); return; }
            }
        });
    }

    private boolean pinned(String key,String digest) {
        if(!digest.equals(app.getSharedPreferences("boardStyles",0).getString("direct:"+key,null))) return false;
        String[] keys=app.getResources().getStringArray(R.array.keys);
        String[] pins=app.getResources().getStringArray(R.array.digests);
        for(int i=0;i<keys.length && i<pins.length;i++)
            if(key.equals(keys[i]) && digest.equals(pins[i]) && WidgetPress.allowed(app,i+1)) return true;
        return false;
    }

    void press(String key,String pin) {
        if(closed || busy) return;
        if(entries!=null && app instanceof DeckActivity && ((DeckActivity)app).isResumedForBoard() && !app.getSystemService(KeyguardManager.class).isKeyguardLocked()
                && app.getSystemService(PowerManager.class).isInteractive() && key.startsWith("b/"+folder+"/")) {
            for(int i=0;i<entries.length();i++) {
                JSONObject entry=entries.optJSONObject(i);
                if(entry==null || !key.equals(entry.optString("key"))) continue;
                String digest=entry.optString("digest");
                if(!digest.matches("[0-9a-f]{64}") || (pin!=null && (!pin.equals(digest) || !pinned(key,pin)))) break;
                int n=epoch;
                String target=folder, owner=client;
                busy=true;
                writer.execute(()->{
                    boolean ok=false;
                    HttpsURLConnection c=null;
                    try {
                        JSONObject body=new JSONObject().put("folderId",target).put("widgetId",key.substring(key.lastIndexOf('/')+1))
                            .put("widgetDigest",digest).put("triggerType","onShortPress").put("clientId",owner);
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
