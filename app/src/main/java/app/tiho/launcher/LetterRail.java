package app.tiho.launcher;

import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.*;
import java.util.function.Consumer;

/** A single adjustable control. All rows remain reachable without using the rail. */
final class LetterRail extends View {
  private final MainActivity a;
  private final Design d;
  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Consumer<String> select;
  private final List<String> letters=new ArrayList<>();
  private float step,first;
  private int selected=-1,previous;
  private boolean pressed;

  LetterRail(MainActivity a, Consumer<String> select){
    super(a);
    this.a=a;
    d=a.d;
    this.select=select;
    p.setTypeface(d.font);
    p.setTextAlign(Paint.Align.CENTER);
    setFocusable(true);
    setClickable(true);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    setContentDescription(a.t("Фильтр по первой букве","Filter by initial"));
  }

  void setLetters(Collection<String> items,String active){
    letters.clear();
    letters.addAll(items);
    selected=letters.indexOf(active);
    spacing();
    invalidate();
  }
  void reset(){
    selected=-1;
    invalidate();
  }
  @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){spacing();}
  private void spacing(){
    int n=letters.size();
    if(n==0)return;
    step=Math.min(d.dp(29),(getHeight()-2f*d.dp(9))/n);
    first=(getHeight()-step*(n-1))*.5f;
  }
  @Override protected void onDraw(Canvas c){
    if(letters.isEmpty()||step<=0)return;
    float x=getWidth()*.59f;
    float size=Math.min(d.dp(14),d.dp(12)*a.getResources().getConfiguration().fontScale);
    int interval=Math.max(1,(int)Math.ceil(size*1.12f/step));
    for(int i=0;i<letters.size();i++){
      float y=first+i*step;
      boolean current=selected==i;
      if(current){
        p.setColor(d.accent);
        c.drawCircle(x,y,d.dp(pressed?16:13),p);
      }else if(selected!=-1&&Math.abs(i-selected)*step<d.dp(22))continue;
      if(!current&&i%interval!=0){
        if(interval==2){p.setColor(d.muted);c.drawCircle(x,y,d.dp(.8f),p);}
        continue;
      }
      p.setColor(current?d.onAccent:d.muted);
      p.setTextSize(current&&pressed?d.dp(18):size);
      p.setFakeBoldText(current);
      c.drawText(letters.get(i),x,y-(p.ascent()+p.descent())*.46f,p);
    }
  }
  private void choose(int i){
    if(i==selected)return;
    selected=i;
    a.haptic();
    invalidate();
    select.accept(i<0?null:letters.get(i));
  }

  private int position(float y){
    if(step<=0)return -1;
    return Math.max(0,Math.min(letters.size()-1,Math.round((y-first)/step)));
  }

  @Override public boolean onTouchEvent(MotionEvent e){
    if(letters.isEmpty()||step<=0)return false;
    switch(e.getActionMasked()){
      case MotionEvent.ACTION_DOWN->{
        if(e.getY()<first-step||e.getY()>first+step*letters.size())return false;
        getParent().requestDisallowInterceptTouchEvent(true);
        previous=selected;
        pressed=true;
        choose(position(e.getY()));
        invalidate();
      }
      case MotionEvent.ACTION_MOVE->{if(pressed)choose(position(e.getY()));}
      case MotionEvent.ACTION_UP->{
        if(pressed)choose(position(e.getY()));
        end();
        performClick();
      }
      case MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_CANCEL->{
        if(pressed)choose(previous);
        end();
      }
    }
    return true;
  }
  private void end(){
    pressed=false;
    getParent().requestDisallowInterceptTouchEvent(false);
    invalidate();
  }
  @Override public boolean performClick(){super.performClick();return true;}

  @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
    super.onInitializeAccessibilityNodeInfo(info);
    info.setClassName(android.widget.SeekBar.class.getName());
    info.setScrollable(true);
    info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,0,letters.size(),selected+1));
    info.setText(selected<0?a.t("Все буквы","All initials"):letters.get(selected));
    if(selected<letters.size()-1)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
    if(selected>=0)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
  }
  @Override public boolean performAccessibilityAction(int action,Bundle args){
    if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD && selected<letters.size()-1){choose(selected+1);return true;}
    if(action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD && selected>=0){choose(selected-1);return true;}
    if(action==AccessibilityNodeInfo.ACTION_CLICK) {choose(selected>=0?-1:0);return true;}
    return super.performAccessibilityAction(action,args);
  }
  @Override public boolean onKeyDown(int key,KeyEvent event){
    if(key==KeyEvent.KEYCODE_DPAD_UP&&selected>=0){choose(selected-1);return true;}
    if(key==KeyEvent.KEYCODE_DPAD_DOWN&&selected<letters.size()-1){choose(selected+1);return true;}
    if(key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_DPAD_CENTER){choose(selected>=0?-1:0);return true;}
    return super.onKeyDown(key,event);
  }
}
