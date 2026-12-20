package app.gentlevanguard.deck;

import android.app.Dialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.*;
import android.view.*;
import android.webkit.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Only the bundled document can talk to this bridge. Style files never contain executable actions. */
final class Studio {
    private static final int PHOTO=841, OPEN=842, SAVE=843;
    private final DeckActivity app;
    private final NativeBoard board;
    private final AtomicFile file;
    private JSONObject model=new JSONObject(), packet;
    private Dialog dialog;
    private WebView web;
    private ValueCallback<Uri[]> chooser;
    private String export;
    private boolean busy;
    private final LruCache<String,Bitmap> photos=new LruCache<String,Bitmap>(24000000){
        protected int sizeOf(String key,Bitmap b){return b.getAllocationByteCount();}
    };
    Studio(DeckActivity app,NativeBoard board){
        this.app=app;this.board=board;
        file=new AtomicFile(new File(app.getNoBackupFilesDir(),"studio-v1.json"));
        if(file.getBaseFile().exists())try{model=new JSONObject(new String(file.readFully(),StandardCharsets.UTF_8));}
        catch(Exception bad){Log.w("GVDeck","Invalid visual settings");}
    }
    JSONObject resolve(String folder,String key){
        JSONObject out=new JSONObject();
        try{
            for(String id:new String[]{"all",folder,key}){
                if(id==null)continue;
                JSONObject layer=model.optJSONObject(id);
                if(layer==null)continue;
                for(java.util.Iterator<String> i=layer.keys();i.hasNext();){
                    String prop=i.next();out.put(prop,layer.get(prop));
                }
            }
        }catch(JSONException bad){Log.w("GVDeck","Invalid layer");}
        return out;
    }
    boolean own(String id){JSONObject s=model.optJSONObject(id);return s!=null&&s.has("face");}
    static int color(String value,int fallback){
        return value.length()==7&&value.matches("#[0-9A-Fa-f]{6}")?Color.parseColor(value):fallback;
    }
    Bitmap photo(String value){
        if(!value.startsWith("data:image/jpeg;base64,"))return null;
        Bitmap b=photos.get(value);
        if(b!=null)return b;
        try{
            byte[] bytes=Base64.decode(value.substring(23),Base64.DEFAULT);
            BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
            BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
            if(o.outWidth<=0 || o.outHeight<=0 || o.outWidth>1800 || o.outHeight>1800)return null;
            o.inJustDecodeBounds=false;
            b=BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
            if(b!=null)photos.put(value,b);
            return b;
        }catch(IllegalArgumentException bad){return null;}
    }
    // Extrude the existing alpha silhouette, including transparent areas in custom logos.
    static Bitmap logo(Drawable icon,boolean relief){
        int w=icon.getIntrinsicWidth(),h=icon.getIntrinsicHeight();
        float ratio=w>0&&h>0?(float)w/h:1;
        int width=ratio>1?144:Math.max(1,(int)(144*ratio)),height=ratio>1?Math.max(1,(int)(144/ratio)):144;
        Bitmap face=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        Rect bounds=new Rect(icon.getBounds());
        icon.setBounds(0,0,width,height);icon.draw(new Canvas(face));icon.setBounds(bounds);
        if(!relief)return face;
        Bitmap out=Bitmap.createBitmap(width+12,height+18,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(out);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Bitmap mask=face.extractAlpha();
        p.setShadowLayer(5,0,4,0xdc000000);
        for(int i=9;i>=1;i--){p.setColor(i==9?0xff060716:0xff393c53);c.drawBitmap(mask,6,3+i,p);p.clearShadowLayer();}
        p.setColor(0xccffffff);c.drawBitmap(mask,6,1,p);
        c.drawBitmap(face,6,3,null);
        return out;
    }
    static String encode(Bitmap b,boolean png){
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        b.compress(png?Bitmap.CompressFormat.PNG:Bitmap.CompressFormat.JPEG,90,bytes);
        return "data:image/"+(png?"png":"jpeg")+";base64,"+Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);
    }
    private void receive(String json){
        if(web!=null)web.evaluateJavascript("receive(JSON.parse("+JSONObject.quote(json)+"))",null);
    }
    private void error(){receive("{\"error\":\"Revisá la conexión, el archivo o el tamaño del diseño.\"}");}
    void open(JSONArray layout,String folder,boolean title,boolean fit,int finish,Runnable classic){
        if(web!=null||board.getWidth()<1)return;
        try{
            JSONObject settings=new JSONObject(model.toString()).put("v",1).put("title",title);
            if(!settings.has("all"))settings.put("all",new JSONObject());
            JSONObject all=settings.getJSONObject("all");
            if(!all.has("fit"))all.put("fit",fit);
            if(!all.has("finish"))all.put("finish",finish);
            float ratio=Math.min(1f,2048f/Math.max(board.getWidth(),board.getHeight()));
            Bitmap shot=Bitmap.createBitmap((int)(board.getWidth()*ratio),(int)(board.getHeight()*ratio),Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(shot);c.scale(ratio,ratio);board.draw(c);
            packet=new JSONObject().put("styles",settings).put("folder",folder).put("layout",layout).put("shot",encode(shot,false));
            dialog=new Dialog(app,android.R.style.Theme_Material_NoActionBar_Fullscreen);
            web=new WebView(app);
            WebSettings prefs=web.getSettings();
            prefs.setJavaScriptEnabled(true);prefs.setAllowContentAccess(false);prefs.setAllowFileAccess(false);
            prefs.setBlockNetworkLoads(true);prefs.setDomStorageEnabled(false);
            web.setWebViewClient(new WebViewClient(){
                @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest request){return true;}
            });
            web.setWebChromeClient(new WebChromeClient(){
                @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> result,FileChooserParams params){
                    chooser=result;pick(PHOTO);return true;
                }
            });
            web.addJavascriptInterface(new Object(){
                @JavascriptInterface public void post(String raw){app.runOnUiThread(()->handle(raw,classic));}
            },"GVStudio");
            dialog.setContentView(web);
            dialog.setOnDismissListener(d->{
                if(chooser!=null)chooser.onReceiveValue(null);
                chooser=null;web.destroy();web=null;packet=null;export=null;
            });
            try(InputStream in=app.getAssets().open("studio.html");ScannerReader text=new ScannerReader(in)){
                web.loadDataWithBaseURL("https://studio.invalid/",text.read(),"text/html","UTF-8",null);
            }
            dialog.show();
        }catch(Exception bad){Log.w("GVDeck","Studio unavailable",bad);close();}
    }
    void close(){if(dialog!=null)dialog.dismiss();}
    private void handle(String raw,Runnable classic){
        if(web==null||busy)return;
        try{
            JSONObject msg=new JSONObject(raw);
            String op=msg.getString("op");
            switch(op){
                case "ready":receive(new JSONObject().put("packet",packet).toString());break;
                case "classic":close();classic.run();break;
                case "import":pick(OPEN);break;
                case "export":export=msg.getJSONObject("data").toString();pick(SAVE);break;
                case "apply":{
                    JSONObject next=msg.getJSONObject("data");
                    byte[] data=next.toString().getBytes(StandardCharsets.UTF_8);
                    if(data.length>8000000 || next.optInt("v")!=1)throw new IOException();
                    FileOutputStream out=file.startWrite();
                    try{out.write(data);file.finishWrite(out);}catch(IOException bad){file.failWrite(out);throw bad;}
                    model=next;photos.evictAll();close();board.applyStudio(next.optBoolean("title"));break;
                }
                case "push":case "pull":{
                    boolean push=op.equals("push");
                    BoardTransport channel=board.channel();
                    JSONObject request=new JSONObject();
                    if(push)request.put("push",packet);
                    WebView source=web;busy=true;
                    new Thread(()->{
                        String reply;
                        try{
                            JSONObject result=channel.exchange(request);
                            reply=push?"{\"done\":\"push\"}":new JSONObject().put("imported",result).toString();
                        }catch(Exception bad){reply="{\"error\":\"Revisá el vínculo y que Windows haya publicado el diseño.\"}";}
                        String result=reply;
                        app.runOnUiThread(()->{busy=false;if(web==source)receive(result);});
                    },"GV-Studio").start();break;
                }
            }
        }catch(Exception bad){error();}
    }
    private void pick(int code){
        Intent i=new Intent(code==SAVE?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(code==PHOTO?"image/*":code==SAVE?"application/octet-stream":"*/*");
        if(code==SAVE)i.putExtra(Intent.EXTRA_TITLE,"Panel.gvstyle");
        try{app.startActivityForResult(i,code);}catch(ActivityNotFoundException bad){result(code,null);error();}
    }
    static final class ScannerReader implements Closeable{
        private final InputStream input;
        ScannerReader(InputStream in){input=in;}
        String read()throws IOException{
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            byte[] bytes=new byte[16384];
            for(int n;(n=input.read(bytes))!=-1;){
                if(out.size()+n>8000000)throw new IOException();
                out.write(bytes,0,n);
            }
            return out.toString("UTF-8");
        }
        public void close()throws IOException{input.close();}
    }
    void result(int code,Uri uri){
        if(web==null)return;
        if(uri!=null&&!"content".equals(uri.getScheme()))uri=null;
        if(code==PHOTO && chooser!=null){chooser.onReceiveValue(uri==null?null:new Uri[]{uri});chooser=null;return;}
        if(uri==null)return;
        try{
            if(code==OPEN)try(ScannerReader in=new ScannerReader(app.getContentResolver().openInputStream(uri))){
                receive(new JSONObject().put("imported",new JSONObject(in.read())).toString());
            }
            if(code==SAVE && export!=null)try(OutputStream out=app.getContentResolver().openOutputStream(uri,"wt")){
                out.write(export.getBytes(StandardCharsets.UTF_8));export=null;receive("{\"done\":\"export\"}");
            }
        }catch(Exception bad){error();}
    }
}
