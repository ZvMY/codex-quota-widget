package local.yuqi.quota;

import android.graphics.*;
import android.graphics.drawable.Drawable;

// Local, resolution-independent artwork. No wallpaper or photo permissions.
final class GlassScene extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int base;
    private final float height;
    private static final int[] COLORS={0xff34335f,0xff856692,0xffefa5ad,0xff6960ad,
            0xfff7b7a9,0xffce80ae,0xff45427f,0xff8cb2df};
    private static final float[] STOPS={0,.6f,1};
    private static LinearGradient gradient(int a,int b,int c,int x,int y){
        return new LinearGradient(0,0,x,y,new int[]{COLORS[a],COLORS[b],COLORS[c]},STOPS,Shader.TileMode.CLAMP);
    }
    private final Shader[] shades={gradient(0,1,2,360,141),gradient(3,4,5,280,84),
            gradient(5,6,7,184,157),gradient(6,7,0,360,120)};
    private final Path[] waves={new Path(),new Path(),new Path()};
    private final Shader veil;
    GlassScene(int base,float height){
        this.base=base;this.height=height;
        waves[0].moveTo(-20,48);waves[0].cubicTo(120,43,150,238,414,67);waves[0].lineTo(415,210);waves[0].lineTo(-20,210);
        waves[1].moveTo(75,205);waves[1].cubicTo(291,175,190,9,438,-47);waves[1].lineTo(429,199);
        waves[2].moveTo(-30,100);waves[2].cubicTo(58,31,82,236,263,124);waves[2].quadTo(349,69,430,86);
        waves[2].lineTo(430,190);waves[2].lineTo(-30,190);
        veil=new LinearGradient(0,0,0,185,new int[]{0x68140e2e,0x18181526,0x0c191629,base},
                new float[]{0,.29f,.54f,1},Shader.TileMode.CLAMP);
    }
    @Override public void draw(Canvas canvas){
        Rect b=getBounds();
        canvas.drawColor(base);
        int save=canvas.save();
        canvas.translate(b.left,b.top);
        canvas.scale(b.width()/400f,height/185f);
        canvas.clipRect(0,0,400,185);
        paint.setShader(shades[0]);canvas.drawRect(0,0,400,185,paint);
        for(int i=0;i<3;i++){paint.setShader(shades[i+1]);canvas.drawPath(waves[i],paint);}
        paint.setShader(veil);canvas.drawRect(0,0,400,185,paint);
        canvas.restoreToCount(save);
    }
    @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
