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

    DeckSurface(Drawable base, Bitmap image, float radius, int accent, float travel, float unit) {
        this.base=base;
        this.image=image;
        this.radius=radius;
        this.travel=travel;
        this.accent=accent;
        this.unit=unit;
    }

    @Override public boolean isStateful(){return travel>0;}
    @Override protected boolean onStateChange(int[] states) {
        boolean next=false;
        for(int state:states) if(state==android.R.attr.state_pressed) next=true;
        if(next==down || travel==0) return false;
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
            c.drawBitmap(image,null,crop,paint);
            c.drawColor(radius==0?0x7a090b18:0x85060918);
            c.restoreToCount(clip);
        }
        if(travel>0){
            layer(c,face,down?0x40000214:Color.WHITE,down?null:sheen,0);
            box.set(face);
            box.inset(unit*.5f,unit*.5f);
            layer(c,box,down?accent:Color.WHITE,down?null:light,unit);
            box.inset(unit,unit);
            layer(c,box,0x33000010,null,unit*.6f);
        }
        c.restoreToCount(save);
    }
    @Override public void setAlpha(int alpha){base.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){base.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
