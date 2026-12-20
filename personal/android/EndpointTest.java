package app.gentlevanguard.deck;

public class EndpointTest {
    public static void main(String[] args) {
        for (String good : new String[]{"192.168.0.2", "10.1.2.3", "172.31.2.3", "127.0.0.1"})
            if (!Endpoint.origin(good).equals("http://" + good + ":8293")) throw new AssertionError();
        if (!Endpoint.origin("https://10.0.0.2:9443/").equals("https://10.0.0.2:9443")) throw new AssertionError();
        if (!Endpoint.origin("https://10.0.0.2").equals("https://10.0.0.2:8294")) throw new AssertionError();
        for (String bad : new String[]{"8.8.8.8","172.32.0.1","192.168.0.2.example.org","192.168.0.2@10.0.0.1",
            "file:///etc","10.0.0.1:65536","10.0.0.1/test","10.0.0.1?key=1","10.0.0.256","010.0.0.1"}) {
            try { Endpoint.origin(bad); throw new AssertionError(bad); }
            catch (IllegalArgumentException expected) { }
        }
        System.out.println("Endpoint tests passed");
    }
}
