package app.gentlevanguard.deck;

public class DeviceTest {
    public static void main(String[] args) {
        require(DeckDisplay.migrate(true) == 1 && DeckDisplay.migrate(false) == 0);
        for (boolean panel : new boolean[]{false, true}) {
            require(!DeckDisplay.stayAwake(0, panel));
            require(DeckDisplay.stayAwake(1, panel) == panel);
            require(DeckDisplay.stayAwake(2, panel));
            require(!DeckDisplay.light(0, panel));
            require(DeckDisplay.light(1, panel));
            require(DeckDisplay.light(2, panel) == panel);
        }
        require(DeckDisplay.orientation(0) == -1);
        require(DeckDisplay.orientation(1) == 7);
        require(DeckDisplay.orientation(2) == 6);
        require(DeckDisplay.dimSeconds(0) == 0 && DeckDisplay.dimSeconds(-1) == 0);
        require(DeckDisplay.dimSeconds(1) == 30 && DeckDisplay.dimSeconds(7) == 1800);
        require(DeckDisplay.dimAlpha(0) == 230 && DeckDisplay.dimAlpha(1) == 242);
        require(DeckDisplay.dimAlpha(9) == 128);
        require(DeckDisplay.nightPage(0,0)==-1 && DeckDisplay.nightPage(3,1)==-1);
        require(DeckDisplay.nightPage(1,2)==0 && DeckDisplay.nightPage(2,2)==2 && DeckDisplay.nightPage(2,3)==0);
        require(LocalAction.twoColumns(720, 1f));
        require(!LocalAction.twoColumns(720, 1.5f));
        require(!LocalAction.twoColumns(380, 1f));
        require(LocalAction.discovered("10.0.0.1", "https://10.0.0.1:8443").equals("https://10.0.0.1:8443"));
        require(LocalAction.discovered("10.0.0.1", "https://10.0.0.10:8443").equals("https://10.0.0.1:8294"));
        String pc = "https://10.0.0.1:8294";
        require(LocalAction.trusted(true, pc, pc));
        require(!LocalAction.trusted(false, pc, pc));
        require(!LocalAction.trusted(true, pc, pc + ".other"));
        require(!LocalAction.trusted(true, "http://127.0.0.1:8293", "http://127.0.0.1:8293"));
        int[] delays = {1,2,4,8,16,16,16};
        for (int i=0; i<delays.length; i++) require(Connections.delaySeconds(i) == delays[i]);
        for (int code : new int[]{401,403,404,429,500}) require(!Connections.transientHttp(code));
        require(Connections.transientHttp(503));
        java.util.List<String> items = Connections.choices(pc, pc + "\nhttp://10.0.0.1\nhttps://example.com\nhttps://10.0.0.2:8294");
        require(items.size() == 3);
        require(Connections.next(items, pc, -1).equals(items.get(2)));
        require(Connections.next(items, pc, 1).equals(Connections.USB));
        require(Connections.direction(-112, 20, 2) == 1);
        require(Connections.direction(160, 100, 2) == 0);
        require(Connections.direction(50, 0, 1) == 0);
        String view = "android.intent.action.VIEW";
        String nfc = "android.nfc.action.NDEF_DISCOVERED";
        for (String action : new String[]{view, nfc}) {
            require(LocalAction.requestsOpen(action, "gvdeck://open"));
            require(LocalAction.destination(action, "gvdeck://wifi", pc, "").equals(pc));
            require(LocalAction.destination(action, "gvdeck://usb", pc, "").equals(Connections.USB));
            require(LocalAction.destination(action, "gvdeck://open", pc, "last").equals("last"));
            require(LocalAction.destination(action, "gvdeck://wifi?url=x", pc, "").isEmpty());
            for (String uri : new String[]{null, "gvdeck://settings", "gvdeck://open?host=10.0.0.1",
                    "gvdeck://open/other", "gvdeck://open@host", "https://example.org", "javascript:alert(1)"})
                require(!LocalAction.requestsOpen(action, uri));
        }
        require(!LocalAction.requestsOpen(null, "gvdeck://open"));
        require(!LocalAction.requestsOpen("android.intent.action.SEND", "gvdeck://open"));
        require(LocalAction.brightness(0) == -1f);
        require(LocalAction.brightness(1) == 0.05f);
        require(LocalAction.brightness(55) == 0.55f);
        require(LocalAction.brightness(120) == 1f);
        require(LocalAction.percent(50, 200) == 25);
        require(LocalAction.percent(-1, 100) == -1);
        require(LocalAction.percent(20, 0) == -1);
        require(LocalAction.percent(101, 100) == -1);
        System.out.println("Device tests passed");
    }

    private static void require(boolean valid) {
        if (!valid) throw new AssertionError();
    }
}
