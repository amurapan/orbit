package app.tiho.launcher;

import android.content.res.Resources;
import android.graphics.*;
import android.util.LruCache;

/**
 * Orthographic projection of a latitude/longitude texture. The longitude changes on
 * contact, while the light source and rings remain in world space. No idle render loop.
 */
final class Planet {
  private static final LruCache<Integer,Bitmap> maps=new LruCache<>(2);
  private static final LruCache<Integer,Bitmap> smallMaps=new LruCache<>(4);
  private static final int[] TEXTURES={R.drawable.amber,R.drawable.tide,R.drawable.rose};
  private static final int NX=96, NY=48;
  private static final float[] lat=new float[NY+1],breadth=new float[NY+1];
  static{
    for(int i=0;i<=NY;i++){
      double angle=(i/(double)NY-.5)*Math.PI;
      lat[i]=(float)Math.sin(angle);
      breadth[i]=(float)Math.cos(angle);
    }
  }

  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  private final float[] vertices=new float[(NX+1)*(NY+1)*2];
  private final int[] lighting=new int[(NX+1)*(NY+1)];
  private final Bitmap cloud,belt;
  private final Rect upper=new Rect(),lower=new Rect();
  private final RectF span=new RectF();
  private static final LruCache<Integer,Bitmap> ringMaps=new LruCache<>(2);
  private final int variant, light;
  private final Shader rim,bloom,shadow;
  private float lastAngle=Float.NaN;

  Planet(Resources res,int scene,boolean small) {
    variant=Backdrop.planet(scene);
    light=Backdrop.light(scene)&0xffffff;
    belt=Backdrop.bitmap(res,R.drawable.rings,small,small?smallMaps:ringMaps);
    if(belt!=null){
      upper.set(0,0,belt.getWidth(),belt.getHeight()/2);
      lower.set(0,belt.getHeight()/2,belt.getWidth(),belt.getHeight());
    }
    cloud=Backdrop.bitmap(res,TEXTURES[variant],small,small?smallMaps:maps);
    bloom=new RadialGradient(-25,-19,166,new int[]{light|0x5a000000,light|0x4a000000,light|0x0f000000,light},new float[]{0,.47f,.69f,1},Shader.TileMode.CLAMP);
    rim=new RadialGradient(0,0,100,new int[]{light,light|0x08000000,light|0x18000000,light|0x55000000,0x8fffe9da},new float[]{.56f,.89f,.96f,.995f,1},Shader.TileMode.CLAMP);
    shadow=new RadialGradient(53,31,112,new int[]{0xf1040814,0xa4080c17,0x08050410},new float[]{0,.55f,1},Shader.TileMode.CLAMP);
  }

  private void project(float angle){
    if(angle==lastAngle)return;
    lastAngle=angle;
    for(int col=0;col<=NX;col++){
      // Fold the hidden hemisphere onto the silhouette. The meridian seam stays on the far side.
      double lng=Math.max(-Math.PI*.5,Math.min(Math.PI*.5,(col/(double)NX-.5)*Math.PI*2+angle));
      float sx=(float)Math.sin(lng),sz=(float)Math.cos(lng);
      for(int row=0;row<=NY;row++){
        float x=sx*breadth[row],y=lat[row],z=sz*breadth[row];
        int at=row*(NX+1)+col;
        vertices[at*2]=100*x;
        vertices[at*2+1]=100*y;
        // Light from upper left, with a broad twilight terminator.
        float sun=-.38f*x-.82f*y+.40f*z;
        float lit=Math.min(1,Math.max(0,(sun+.18f)*1.48f));
        lit=lit*lit*(3-2*lit);
        float n=.075f+.925f*lit*(.77f+.23f*Math.max(0,sun));
        int red=(int)(255*n);
        int green=(int)(255*n*(.65f+.35f*lit));
        int blue=(int)(255*n+26*(1-lit));
        lighting[at]=Color.rgb(red,green,blue);
      }
    }
  }

  void draw(Canvas c,float x,float y,float radius,float angle,float lean){
    if (radius<=0||cloud==null)return;
    project(angle);
    int save=c.save();
    c.translate(x,y);
    c.scale(radius/100,radius/100);
    c.rotate((variant==1?11f:variant==2?-18f:-13f)+lean);
    p.setShader(bloom);
    c.drawCircle(-25,-19,166,p);
    if(variant!=1)rings(c,false,lean);
    p.setShader(null);
    p.setColor(0xff0b1325);
    c.drawCircle(0,0,100,p);
    p.setColor(Color.WHITE);
    c.drawBitmapMesh(cloud,NX,NY,vertices,0,lighting,0,p);
    p.setShader(shadow);
    c.drawCircle(0,0,100,p);
    p.setShader(rim);
    c.drawCircle(0,0,100,p);
    if(variant!=1)rings(c,true,lean);
    p.setShader(null);
    c.restoreToCount(save);
  }

  private void rings(Canvas c,boolean near,float lean){
    if(belt==null)return;
    float w=variant==2?162:181;
    float h=variant==2?50:36+lean*.74f;
    span.set(-w,near?0:-h,w,near?h:0);
    p.setShader(null);
    p.setColor(Color.WHITE);
    c.drawBitmap(belt,near?lower:upper,span,p);
  }
}
