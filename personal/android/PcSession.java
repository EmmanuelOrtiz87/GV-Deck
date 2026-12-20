package app.gentlevanguard.deck;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.IOException;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

// Separate from WebView cookies. A replacement PC gets a new session only after redemption.
final class PcSession {
    private static SharedPreferences store(Context c){return c.getSharedPreferences("linkedPc",0);}
    static String origin(Context c){return store(c).getString("origin",c.getString(R.string.wifi_origin));}
    static boolean linked(Context c){return store(c).contains("pin");}
    static String fingerprint(Context c){return store(c).getString("pin",c.getString(R.string.pc_pin));}
    static synchronized void remember(Context c,String route,String pin){
        if(!route.equals(Connections.USB) && pin!=null && pin.equals(store(c).getString("pin",null))
            && !route.equals(origin(c)))store(c).edit().putString("origin",route).apply();
    }
    static synchronized void pair(Context c,String route,String code) throws IOException,JSONException {
        String pin=c.getString(R.string.pc_pin);
        if(pin.isEmpty())pin=fingerprint(c);
        if(pin.isEmpty())throw new IOException();
        save(c,route,pin,PinnedPc.login(route,pin,code,null));
    }
    static synchronized void forget(Context c){store(c).edit().clear().apply();}

    static synchronized void enroll(Context c,QrData data) throws IOException,JSONException {
        if(data.pin==null || data.until<=System.currentTimeMillis())throw new IOException();
        save(c,data.wifi,data.pin,PinnedPc.login(data.wifi,data.pin,data.digits,null));
    }
    private static void save(Context c,String origin,String pin,PinnedPc.Reply response) throws IOException,JSONException {
        JSONObject body=new JSONObject(response.body);
        String access=body.getString("accessToken");
        int ttl=body.getInt("expiresInSeconds");
        if(access.isEmpty() || ttl<=0)throw new IOException();
        String lan=Connections.USB.equals(origin) ? origin(c) : origin;
        if(!store(c).edit().putString("origin",lan).putString("pin",pin)
            .putString("access",access).putString("refresh",response.refresh)
            .putLong("expires",System.currentTimeMillis()+ttl*1000L).commit())throw new IOException();
    }

    static synchronized HttpsURLConnection request(Context c,String origin,URL url,android.net.Network network)
        throws IOException {
        SharedPreferences p=store(c);
        String pin=p.getString("pin",null);
        if(pin==null || !origin.equals(Endpoint.origin(origin)) || !origin.startsWith("https://") || url.getPort()!=8294 || !origin.equals("https://"+url.getAuthority()))throw new BoardTransport.LoginRequired();
        if(System.currentTimeMillis()+30000>=p.getLong("expires",0)){
            if(network!=null)throw new BoardTransport.LoginRequired();
            try {save(c,origin,pin,PinnedPc.login(origin,pin,null,p.getString("refresh",null)));}
            catch(JSONException e){throw new IOException(e);}
        }
        HttpsURLConnection conn=PinnedPc.configure((HttpsURLConnection)(network==null
            ? url.openConnection(java.net.Proxy.NO_PROXY) : network.openConnection(url)),pin);
        conn.setRequestProperty("Authorization","Bearer "+p.getString("access",""));
        return conn;
    }
}
