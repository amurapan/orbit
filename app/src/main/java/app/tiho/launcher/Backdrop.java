package app.tiho.launcher;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import java.util.Random;

/** Static sky and wallpaper layer. The interactive planet is drawn separately. */
final class Backdrop extends Drawable {
  static final String[] KEYS = {"amber","tide","rose","black","lake","coast","dunes","photo"};
  private static final int[] IDS = {R.drawable.nebula,R.drawable.nebula,R.drawable.nebula,0,R.drawable.lake,R.drawable.coast,R.drawable.dunes};
  private static final LruCache<Integer,Bitmap> cache=new LruCache<>(2);
  private static final LruCache<Integer,Bitmap> thumbs=new LruCache<>(5);
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  private final RectF target=new RectF();
  private final Bitmap image;
  private final boolean shade;
  private final int scene;
  private final ColorFilter tint;
  private Shader veil;
  private final float[] stars;
  private int opacity=255;
  private ColorFilter filter;

  static int index(String key){
    for(int i=0;i<KEYS.length;i++)if(KEYS[i].equals(key))return i;
    return 0;
  }

  static String name(MainActivity a,int i){
    return switch(i){
      case 1->a.t("Прилив","Tide");
      case 2->a.t("Пион","Peony");
      case 3->a.t("Графит","Graphite");
      case 4->a.t("Озеро","Alpine lake");
      case 5->a.t("Маяк","Lighthouse");
      case 6->a.t("Дюны","Dunes");
      case 7->a.t("Фото","Photo");
      default->a.t("Янтарь","Amber");
    };
  }
  static int planet(int scene){
    return switch(scene){
      case 1,5 -> 1;
      case 2 -> 2;
      default->0;
    };
  }
  static int light(int scene){
    return switch(planet(scene)){
      case 1->0xff90ddf8;
      case 2->0xffffa9cd;
      default->0xffffb679;
    };
  }

  static Bitmap bitmap(Resources res, int id,boolean preview,LruCache<Integer,Bitmap> pool){
    Bitmap found=pool.get(id);
    if(found==null){
      BitmapFactory.Options o=new BitmapFactory.Options();
      o.inScaled=false;
      o.inSampleSize=preview?4:1;
      found=BitmapFactory.decodeResource(res,id,o);
      if(found!=null)pool.put(id,found);
    }
    return found;
  }

  Backdrop(MainActivity a,int scene,boolean preview,boolean shade){
    this.scene=scene;
    this.shade=shade;
    if(scene==PhotoWallpaper.INDEX) image=a.photo.image();
    else if(IDS[scene]==0)image=null;
    else image=bitmap(a.getResources(),IDS[scene],preview,preview?thumbs:cache);
    tint=switch(scene){
      case 1->new ColorMatrixColorFilter(new float[]{.26f,.12f,.06f,0,0, .56f,.67f,.05f,0,0, .32f,.3f,.72f,0,-5, 0,0,0,1,0});
      case 2->new ColorMatrixColorFilter(new float[]{.77f,.21f,.43f,0,0, .15f,.5f,.02f,0,0, .46f,.07f,.86f,0,0, 0,0,0,1,0});
      default->null;
    };
    stars=scene<3&&!preview?new float[3*270]:null;
  }

  @Override protected void onBoundsChange(Rect bounds){
    if(image==null||bounds.isEmpty())return;
    float scale=Math.max(bounds.width()/(float)image.getWidth(),bounds.height()/(float)image.getHeight());
    float w=scale*image.getWidth(),h=scale*image.getHeight();
    float anchor=bounds.width()>bounds.height()&&scene>=4?.425f:.5f;
    float top=bounds.top+(bounds.height()-h)*anchor;
    target.set(bounds.exactCenterX()-w/2,top,bounds.exactCenterX()+w/2,top+h);
    if(stars!=null){
      Random seed=new Random(412L);
      float unit=Math.min(bounds.width(),bounds.height())/420f;
      for(int i=0;i<stars.length;i+=3){
        stars[i]=bounds.left+seed.nextFloat()*bounds.width();
        stars[i+1]=bounds.top+seed.nextFloat()*bounds.height();
        float intensity=seed.nextFloat();
        stars[i+2]=unit*(.28f+.8f*intensity*intensity*intensity);
      }
    }
    int[] colors=scene<3
     ? new int[]{0x6c050913,0x6e050913,0x7a050a12,0x75040813}
     : new int[]{0xaf070a14,0x9a060d18,0x8303101c,0xb2060e1a};
    veil=new LinearGradient(0,bounds.top,0,bounds.bottom,colors,new float[]{0,.28f,.58f,1},Shader.TileMode.CLAMP);
  }

  @Override public void draw(Canvas c){
    paint.setShader(null);
    paint.setColorFilter(tint!=null?tint:filter);
    paint.setColor(Color.BLACK);
    paint.setAlpha(opacity);
    if(image==null){c.drawRect(getBounds(),paint);return;}
    int save=c.save();
    c.clipRect(getBounds());
    c.drawBitmap(image,null,target,paint);
    paint.setColorFilter(null);
    if(shade&&veil!=null){
      paint.setShader(veil);
      c.drawRect(getBounds(),paint);
      paint.setShader(null);
    }
    if(stars!=null){
      for(int i=0;i<stars.length;i+=3){
        paint.setColor(i%5==0?0xffffd4b4:0xffe7f4ff);
        paint.setAlpha(opacity*(40+i%133)/255);
        c.drawCircle(stars[i],stars[i+1],stars[i+2],paint);
      }
    }
    c.restoreToCount(save);
  }

  @Override public void setAlpha(int value){opacity=value;invalidateSelf();}
  @Override public void setColorFilter(ColorFilter value){filter=value;invalidateSelf();}
  @Override public int getOpacity(){return opacity==255?PixelFormat.OPAQUE:PixelFormat.TRANSLUCENT;}
}
