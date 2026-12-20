package app.gentlevanguard.deck;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.util.*;
import java.io.*;
import java.util.concurrent.*;

/** Import local copies with bounded resolution. Do not retain photo library permissions. */
final class DeckPhotos {
    static final int PICK=672;
    static final String BOARD="board", MOSAIC="mosaic";
    private static final ExecutorService io=Executors.newSingleThreadExecutor();
    private static final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(24*1024*1024){
        protected int sizeOf(String key,Bitmap value){return value.getAllocationByteCount();}
    };
    private final DeckActivity app;
    DeckPhotos(DeckActivity app){this.app=app;}
    private File file(String key){
        String name=java.util.UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        return new File(app.getNoBackupFilesDir(),"surface-"+name+".png");
    }
    boolean exists(String key){return cache.get(key)!=null || file(key).exists();}
    Bitmap get(String key,java.util.function.Consumer<Bitmap> ready){
        Bitmap found=cache.get(key);
        if(found!=null || !exists(key)) return found;
        io.execute(()->{
            Bitmap hit=cache.get(key);
            Bitmap b=hit!=null?hit:BitmapFactory.decodeFile(file(key).getPath());
            if(b!=null){cache.put(key,b);app.runOnUiThread(()->ready.accept(b));}
        });
        return null;
    }
    void aurora(String key){save(key,null,true);}
    void change(String key,Uri uri){save(key,uri,false);}
    private Bitmap waves(boolean full){
        int width=full?1920:480,height=full?1080:320;
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bitmap);
        c.scale(width/1000f,height/600f);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,1000,600,new int[]{0xff0b1230,0xff5232b8,0xff051b32},null,Shader.TileMode.CLAMP));
        c.drawRect(0,0,1000,600,p);
        Path path=new Path();
        for(int i=0;i<4;i++){
            float y=80+i*135;
            path.reset();
            path.moveTo(-5,y);
            path.cubicTo(300,y+400,680,y-420,1005,y+40);
            path.lineTo(1005,610);path.lineTo(-5,610);path.close();
            p.setShader(new LinearGradient(0,y-110,1000,y+170,
                new int[]{0xff192966,0xff865cff,0xff0be1ff,0xff06559a},null,Shader.TileMode.CLAMP));
            c.drawPath(path,p);
            p.setShader(new LinearGradient(0,y-110,0,y+120,0x00060919,0xff070b24,Shader.TileMode.CLAMP));
            c.drawPath(path,p);
        }
        return bitmap;
    }
    private void save(String key,Uri uri,boolean preset){
        io.execute(()->{
            boolean ok=false;
            try{
                AtomicFile target=new AtomicFile(file(key));
                if(!preset && uri==null){
                    target.delete();
                    cache.remove(key);
                    ok=!target.getBaseFile().exists();
                }else{
                    boolean full=BOARD.equals(key)||MOSAIC.equals(key);
                    int max=full?2048:480;
                    Bitmap b=preset?waves(full):ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.getContentResolver(),uri),
                        (decoder,info,src)->{
                            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                            if(w>32768 || h>32768 || (long)w*h>100000000L)throw new IllegalArgumentException();
                            float scale=Math.min(1f,(float)max/Math.max(w,h));
                            decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
                            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        });
                    FileOutputStream out=target.startWrite();
                    try{
                        if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
                        target.finishWrite(out);
                    }catch(IOException|RuntimeException e){target.failWrite(out);throw e;}
                    cache.put(key,b);
                    ok=true;
                }
            }catch(IOException|RuntimeException e){Log.w("GVDeck","Image import failed: "+e.getClass().getSimpleName());}
            boolean success=ok;
            app.runOnUiThread(()->app.photoChanged(success));
        });
    }
}
