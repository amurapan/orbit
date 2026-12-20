import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/**
 * Generates original longitude/latitude maps for the launcher, with no external input.
 * Run this offline on the desktop. The phone only needs to project the textures.
 */
public final class Atmospheres {
  private static final int N = 256;
  private static final float[] lattice = new float[N*N];
  static {
    Random random = new Random(311209);
    for (int i=0;i<lattice.length;i++) lattice[i] = random.nextFloat()*2-1;
  }

  private static double value(int x, int y) {
    return lattice[(x & 255) | ((y&255) << 8)];
  }
  private static double smooth(double t) {
    return t*t*t*(t*(t*6-15)+10);
  }
  private static double mix(double a,double b,double u) {return a+(b-a)*u;}
  private static double noise(double x,double y){
    int i=(int)Math.floor(x), j=(int)Math.floor(y);
    double fx=smooth(x-i),fy=smooth(y-j);
    return mix(mix(value(i,j),value(i+1,j),fx),mix(value(i,j+1),value(i+1,j+1),fx),fy);
  }

  private static double fractal(double x,double y,int octaves){
    double n=0,amplitude=.54;
    for(int i=0;i<octaves;i++){
      n+=noise(x,y)*amplitude;
      double t=x*1.62+y*1.24;
      y=y*1.62-x*1.24;
      x=t;
      amplitude*=.54;
    }
    return n;
  }

  private static final int[][] PALETTES={
    {0x241933,0x833444,0xc4492b,0xf57137,0xff9a57,0xffbc7b,0xfdd6a1,0xffecd0,0xfffbe5},
    {0x081435,0x112960,0x14428e,0x1574ba,0x36a3ce,0x69d3e3,0xadebe9,0xf2fdf4,0xffffff},
    {0x2b113b,0x4c1a5f,0x853a8d,0xc4669c,0xf68b99,0xffb2a4,0xffd9c7,0xfbe2d9,0xfff9ef}
  };
  private static int blend(int start,int end,double t) {
    double f=Math.max(0,Math.min(1,t));
    int result=0;
    for(int shift=0;shift<24;shift+=8)
      result|=((int)(mix((start>>shift)&255,(end>>shift)&255,f)+.5))<<shift;
    return result;
  }
  private static int lookup(int[] colors,double t) {
    double pos=Math.min(colors.length-1.001,Math.max(0,t*(colors.length-1)));
    int k=(int)pos;
    return blend(colors[k],colors[k+1],pos-k);
  }
  private static int planet(double x,double y,int index){
    double offset=index*14.68;
    double u=x*2+offset,v=y;
    // Coherent vortices of alternating handedness in neighbouring jet streams.
    double[] storms = index==0 ? AMBER : index==1 ? WATER : ROSE;
    for (int i=0;i<storms.length;i+=5) {
      double rx=storms[i+2],ry=storms[i+3];
      double ox=storms[i]+offset,oy=storms[i+1];
      double dx=(u-ox)/rx, dy=(v-oy)/ry;
      double rr=dx*dx+dy*dy;
      if (rr>5) continue;
      double phase=storms[i+4]*Math.exp(-rr*1.3);
      double c=Math.cos(phase),s=Math.sin(phase);
      u=ox+(c*dx-s*dy)*rx;
      v=oy+(s*dx+c*dy)*ry;
    }
    double size=index==0?.015:index==1?.037:.026;
    double drift=fractal(u*4.9,v*6.3,5);
    double twist=fractal(u*7+drift,v*9.8,5);
    for(int i=0;i<4;i++){
      double h=fractal(u*18+twist*.6,v*22+drift*.5,5);
      u+=size*fractal(80+u*19+h,v*21,6);
      v+=size*h*.55;
    }
    v+=drift*size*.8+twist*size*.6;
    double ribbon=fractal(u*3.5, v*73,7);
    double filaments=fractal(u*35, v*210,5);
    double slope=fractal(u*1.2, v*22+35.4+offset,3);
    double broad=Math.sin(v*40+15+offset*.76);
    double storm=Math.cos(v*23-12+offset);
    double wave=.49+.16*broad+.12*storm+.19*slope+.29*ribbon+.10*filaments;
    double ridge=fractal(u*12+45,v*295,4);
    wave+=.095*ridge+.030*noise(x*1792,y*896);
    return lookup(PALETTES[index],wave);
  }
  static final double[] AMBER={.870,.507,.095,.057,4.1,1.127,.410,.074,.030,-4.3,.956,.650,.117,.051,3.8,
    1.141,.598,.065,.034,4.5,.701,.361,.068,.037,3.5,.875,.32,.031,.020,-4.5};
  static final double[] WATER={.919,.476,.15,.115,4.1,1.15,.450,.090,.066,-3.5,.941,.667,.12,.072,4.5,.724,.601,.065,.047,-2.5};
  static final double[] ROSE={.825,.413,.111,.073,-3.6,1.048,.58,.16,.081,3.9,.991,.34,.06,.039,3.2,.633,.567,.069,.048,3.5};

  private static int sky(double x, double y){
    double u=x,v=y*2;
    double r=fractal(u*2.1+5,v*2.1,7);
    double t=fractal(u*3.9+3+.83*r,v*3.9,6);
    double mass=fractal(u*3+t*.58,v*3-.46*r,7);
    double dust=fractal(u*14+t*2.1,v*17+r*2.3,7);
    double light=Math.exp(-Math.pow((u+1.35*v-1.93+t*.73)*1.92,2));
    double w=.53+.46*r+.45*mass+.42*dust;
    double brightness=.12+.27*w+.64*light*(.52+.60*mass+.66*dust)
        +.052*noise(x*1593,y*3186);
    return lookup(NEBULA,brightness);
  }
  private static final int[] NEBULA={0x040610,0x070b19,0x101728,0x1a2942,0x2d3d57,0x685463,0xb17d70};

  // A thin band of dust seen nearly edge-on. Render the fine gaps at print resolution
  // so that they stay continuous on small screens and software renderers.
  private static void rings(File dir) throws Exception{
    int w=1280,h=320;
    BufferedImage ring=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
    double[] stops={0,.615,.65,.694,.7,.717,.735,.753,.768,.797,.825,.832,.84,.855,.88,.914,.929,.937,.952,.959,.963,.977,.99,.995,1};
    double[] alpha={0,0,19,53,91,88,155,151,198,207,194, 5,1,126,158,158,114,178,67,48, 6,0,0,52,0};
    for(int j=0;j<h;j++)for(int i=0;i<w;i++){
      double x=(i+.5)*2/w-1,y=(j+.5)*2/h-1;
      double r=Math.sqrt(x*x+y*y);
      if(r<.615 || r>=1)continue;
      int k=1;
      while(stops[k]<r)k++;
      double opacity=mix(alpha[k-1],alpha[k],(r-stops[k-1])/(stops[k]-stops[k-1]));
      double variation=(noise(r*123.6,23)+noise(r*262,31))*.09+noise(x*401,y*173)*.07;
      double base=Math.min(1,Math.max(0,(opacity/205)*.65+.16+variation));
      double shadow=smooth(Math.max(0,Math.min(1,(x-.19)*2.2)))*.37;
      int tone=blend(0xb48569,0xfff5d9,base-shadow);
      int a=(int)Math.max(0,Math.min(255,opacity*(1+variation)*(1-shadow*.45)));
      ring.setRGB(i,j,(a<<24)|tone);
    }
    ImageIO.write(ring,"png",new File(dir,"rings.png"));
  }

  public static void main(String[] args) throws Exception{
    File dir=new File(args[0]);
    rings(dir);
    if(args.length>1&&args[1].equals("rings"))return;
    String[] names={"amber","tide","rose","nebula"};
    for(int k=0;k<names.length;k++){
      int index=k;
      int width=index==3 ? 896 : 1536;
      int height=index==3 ? 1792 : 768;
      BufferedImage map=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
      IntStream.range(0,height).parallel().forEach(j->{
        for(int i=0;i<width;i++){
          double x=(i+.5)/width,y=(j+.5)/height;
          map.setRGB(i,j,index==3?sky(x,y):planet(x,y,index));
        }
      });
      ImageIO.write(map,"png",new File(dir,names[k]+".png"));
      System.out.println(names[k]);
    }
  }
}
