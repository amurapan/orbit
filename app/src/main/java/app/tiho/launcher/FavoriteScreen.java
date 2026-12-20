package app.tiho.launcher;

import android.view.*;
import android.widget.*;
import java.util.*;

/** Edit the very same six directions that will be available on Home. */
final class FavoriteScreen {
  private final MainActivity a;
  private final Design d;
  private final List<String> seats;
  private final int count;

  FavoriteScreen(MainActivity a){
    this.a=a;
    d=a.d;
    seats=a.store.slots();
    count=Orbit.count(seats);
    a.orbitPage=Math.max(0,Math.min(count-1,a.orbitPage));
    if(Orbit.at(seats,a.editingSlot).isEmpty())a.editingSlot=-1;
  }
  View build(){
    LinearLayout base=d.column();
    LinearLayout toolbar=d.row();
    toolbar.setPadding(d.dp(12),d.dp(8),d.dp(10),d.dp(6));
    ImageView back=button("back",a.t("Назад","Back"),a::back);
    toolbar.addView(back,d.sized(48,48));
    toolbar.addView(d.strong(a.t("Избранное","Favorites"),22,d.sky),d.flex());
    TextView done=d.button(a.t("Готово","Done"),()->{a.editingSlot=-1;a.back();});
    d.weight(done,600);
    done.setTextColor(d.warm);
    toolbar.addView(done);
    base.addView(toolbar);

    LinearLayout body=d.column();
    body.setGravity(Gravity.CENTER);
    body.setPadding(0,d.dp(8),0,d.dp(10));
    boolean moving=a.editingSlot!=-1;
    if(count>1) {
      LinearLayout pages=d.row();
      pages.setGravity(Gravity.CENTER);
      pages.addView(button("back",a.t("Предыдущая орбита","Previous orbit"),()->a.changeOrbit(-1)),d.sized(48,48));
      TextView label=d.text(a.t("Орбита ","Orbit ")+(a.orbitPage+1)+a.t(" из "," of ")+count,16,d.sky);
      label.setGravity(Gravity.CENTER);
      label.setPadding(d.dp(12),0,d.dp(12),0);
      pages.addView(label);
      pages.addView(button("chevron",a.t("Следующая орбита","Next orbit"),()->a.changeOrbit(1)),d.sized(48,48));
      body.addView(pages);
    }
    String selected=Orbit.at(seats,a.editingSlot);
    Apps.Entry app=moving?a.entry(selected):null;
    String name=app!=null?a.name(app):a.store.alias(selected,a.t("Недоступно","Unavailable"));
    if(moving){
      TextView title=d.strong(name,21,d.warm);
      title.setGravity(Gravity.CENTER);
      title.setMaxLines(2);
      title.setEllipsize(android.text.TextUtils.TruncateAt.END);
      title.setPadding(d.dp(24),d.dp(4),d.dp(24),d.dp(2));
      body.addView(title);
    }
    TextView hint=d.text(moving?
        a.t("Нажми на новое место. Если оно занято, приложения поменяются местами.",
          "Tap a new spot. If it’s taken, the apps will swap places."):
        seats.isEmpty()?a.t("Нажми на плюс, чтобы выбрать приложение для этого направления.",
                         "Tap a plus to set an app for that direction."):
          a.t("Выбери значок, чтобы переместить его, заменить или убрать.",
          "Choose an icon to move, replace or remove it."),15,d.sky);
    hint.setGravity(Gravity.CENTER);
    hint.setLineSpacing(d.dp(3),1);
    hint.setMinLines(2);
    hint.setPadding(d.dp(30),d.dp(8),d.dp(30),d.dp(16));
    body.addView(hint);
    OrbitView wheel=new OrbitView(a,seats,a.orbitPage,null,this::choose);
    if(moving&&a.editingSlot/Orbit.SIZE==a.orbitPage)wheel.mark(a.editingSlot%Orbit.SIZE);
    body.addView(wheel,d.sized(Math.min(a.contentWidthDp(),425),-2));

    ScrollView scroll=a.scroll(body);
    scroll.setFillViewport(true);
    base.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

    LinearLayout controls=d.column();
    controls.setPadding(d.dp(18),d.dp(6),d.dp(18),d.dp(12));
    if(moving){
      LinearLayout row=d.row();
      row.addView(textButton(a.t("Заменить","Replace"),()->pick(a.editingSlot)),d.flex());
      TextView remove=textButton(a.t("Убрать","Remove"),()->{
        seats.set(a.editingSlot,"");
        a.store.saveSlots(seats);
        a.editingSlot=-1;
        a.render();
      });
      remove.setTextColor(0xffffb1a8);
      remove.setContentDescription(a.t("Убрать ","Remove ")+name);
      row.addView(remove,d.flex());
      controls.addView(row);
      controls.addView(textButton(a.t("Отмена","Cancel"),()->{a.editingSlot=-1;a.render();}));
    }else{
      TextView add=d.primary(a.t("Выбрать приложения","Choose apps"),()->a.go(MainActivity.Page.PICK));
      add.setTextColor(0xff101724);
      add.setTextSize(16);
      add.setBackground(d.ripple(d.warm,20));
      add.setMinHeight(d.dp(54));
      controls.addView(add);
    }
    base.addView(controls);
    return base;
  }

  private TextView textButton(String title,Runnable action){
    TextView button=d.button(title,action);
    button.setTextColor(d.sky);
    button.setTextSize(15);
    return button;
  }
  private ImageView button(String icon,String name,Runnable fn){
    ImageView v=d.iconButton(icon,name,fn);
    v.setColorFilter(d.sky);
    return v;
  }
  private void pick(int position){
    a.addingSlot=position;
    a.go(MainActivity.Page.PICK);
  }
  private void choose(int position){
    if(a.editingSlot==-1){
      if(Orbit.at(seats,position).isEmpty()){pick(position);return;}
      a.editingSlot=position;
    }else{
      if(a.editingSlot!=position){
        String moved=seats.get(a.editingSlot);
        List<String> swapped=Orbit.swap(seats,a.editingSlot,position);
        a.store.saveSlots(swapped);
        a.orbitPage=swapped.indexOf(moved)/Orbit.SIZE;
      }
      a.editingSlot=-1;
    }
    a.render();
  }
}
