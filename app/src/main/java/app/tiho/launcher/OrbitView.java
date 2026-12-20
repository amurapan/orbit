package app.tiho.launcher;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.List;
import java.util.function.IntConsumer;

/** Six real, focusable shortcuts plus a single-stroke gesture from the globe. */
final class OrbitView extends ViewGroup {
  interface Feedback {
    void show(boolean tracking,String target,boolean canceled);
  }
  private final MainActivity a;
  private final Design d;
  private final Planet planet;
  private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);


  private final View[] tiles=new View[Orbit.SIZE];
  private final String[] titles=new String[Orbit.SIZE];
  private final boolean[] filled=new boolean[Orbit.SIZE];
  private final Pad pad;
  private final Feedback feedback;
  private final IntConsumer edit;
  private final boolean labels;
  private final int glyphSize,slotHeight, textSize;
  private final int page;
  private final int slop;
  private final boolean empty;
  private float cx,cy,radius,globe,rotation,tilt,press;
  private int selected=-1;
  private ValueAnimator release;
  private boolean tracking;

  OrbitView(MainActivity a,List<String> seats,int page,Feedback feedback,IntConsumer edit){
    super(a);
    this.a=a;this.d=a.d;this.page=page;
    this.edit=edit;
    this.feedback=feedback;
    planet=new Planet(a.getResources(),d.scene,false);
    slop=ViewConfiguration.get(a).getScaledTouchSlop();
    empty=seats.isEmpty();
    setWillNotDraw(false);
    setClipChildren(false);
    setClipToPadding(false);
    labels=edit!=null||a.store.bool("homeLabels",true);
    textSize=Math.max(11,Math.min(18,a.store.integer("textSize",29)-16));
    glyphSize=a.contentWidthDp()<350?30:34;
    float fontScale=a.getResources().getConfiguration().fontScale;
    slotHeight=d.dp(labels?Math.max(62, glyphSize+17+textSize*fontScale*1.28f):54);
    for(int i=0;i<Orbit.SIZE;i++){
      int at=page*Orbit.SIZE+i;
      String id=Orbit.at(seats,at);
      filled[i]=!id.isEmpty();
      if(!filled[i]&&edit==null) continue;
      View target=tile(i,id);
      tiles[i]=target;
      addView(target);
    }
    pad=new Pad();
    addView(pad);
  }

  private View tile(int slot,String id){
    boolean vacant=id.isEmpty();
    Apps.Entry app=vacant?null:a.entry(id);
    String title=vacant?a.t("Добавить","Add"):app==null?a.store.alias(id,a.loading?a.t("Загрузка…","Loading…"):a.t("Недоступно","Unavailable")):a.name(app);
    titles[slot]=title;
    String glyph=vacant?"plus":app==null?"close":a.store.bool("lineIcons",true)?Favorites.symbol(app):null;
    LinearLayout tile=d.column();
    tile.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);
    tile.setClipChildren(false);
    tile.setClipToPadding(false);
    tile.setPadding(0,d.dp(labels?5:9),0,0);
    ImageView icon;
    if(glyph!=null)icon=d.icon(glyph,vacant?d.warm:d.sky);
    else icon=d.favoriteIcon(app,glyphSize);
    tile.addView(icon,d.sized(glyphSize,glyphSize));
    if(labels)tile.addView(caption(title),d.sized(-1,-2));
    tile.setContentDescription((vacant?a.t("Свободное место ","Empty slot ")+(slot+1):title)
     +(app!=null&&app.work?a.t(", рабочий профиль",", work profile"):""));
    tile.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    tile.setFocusable(true);
    tile.setBackground(d.ripple(Color.TRANSPARENT,18));
    if(edit!=null){
      tile.setOnClickListener(v->{a.haptic();edit.accept(page*Orbit.SIZE+slot);});
    }else if(app!=null){
      tile.setOnClickListener(v->a.launch(app));
      tile.setOnLongClickListener(v->{a.haptic();a.appMenu(app);return true;});
    }else{
      tile.setOnClickListener(v->{
        if(!a.loading) a.confirm(a.t("Убрать недоступное приложение?","Remove unavailable app?"),title,a.t("Убрать","Remove"),()->{
          a.store.toggle("favorites",id);
          a.render();
        });
      });
    }
    if(app!=null&&app.quiet)tile.setAlpha(.55f);
    return tile;
  }

  TextView caption(String title){
    TextView name=d.text(title,textSize,d.sky);
    if("serif".equals(a.store.string("typeface","sans")))name.setTypeface(Typeface.SERIF);
    else d.weight(name,490);
    name.setGravity(Gravity.CENTER);
    name.setShadowLayer(d.dp(4),0,d.dp(1),0xbf000510);
    name.setMaxLines(1);
    name.setEllipsize(TextUtils.TruncateAt.END);
    name.setPadding(d.dp(1),d.dp(5),d.dp(1),0);
    name.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    return name;
  }

  @Override protected void onMeasure(int widthSpec,int heightSpec){
    int width=MeasureSpec.getSize(widthSpec);
    int side=Math.min(width,d.dp(486));
    int h=resolveSize(Math.round(.78f*side)+slotHeight+d.dp(16),heightSpec);
    setMeasuredDimension(width,h);
    radius=Math.min(side*.39f, (h-slotHeight-d.dp(16))*.5f);
    radius=Math.max(0,radius);
    globe=radius*.49f;
    cx=width*.5f;cy=h*.5f;

    int hub=Math.round(Math.max(d.dp(48),globe*1.92f));
    pad.measure(exact(hub),exact(hub));
    for(int i=0;i<Orbit.SIZE;i++){
      if(tiles[i]==null)continue;
      int slot=Math.round(Math.min((i%3==0?1.15f:.79f)*radius,width-2*Math.abs(Orbit.x(i)*radius)-d.dp(5)));
      tiles[i].measure(exact(Math.max(d.dp(48),slot)),exact(slotHeight));
    }
  }
  private int exact(int pixels){return MeasureSpec.makeMeasureSpec(pixels,MeasureSpec.EXACTLY);}
  @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
    put(pad,cx,cy);
    for(int i=0;i<Orbit.SIZE;i++){
      if(tiles[i]!=null)put(tiles[i],cx+radius*Orbit.x(i),cy+radius*Orbit.y(i));
    }
  }
  private void put(View v,float x,float y) {
    int left=Math.round(x-v.getMeasuredWidth()*.5f), top=Math.round(y-v.getMeasuredHeight()*.5f);
    v.layout(left,top,left+v.getMeasuredWidth(),top+v.getMeasuredHeight());
  }

  private void stroke(Canvas c,float r,float start,float sweep,float width,int color){
    pen.setColor(color);
    pen.setStrokeWidth(width);
    pen.setStyle(Paint.Style.STROKE);
    pen.setStrokeCap(Paint.Cap.ROUND);
    c.drawArc(cx-r,cy-r,cx+r,cy+r,start,sweep,false,pen);
  }

  @Override protected void onDraw(Canvas c){
    if(radius<=0)return;
    float density=a.getResources().getDisplayMetrics().density;
    int gold=d.warm&0xffffff;
    // Leave gaps in the track for the actual icons and their names.
    for(int i=0;i<Orbit.SIZE;i++){
      float angle=i*60-90;
      stroke(c,radius,angle+16,28,.78f*density,0x54d9e5fa);
      float a0=(float)((angle+30)*Math.PI/180);
      float tx=(float)Math.cos(a0),ty=(float)Math.sin(a0);
      pen.setStyle(Paint.Style.FILL);
      pen.setColor(0xb4f8e8d4);
      c.drawCircle(cx+tx*radius,cy+ty*radius,1.52f*density,pen);
      if(tiles[i]==null&&!empty){
        stroke(c,radius,angle-16,32,.78f*density,0x32d9e5fa);
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(0x70e8e3d8);
        c.drawCircle(cx+Orbit.x(i)*radius,cy+Orbit.y(i)*radius,2.35f*density,pen);
      }
    }
    if(selected>=0){
      float ux=Orbit.x(selected),uy=Orbit.y(selected);
      pen.setStyle(Paint.Style.STROKE);
      pen.setStrokeWidth(1.55f*density);
      pen.setStrokeCap(Paint.Cap.ROUND);
      pen.setColor(gold|0xc1000000);
      c.drawLine(cx+ux*globe*.88f,cy+uy*globe*.88f,cx+ux*radius*.61f,cy+uy*radius*.61f,pen);
      pen.setColor(d.warm);
      pen.setStyle(Paint.Style.FILL);
      c.drawCircle(cx+ux*(radius*.63f),cy+uy*(radius*.63f),3.5f*density,pen);
      for(int side=-1;side<=1;side+=2){
        float mid=selected*60-90+side*22;
        stroke(c,radius,mid-5,10,1.8f*density,d.warm);
      }
    }else if(tracking)stroke(c,globe+6*density,0,360,1.5f*density,d.warm);
    planet.draw(c,cx,cy,globe*(1-.08f*press),rotation,tilt);
    if(pad.isFocused()&&!isInTouchMode())stroke(c,globe+d.dp(5),0,360,2*density,d.warm);
  }

  void mark(int slot){
    selected=slot;
    invalidate();
    for(int i=0;i<Orbit.SIZE;i++){
      View target=tiles[i];
      if(target==null) continue;
      LinearLayout tile=(LinearLayout)target;
      ImageView symbol=(ImageView)tile.getChildAt(0);
      if(symbol.getDrawable() instanceof Glyph) {
        if(i==slot)symbol.setColorFilter(d.warm);
        else symbol.clearColorFilter();
      }
      if(labels)((TextView)tile.getChildAt(1)).setTextColor(i==slot?d.warm:d.sky);
      float scale=i==slot?1.09f:1f;
      float alpha=slot==-1 || slot==i ||edit!=null?1f:.52f;
      target.animate().cancel();
      if(d.animated())target.animate().scaleX(scale).scaleY(scale).alpha(alpha)
        .translationX(slot==i?Orbit.x(i)*d.dp(6):0)
        .translationY(slot==i?Orbit.y(i)*d.dp(6):0)
        .setDuration(120).start();
      else {target.setAlpha(alpha);target.setScaleX(scale);target.setScaleY(scale);}
    }
  }

  @Override protected void onDetachedFromWindow(){
    if(release!=null)release.cancel();
    pad.removeCallbacks(pad.hint);
    super.onDetachedFromWindow();
  }

  private void settle(){
    if(release!=null)release.cancel();
    if(!d.animated()){
      press=rotation=tilt=0;invalidate();return;
    }
    float spin=rotation,lean=tilt,shrink=press;
    release=ValueAnimator.ofFloat(1,0);
    release.setInterpolator(new android.view.animation.PathInterpolator(.17f,.86f,.22f,1));
    release.setDuration(360);
    release.addUpdateListener(v->{
      float f=(float)v.getAnimatedValue();
      rotation=spin*f;tilt=lean*f;press=shrink*f;invalidate();
    });
    release.start();
  }

  private final class Pad extends View {
    private float downX,downY;
    private boolean moved,aborted,held;
    private final Runnable hint=()->{
      if(!tracking || moved||aborted)return;
      held=true;
      if(feedback!=null)feedback.show(true,null,false);
      a.haptic();
      invalidate();
    };

    Pad(){
      super(OrbitView.this.a);
      setFocusable(true);
      setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
      setContentDescription(edit!=null||empty?a.t("Выбрать приложения","Choose apps"):a.t("Поиск приложений","Search apps"));
      setOnClickListener(v->{
        a.haptic();
        if(edit!=null||empty)a.go(MainActivity.Page.PICK);
        else a.search();
      });
    }
    @Override public boolean onTouchEvent(MotionEvent e){
      if(edit!=null||empty)return super.onTouchEvent(e);
      switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN->{
          if(release!=null) release.cancel();
          getParent().requestDisallowInterceptTouchEvent(true);
          downX=e.getX();downY=e.getY();
          moved=aborted=held=false;
          tracking=true;
          press=d.animated()?1:0;
          postDelayed(hint,310);
          OrbitView.this.invalidate();
        }
        case MotionEvent.ACTION_MOVE->{
          if(tracking&&!aborted)update(e);
        }
        case MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_CANCEL->{
          aborted=true;finish(false);
        }
        case MotionEvent.ACTION_UP->{
          if(tracking&&!aborted){
            update(e);
            finish(true);
          }
        }
      }
      return true;
    }

    private void update(MotionEvent e){
      float dx=e.getX()-downX,dy=e.getY()-downY;
      if(!moved&&Math.hypot(dx,dy)<Math.max(slop*1.5f,d.dp(12)))return;
      moved=true;
      removeCallbacks(hint);
      float x=e.getX()-getWidth()*.5f,y=e.getY()-getHeight()*.5f;
      int next=Orbit.direction(x,y,Math.max(d.dp(34),globe*.62f),selected);
      if(next>=0&&(!filled[next]||Math.hypot(dx,dy)<d.dp(26)))next=-1;
      if(next!=selected){
        mark(next);
        if(next>=0)a.haptic();
      }
      if(feedback!=null)feedback.show(true,next<0?null:titles[next],next<0);
      if(d.animated()){
        rotation=Math.max(-1.12f,Math.min(1.12f,dx/radius*1.2f));
        tilt=Math.max(-9f,Math.min(9f,dy/radius*10));
      }
      OrbitView.this.invalidate();
    }
    private void finish(boolean commit){
      removeCallbacks(hint);
      if(!tracking)return;
      int hit=selected;
      tracking=false;
      getParent().requestDisallowInterceptTouchEvent(false);
      if(commit&&moved&&hit>=0)a.store.set("orbitLearned",true);
      if(feedback!=null)feedback.show(false,null,false);
      mark(-1);
      settle();
      if(!commit)return;
      if(!moved){if(!held)performClick();return;}
      if(hit>=0&&tiles[hit]!=null){
        tiles[hit].performClick();
      }
    }
  }
}
