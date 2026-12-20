package app.tiho.launcher;

import java.util.*;

/** One six-way marking menu. Slot zero is at twelve o'clock, then clockwise. */
final class Orbit {
  static final int SIZE=6;
  static final double STEP=2*Math.PI/SIZE;

  static float x(int slot) { return (float)Math.sin(slot*STEP); }
  static float y(int slot) { return -(float)Math.cos(slot*STEP); }

  /** Hysteresis keeps the selected target stable near sector boundaries. */
  static int direction(float dx,float dy, float threshold,int previous){
    double length=Math.hypot(dx,dy);
    if(length < (previous<0?threshold:threshold*.78f) || length==0) return -1;
    if(previous>=0 && (x(previous)*dx+y(previous)*dy)/length > Math.cos(STEP*.59)) return previous;
    double angle=Math.atan2(dx,-dy);
    return ((int)Math.round(angle/STEP)+SIZE)%SIZE;
  }

  static int count(List<String> slots){return Math.max(1,(slots.size()+SIZE-1)/SIZE);}
  static String at(List<String> slots,int slot) {
    return slot<0 || slot>=slots.size() ? "" : slots.get(slot);
  }

  /** Preserve every surviving direction. Only retire whole vacant rings. */
  static List<String> arrange(List<String> previous,List<String> favorites){
    LinkedHashSet<String> pending=new LinkedHashSet<>(favorites);
    pending.remove("");
    List<String> result=new ArrayList<>();
    for(String id:previous) result.add(pending.remove(id)?id:"");
    int next=0;
    for(String id:pending) {
      while(next<result.size()&&!result.get(next).isEmpty()) next++;
      if(next<result.size())result.set(next,id);
      else result.add(id);
      next++;
    }
    return compact(result);
  }

  static List<String> compact(List<String> slots) {
    List<String> result=new ArrayList<>();
    for(int i=0;i<slots.size();i+=SIZE) {
      List<String> page=slots.subList(i,Math.min(slots.size(),i+SIZE));
      boolean empty=true;
      for(String id:page) if(!id.isEmpty()){empty=false;break;}
      if(!empty) result.addAll(page);
    }
    while(!result.isEmpty()&&result.get(result.size()-1).isEmpty()) result.remove(result.size()-1);
    return result;
  }

  static List<String> swap(List<String> slots,int from,int to) {
    List<String> changed=new ArrayList<>(slots);
    if(from<0||to<0||from>=slots.size()||to>count(slots)*SIZE+SIZE-1) return changed;
    while(changed.size()<=to)changed.add("");
    Collections.swap(changed,from,to);
    return compact(changed);
  }

  static List<String> occupied(List<String> slots) {
    List<String> result=new ArrayList<>(slots.size());
    for(String id:slots) if(!id.isEmpty())result.add(id);
    return result;
  }
}
