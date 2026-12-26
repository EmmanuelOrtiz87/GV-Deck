package app.gentlevanguard.deck;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Offline device fixture. No profile, enrollment, network permission or JavaScript bridge. */
public final class LabActivity extends Activity {
    private WebView panel;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        panel=new WebView(this);
        panel.getSettings().setBlockNetworkLoads(true);
        panel.getSettings().setAllowFileAccess(false);
        panel.getSettings().setAllowContentAccess(false);
        panel.getSettings().setJavaScriptEnabled(true);
        panel.setWebChromeClient(new WebChromeClient());
        panel.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){return true;}
        });
        setContentView(panel);
        try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("lab.html"),StandardCharsets.UTF_8))){
            StringBuilder html=new StringBuilder();
            String line;
            while((line=r.readLine())!=null)html.append(line).append('\n');
            panel.loadDataWithBaseURL("https://lab.invalid/",html.toString(),"text/html","UTF-8",null);
        }catch(IOException error){finish();}
    }
    @Override protected void onPause(){panel.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();panel.onResume();}
    @Override protected void onDestroy(){panel.destroy();super.onDestroy();}
}
