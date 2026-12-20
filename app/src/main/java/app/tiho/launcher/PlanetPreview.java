package app.tiho.launcher;

import android.graphics.Canvas;
import android.view.View;

/** The same artwork used by the controls on Home, with no touch targets or timers. */
final class PlanetPreview extends View {
  private Planet planet;
  private final boolean small;
  private final float anchor;
  PlanetPreview(MainActivity a, int scene,boolean small,float anchor){
    super(a);
    this.anchor=anchor;
    this.small=small;
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    setScene(scene);
  }
  void setScene(int scene){
    planet=new Planet(getResources(),scene,small);
    invalidate();
  }
  @Override protected void onDraw(Canvas c){
    int w=getWidth(),h=getHeight();
    float r=small?Math.min(w*.239f,h*.37f):Math.min(w*.239f,h*.33f);
    planet.draw(c,w*anchor,h*.5f,r,0,0);
  }
}
