package app.gentlevanguard.deck;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import java.net.Inet4Address;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

// Hints only. Never send credentials until the TLS identity matches the paired PC.
final class Discovery {
    static final String TYPE="_gvdeck._tcp.";
    static String find(Context app,String previous) {
        NsdManager nsd=app.getSystemService(NsdManager.class);
        if(nsd==null)return null;
        ArrayBlockingQueue<String> routes=new ArrayBlockingQueue<>(4);
        NsdManager.DiscoveryListener listener=new NsdManager.DiscoveryListener(){
            public void onDiscoveryStarted(String type){}
            public void onDiscoveryStopped(String type){}
            public void onServiceLost(NsdServiceInfo info){}
            public void onStopDiscoveryFailed(String type,int code){}
            public void onStartDiscoveryFailed(String type,int code){}
            public void onServiceFound(NsdServiceInfo info){
                try {
                    nsd.resolveService(info,new NsdManager.ResolveListener(){
                        public void onResolveFailed(NsdServiceInfo service,int error){}
                        public void onServiceResolved(NsdServiceInfo service){
                            if(service.getPort()!=8294 || !(service.getHost() instanceof Inet4Address))return;
                            String route="https://"+service.getHost().getHostAddress()+":8294";
                            try {
                                if(!previous.equals(route) && !Connections.USB.equals(route))
                                    routes.offer(Endpoint.origin(route));
                            } catch(IllegalArgumentException outsideLan){ /* Ignore public addresses. */ }
                        }
                    });
                } catch(IllegalArgumentException | SecurityException failure){
                    android.util.Log.w("GVDeck","Cannot resolve Wi-Fi service");
                }
            }
        };
        try {
            nsd.discoverServices(TYPE,NsdManager.PROTOCOL_DNS_SD,listener);
            return routes.poll(3,TimeUnit.SECONDS);
        } catch(InterruptedException stop){Thread.currentThread().interrupt();return null;}
        catch(IllegalArgumentException | SecurityException unavailable){return null;}
        finally {
            try {nsd.stopServiceDiscovery(listener);}
            catch(IllegalArgumentException | SecurityException stopped){ /* Already stopped. */ }
        }
    }
}
