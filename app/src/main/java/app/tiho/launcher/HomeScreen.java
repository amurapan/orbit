package app.tiho.launcher;

import android.content.Intent;
import android.graphics.*;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

final class HomeScreen {
  private final MainActivity a;
  private final Design d;
  private final boolean wide,compact,pinned;
  private final int height;
  private final List<String> seats;
  private final int rings;
  private View normal;
  private LinearLayout response;
  private TextView target,tip;
  private View hint;
  private boolean tracking,lastCancel;
  private String lastText;

  HomeScreen(MainActivity a){
    this.a=a;
    d=a.d;
    var metrics=a.getResources().getDisplayMetrics();
    height=Math.round(metrics.heightPixels/metrics.density);
    wide=a.contentWidthDp()>=520&&height<570;
    compact=height<715;
    pinned=a.store.widgets().stream().anyMatch(w->w.home);
    seats=a.store.slots();
    List<String> hidden=a.store.list("hidden");
    if(!hidden.isEmpty()){
      for(int i=0;i<seats.size();i++)if(hidden.contains(seats.get(i)))seats.set(i,"");
    }
    rings=Orbit.count(seats);
    a.orbitPage=Math.max(0,Math.min(a.orbitPage,rings-1));
  }

  View build(){
    LinearLayout base=d.column();
    LinearLayout content=d.column();
    content.setGravity(Gravity.CENTER_HORIZONTAL);
    content.setOnLongClickListener(v->{a.haptic();a.homeMenu();return true;});
    boolean small=compact||pinned;
    int inset=wide?4:small?6:14;
    content.setPadding(0,d.dp(inset),0,d.dp(wide?5:0));
    if(wide){
      LinearLayout landscape=d.row();
      LinearLayout info=d.column();
      info.setGravity(Gravity.CENTER);
      info.addView(glance());
      note(info);
      if(rings>1)info.addView(pageControl());
      info.addView(actions());
      landscape.addView(info,new LinearLayout.LayoutParams(0,-2,.94f));
      landscape.addView(orbit(),new LinearLayout.LayoutParams(0,-2,1.06f));
      content.addView(landscape,new LinearLayout.LayoutParams(-1,0,1));
      widgets(content);
    }else{
      if(!pinned)air(content,.66f);
      content.addView(glance(),d.sized(-1,-2));
      note(content);
      if(pinned)widgets(content);
      air(content,1.18f);
      content.addView(orbit(),d.sized(-1,-2));
      if(rings>1)content.addView(pageControl());
      else if(seats.isEmpty()&&!a.loading){
        TextView choose=d.button(a.t("Выбрать избранное","Choose favorites"),()->a.go(MainActivity.Page.PICK));
        choose.setTextColor(d.warm);
        content.addView(choose);
      }else if(!pinned&&!compact){
        hint=d.button(a.t("Проведи к значку или коснись планеты для поиска","Slide to an app or tap the planet to search"),this::guide);
        ((TextView)hint).setTextColor(0xffd2dbea);
        ((TextView)hint).setTextSize(13);
        hint.setVisibility(a.store.bool("orbitLearned",false)||seats.isEmpty()?View.INVISIBLE:View.VISIBLE);
        content.addView(hint,new LinearLayout.LayoutParams(-2,-2));
      }
      air(content,.76f);
    }
    ScrollView scroll=a.scroll(content);
    scroll.setFillViewport(true);
    scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
    base.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    if(!wide)base.addView(actions(),d.sized(-1,-2));
    return base;
  }

  private void air(LinearLayout container,float amount) {
    container.addView(new View(a),new LinearLayout.LayoutParams(1,d.dp(compact||pinned?1:5),amount));
  }

  private View orbit(){
    OrbitView wheel=new OrbitView(a,seats,a.orbitPage,this::feedback,null);
    FrameLayout frame=new FrameLayout(a);
    int max=wide?Math.max(270,Math.min(330,height-62)):
      compact?Math.max(275,height-269):pinned?Math.max(284,Math.min(390,height-454)):530;
    frame.addView(wheel,new FrameLayout.LayoutParams(Math.min(d.dp(max),d.dp(wide?a.contentWidthDp()/2:a.contentWidthDp())),-2,Gravity.CENTER));
    return frame;
  }

  private void widgets(LinearLayout parent){
    LinearLayout stack=d.column();
    stack.setPadding(d.dp(18),0,d.dp(18),0);
    for(Store.Widget w:a.store.widgets())if(w.home){
      stack.addView(new WidgetScreen(a).card(w));
      stack.addView(d.space(10));
    }
    if(a.store.pending()>=0){
      TextView cancel=d.button(a.t("Отменить добавление виджета","Cancel widget setup"),()->{a.widgets.cancel();a.render();});
      cancel.setTextColor(d.sky);
      d.frost(cancel,20,false);
      stack.addView(cancel);
    }
    parent.addView(stack,d.sized(-1,-2));
  }

  private void note(LinearLayout parent){
    if(!a.store.bool("serene",false))return;
    String note=a.store.string("intention",a.t("Написать заметку","Write a note"));
    TextView memo=d.text(note,15,d.sky);
    memo.setGravity(Gravity.CENTER);
    memo.setPadding(d.dp(22),d.dp(8),d.dp(22),d.dp(8));
    memo.setMinHeight(d.dp(48));
    d.tappable(memo,note+". "+a.t("Изменить заметку","Edit note"),this::editIntention);
    parent.addView(memo);
  }

  private CharSequence digits(String format){
    android.text.SpannableString value=new android.text.SpannableString(format);
    int i=format.indexOf(':');
    value.setSpan(new android.text.style.ForegroundColorSpan(d.warm),i,i+1,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    return value;
  }

  private View glance(){
    FrameLayout frame=new FrameLayout(a);
    LinearLayout stack=d.column();
    normal=stack;
    stack.setGravity(Gravity.CENTER);
    boolean clockOn=a.store.bool("clock",true);
    boolean small=wide||compact||pinned;
    if(clockOn){
      TextClock clock=new TextClock(a);
      d.weight(clock,370);
      clock.setFormat12Hour(digits("h:mm"));
      clock.setFormat24Hour(digits("HH:mm"));
      clock.setIncludeFontPadding(false);
      clock.setTextColor(d.sky);
      clock.setLetterSpacing(-.04f);
      clock.setSingleLine();
      clock.setGravity(Gravity.CENTER);
      clock.setAutoSizeTextTypeUniformWithConfiguration(26,wide?53:small?64:84,1,TypedValue.COMPLEX_UNIT_DIP);
      clock.setPadding(d.dp(wide?29:52),0,d.dp(wide?29:52),0);
      clock.setMinHeight(d.dp(48));
      d.tappable(clock,null,()->a.open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
      stack.addView(clock,d.sized(-1,wide?68:small?80:101));
    }
    if(a.store.bool("date",true)){
      TextView date=new androidx.appcompat.widget.AppCompatTextView(a) {
            final Runnable day =
                new Runnable() {
                  public void run() {
                    String s =
                        new SimpleDateFormat(a.t("EEEE   ·   d MMMM", "EEEE   ·   MMMM d"), a.locale())
                            .format(new Date());
                    String displayDate = s.substring(0, 1).toUpperCase(a.locale()) + s.substring(1);
                    setText(displayDate);
                    postDelayed(this, 60000 - System.currentTimeMillis() % 60000);
                  }
                };

            protected void onWindowVisibilityChanged(int v) {
              super.onWindowVisibilityChanged(v);
              removeCallbacks(day);
              if (v == VISIBLE && isAttachedToWindow()) day.run();
            }

            protected void onAttachedToWindow() {
              super.onAttachedToWindow();
              removeCallbacks(day);
              day.run();
            }

            protected void onDetachedFromWindow() {
              removeCallbacks(day);
              super.onDetachedFromWindow();
            }
          };

      d.weight(date,480);
      date.setTextSize(wide||small?14:16);
      date.setTextColor(d.sky);
      date.setIncludeFontPadding(false);
      date.setGravity(Gravity.CENTER);
      date.setMinHeight(d.dp(48));
      int horiz=wide?12:clockOn?19:54;
      date.setPadding(d.dp(horiz),0,d.dp(horiz),0);
      d.tappable(date,null,()->openDay(a,System.currentTimeMillis()));
      LinearLayout.LayoutParams lp=d.sized(-1,-2);
      if(clockOn)lp.topMargin=-d.dp(small?13:12);
      stack.addView(date,lp);
    }
    frame.addView(stack,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
    response=d.column();
    response.setGravity(Gravity.CENTER);
    target=d.strong("",wide?22:32,d.sky);
    target.setGravity(Gravity.CENTER);
    target.setMaxLines(1);
    target.setEllipsize(android.text.TextUtils.TruncateAt.END);
    tip=d.text("",wide?12:14,d.warm);
    tip.setGravity(Gravity.CENTER);
    tip.setPadding(0,d.dp(5),0,0);
    response.addView(target);
    response.addView(tip);
    response.setVisibility(View.INVISIBLE);
    response.setPadding(d.dp(16),0,d.dp(16),0);
    frame.addView(response,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
    frame.setMinimumHeight(d.dp(56));
    return frame;
  }

  private void feedback(boolean active,String name,boolean canceled){
    if(tracking==active&&Objects.equals(name,lastText)&&lastCancel==canceled)return;
    lastCancel=canceled;
    lastText=name;tracking=active;
    normal.setVisibility(active?View.INVISIBLE:View.VISIBLE);
    response.setVisibility(active?View.VISIBLE:View.INVISIBLE);
    if(active){
      target.setText(name!=null?name:canceled?a.t("Отмена","Cancel"):a.t("Выбери значок","Choose an app"));
      tip.setText(name!=null?a.t("Отпусти, чтобы открыть","Release to open"):
         canceled?a.t("Отпусти или выбери другое направление","Release or try another direction"):
         a.t("Проведи к нему, не отрывая пальца","Slide there without lifting your finger"));
      if(hint!=null) hint.setVisibility(View.INVISIBLE);
    }else if(hint!=null&&!a.store.bool("orbitLearned",false))hint.setVisibility(View.VISIBLE);
  }

  private View pageControl(){
    LinearLayout row=d.row();
    row.setGravity(Gravity.CENTER);
    ImageView prev=d.iconButton("back",a.t("Предыдущая орбита","Previous orbit"),()->a.changeOrbit(-1));
    prev.setColorFilter(d.sky);
    row.addView(prev,d.sized(48,48));
    TextView number=d.text((a.orbitPage+1)+"  /  "+rings,14,d.warm);
    number.setGravity(Gravity.CENTER);
    d.tappable(number,a.t("Орбита ","Orbit ")+(a.orbitPage+1),()->a.go(MainActivity.Page.EDIT));
    row.addView(number,d.sized(68,48));
    ImageView next=d.iconButton("chevron",a.t("Следующая орбита","Next orbit"),()->a.changeOrbit(1));
    next.setColorFilter(d.sky);
    row.addView(next,d.sized(48,48));
    return row;
  }

  private View actions(){
    LinearLayout row=d.row();
    row.setPadding(d.dp(wide?3:14),d.dp(compact?2:8),d.dp(wide?3:14),d.dp(compact?6:14));
    action(row,"list",a.t("Приложения","Apps"),a.t("Все приложения","All apps"),()->a.go(MainActivity.Page.APPS));
    ImageView menu=d.iconButton("sliders",a.t("Меню главного экрана","Home menu"),a::homeMenu);
    menu.setColorFilter(d.warm);
    row.addView(menu,d.sized(48,48));
    action(row,"tiles",a.t("Виджеты","Widgets"),a.t("Виджеты","Widgets"),()->a.go(MainActivity.Page.WIDGETS));
    return row;
  }
  private void action(LinearLayout container,String symbol,String label,String desc,Runnable fn){
    LinearLayout row=d.row();
    row.setGravity(Gravity.CENTER);
    row.setMinimumHeight(d.dp(52));
    row.addView(d.icon(symbol,d.sky),d.sized(21,21));
    if(!wide&&a.contentWidthDp()>=335&&a.getResources().getConfiguration().fontScale<1.35f){
      TextView title=d.text(label,14,d.sky);
      d.weight(title,510);
      title.setPadding(d.dp(8),0,0,0);
      row.addView(title);
    }
    d.tappable(row,desc,fn);
    row.setBackground(d.ripple(0,20));
    container.addView(row,d.flex());
  }
  private void guide(){
    a.dialog(a.alert(a.t("Запуск по направлению","Launch by direction")).setMessage(a.t(
      "Проведи от планеты в сторону приложения и отпусти палец. Дотягиваться до значка не нужно. Верни палец к центру для отмены.\n\nКасание планеты открывает поиск. Любой значок можно нажать напрямую.",
      "Slide from the planet toward an app and lift your finger. No need to reach the icon. Move back to the center to cancel.\n\nTap the planet to search. Tap any icon to open it directly."))
      .setPositiveButton(a.t("Понятно","Got it"),(x,w)->{a.store.set("orbitLearned",true);hint.setVisibility(View.INVISIBLE);}).create());
  }

  static void openDay(MainActivity a, long millis) {
    a.open(
        new Intent(
            Intent.ACTION_VIEW,
            CalendarContract.CONTENT_URI
                .buildUpon()
                .appendPath("time")
                .appendPath(Long.toString(millis))
                .build()));
  }

  private void editIntention() {
    EditText input = d.field(a.t("Моя заметка", "My note"));
    input.setSingleLine(false);
    input.setMaxLines(3);
    input.setText(a.store.string("intention", ""));
    input.setFilters(
        new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(120)});
    LinearLayout box = d.column();
    d.pad(box, 20);
    box.addView(input);
    a.dialog(
        a.alert(a.t("Заметка", "Note"))
            .setView(box)
            .setNegativeButton(a.t("Отмена", "Cancel"), null)
            .setPositiveButton(
                a.t("Сохранить", "Save"),
                (v, w) -> {
                  String s = input.getText().toString().trim();
                  a.store.set("intention", s);
                  if (s.isEmpty()) a.store.set("serene", false);
                  a.render();
                })
            .create());
  }
}
