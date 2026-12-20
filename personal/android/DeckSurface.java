package app.gentlevanguard.deck;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** A stationary socket, a brushed bevel and a moving face. All distances are density independent. */
final class DeckSurface extends Drawable {
    private final Drawable base;
    private final Bitmap image;
    private final float radius, travel, unit;
    private final int accent;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF face=new RectF(), box=new RectF(), crop=new RectF();
    private final Path mask=new Path();
    private Shader metal, sheen, light;
    private boolean down;
    private boolean travelEnabled=true;
    DeckSurface travelEnabled(boolean enabled){travelEnabled=enabled;return this;}
    private int finish;
    private boolean fit;
    private float zoom=1,panX=.5f,panY=.5f;
    DeckSurface crop(int z,int x,int y){
        zoom=Math.max(100,Math.min(260,z))/100f;
        panX=Math.max(0,Math.min(100,x))/100f;
        panY=Math.max(0,Math.min(100,y))/100f;
        return this;
    }
    private View tile;
    private View grid;
    DeckSurface finish(int mode){finish=mode;return this;}
    DeckSurface mosaic(View key,View panel,boolean full){fit=full;tile=key;grid=panel;return this;}
    // One center crop in grid coordinates. Each moving face clips the shared bitmap locally.
    private void project(boolean contain){
        float sx=(float)grid.getWidth()/image.getWidth(),sy=(float)grid.getHeight()/image.getHeight();
        float scale=(contain?Math.min(sx,sy):Math.max(sx,sy))*zoom;
        float x=(grid.getWidth()-image.getWidth()*scale)*panX;
        float y=(grid.getHeight()-image.getHeight()*scale)*panY;
        for(View v=tile;v!=grid && v!=null;v=v.getParent() instanceof View?(View)v.getParent():null){
            x-=v.getLeft();y-=v.getTop();
        }
        crop.set(x,y,x+image.getWidth()*scale,y+image.getHeight()*scale);
    }

    DeckSurface(Drawable base, Bitmap image, float radius, int accent, float travel, float unit) {
        this.base=base;
        this.image=image;
        this.radius=radius;
        this.travel=travel;
        this.accent=accent;
        this.unit=unit;
    }

    @Override public boolean isStateful(){return travelEnabled&&travel>0;}
    @Override protected boolean onStateChange(int[] states) {
        boolean next=false;
        for(int state:states) if(state==android.R.attr.state_pressed) next=true;
        if(!travelEnabled || next==down || travel==0) return false;
        down=next;
        invalidateSelf();
        return true;
    }

    @Override protected void onBoundsChange(Rect b) {
        if(b.isEmpty()) return;
        float inset=travel>0 ? unit*1.6f : 0;
        face.set(b);
        face.inset(inset,inset);
        face.bottom-=travel;
        mask.reset();
        mask.addRoundRect(face,radius,radius,Path.Direction.CW);
        base.setBounds(Math.round(face.left),Math.round(face.top),Math.round(face.right),Math.round(face.bottom));
        if(image!=null){
            float scale=Math.max(face.width()/image.getWidth(),face.height()/image.getHeight());
            float w=image.getWidth()*scale/2, h=image.getHeight()*scale/2;
            crop.set(face.centerX()-w,face.centerY()-h,face.centerX()+w,face.centerY()+h);
        }
        metal=new LinearGradient(b.left,0,b.right,0,
            new int[]{0xff111220,0xff56546b,0xff23243a,0xff37384c,0xff0c0e1c},
            new float[]{0,.07f,.32f,.92f,1},Shader.TileMode.CLAMP);
        sheen=new LinearGradient(0,face.top,0,face.bottom,
            new int[]{0x42ffffff,0x10ffffff,0x02ffffff,0x27000410,0x4a010212},
            new float[]{0,.12f,.46f,.93f,1},Shader.TileMode.CLAMP);
        if(finish==1) sheen=new LinearGradient(face.left,face.top,face.centerX(),face.bottom,
            new int[]{0x66e2f6ff,0x16d7edff,0x04ffffff,0x32021230},new float[]{0,.42f,.425f,1},Shader.TileMode.CLAMP);
        if(finish==2) sheen=new LinearGradient(face.left,face.top,face.right,face.bottom,
            new int[]{0x70465765,0x80b5c4ce,0x504b596b,0x709aabbc},null,Shader.TileMode.CLAMP);
        light=new LinearGradient(face.left,face.top,face.right,face.bottom,
            new int[]{0xaaffffff,0x25ffffff,0x09ffffff,0x55ffffff},null,Shader.TileMode.CLAMP);
    }

    private void layer(Canvas c,RectF rect,int color,Shader shader,float stroke){
        paint.setStyle(stroke>0?Paint.Style.STROKE:Paint.Style.FILL);
        paint.setStrokeWidth(stroke);
        paint.setColor(color);
        paint.setShader(shader);
        c.drawRoundRect(rect,radius,radius,paint);
    }

    @Override public void draw(Canvas c) {
        if(face.isEmpty()) return;
        if(travel>0){
            box.set(getBounds());
            layer(c,box,0xff040611,null,0);
            box.set(face);
            box.bottom+=travel-unit;
            layer(c,box,Color.WHITE,metal,0);
        }
        int save=c.save();
        if(down)c.translate(0,travel-unit);
        base.draw(c);
        if(image!=null){
            int clip=c.save();
            c.clipPath(mask);
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            if(grid!=null){
                project(false);
                if(fit){
                    c.drawBitmap(image,null,crop,paint);
                    c.drawColor(0xbe050712);
                    project(true);
                }
            }
            c.drawBitmap(image,null,crop,paint);
            c.drawColor(grid!=null?0x46060918:radius==0?0x7a090b18:0x85060918);
            c.restoreToCount(clip);
        }
        if(travel>0){
            layer(c,face,down?0x40000214:Color.WHITE,down?null:sheen,0);
            box.set(face);
            box.inset(unit*.5f,unit*.5f);
            if(finish==3){
                for(int i=4;i>=1;i--)layer(c,box,(accent&0xffffff)|0x1e000000,null,unit*i*1.3f);
            }
            layer(c,box,down||finish==3?accent:Color.WHITE,down||finish==3?null:light,unit);
            box.inset(unit,unit);
            layer(c,box,0x33000010,null,unit*.6f);
        }
        c.restoreToCount(save);
    }
    @Override public void setAlpha(int alpha){base.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){base.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
