package app.tiho.launcher;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.text.Collator;
import java.util.*;

final class AppScreen {
  private final MainActivity a;
  private final Design d;
  private final boolean hidden, picker, one;
  private final List<Row> all = new ArrayList<>(), visible = new ArrayList<>();
  private final Set<String> favorites;
  private final Adapter adapter = new Adapter();
  private boolean rows;
  private int iconSize;
  private TextView empty;
  private GridView list;
  private LinearLayout header;
  private ImageView switcher;
  private EditText input;
  private LetterRail rail;
  private View initialBar;
  private TextView initialLabel;
  private String initial;
  private final Set<String> initials=new LinkedHashSet<>();

  AppScreen(MainActivity a) {
    this.a = a;
    d = a.d;
    hidden = a.page == MainActivity.Page.HIDDEN;
    picker = a.page == MainActivity.Page.PICK;
    one=picker&&a.addingSlot>=0;
    favorites = new LinkedHashSet<>(a.store.list("favorites"));
    rows = hidden || picker || a.store.bool("listMode", true);
  }

  View build(boolean focusSearch) {
    LinearLayout col = d.column();
    View action = null;
    if (picker&&!one) {
      TextView done = d.button(a.t("Готово", "Done"), a::back);
      done.setTextColor(d.accent);
      d.weight(done, 640);
      action = done;
    } else if (!hidden&&!one) {
      switcher =
          d.iconButton(
              "list",
              "",
              () -> {
                int start = list.getFirstVisiblePosition();
                if(clearInitial())start=0;
                rows = !rows;
                a.store.set("listMode", rows);
                updateLayout();
                list.setSelection(start);
                d.enter(list);
              });
      action = switcher;
    }
    header =
        a.header(
            hidden
                ? a.t("Скрытые", "Hidden apps")
                : picker ? a.t("Выбрать", "Choose apps") : a.t("Приложения", "Apps"),
            action);
    col.addView(header);
    input = d.field(a.t("Найти приложение", "Find an app"));
    input.setContentDescription(a.t("Поиск приложений", "Search apps"));
    col.addView(
        d.searchBox(
            input,
            a.query,
            q -> {
              a.query = q;
              initial=null;
              if(rail!=null)rail.reset();
              filter();
              list.setSelection(0);
            }));
    if(one){
      TextView placement=d.text(a.t("Выбери приложение для этого места. Значком галочки отмечены уже занятые направления.","Choose an app for this spot. A check marks apps already on an orbit."),14,d.muted);
      placement.setPadding(d.dp(5),d.dp(10),d.dp(5),0);
      col.addView(placement);
    }
    if (hidden) {
      TextView hint =
          d.text(
              a.t(
                  "Нажми на приложение, чтобы вернуть его в общий список.",
                  "Tap an app to show it in the library again."),
              14,
              d.muted);
      hint.setPadding(d.dp(5), d.dp(14), d.dp(5), d.dp(3));
      col.addView(hint);
    }

    FrameLayout panel = new FrameLayout(a);
    list = new GridView(a);
    list.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
    list.setSelector(new ColorDrawable(Color.TRANSPARENT));
    list.setVerticalScrollBarEnabled(false);
    list.setOnItemClickListener((parent, view, index, id) -> activate(visible.get(index)));
    if (!picker)
      list.setOnItemLongClickListener(
          (parent, view, index, id) -> {
            a.haptic();
            a.appMenu(visible.get(index).entry);
            return true;
          });
    updateLayout();
    empty = d.text("", 16, d.muted);
    empty.setGravity(Gravity.CENTER);
    d.pad(empty, 20);
    empty.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    LinearLayout library=d.row();
    LinearLayout results=d.column();
    LinearLayout bar=d.row();
    initialBar=bar;
    bar.setVisibility(View.GONE);
    initialLabel=d.strong("",30,d.accent);
    initialLabel.setPadding(d.dp(8),0,0,0);
    initialLabel.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    bar.addView(initialLabel,d.flex());
    TextView clearInitial=d.button(a.t("Все буквы","All initials"),this::clearInitial);
    clearInitial.setTextColor(d.accent);
    clearInitial.setCompoundDrawables(null,null,d.glyph("close",d.accent,18),null);
    clearInitial.setCompoundDrawablePadding(d.dp(6));
    bar.addView(clearInitial);
    results.addView(bar);
    FrameLayout items=new FrameLayout(a);
    items.addView(list);
    items.addView(empty);
    results.addView(items,new LinearLayout.LayoutParams(-1,0,1));
    library.addView(results,new LinearLayout.LayoutParams(0,-1,1));
    rail=new LetterRail(a,letter->{
      initial=letter;
      filter();
      list.setSelection(0);
    });
    library.addView(rail,d.sized(48,-1));
    panel.addView(library);
    list.setEmptyView(empty);
    col.addView(panel, new LinearLayout.LayoutParams(-1, 0, 1));

    input.setOnEditorActionListener(
        (v, actionId, key) -> {
          if ((actionId == EditorInfo.IME_ACTION_GO
                  || key != null
                      && key.getKeyCode() == KeyEvent.KEYCODE_ENTER
                      && key.getAction() == KeyEvent.ACTION_DOWN)
              && !visible.isEmpty()) {
            activate(visible.get(0));
            return true;
          }
          return false;
        });
    refresh();
    a.onKeyboard(
        () -> {
          boolean compact =
              a.keyboardVisible() || a.getResources().getConfiguration().screenHeightDp < 480;
          header.setPadding(0, d.dp(compact ? 0 : 13), 0, d.dp(compact ? 6 : 16));
          panel.setPadding(0, d.dp(compact ? 8 : 18), 0, 0);
          adjustRail();
          if (compact
              && !picker
              && a.getResources().getConfiguration().screenHeightDp < 480
              && a.keyboardVisible()) header.setVisibility(View.GONE);
          else header.setVisibility(View.VISIBLE);
        });
    if (focusSearch || !picker && !hidden && a.store.bool("autoKeyboard", false)) {
      input.postDelayed(
          () -> {
            if (input.isAttachedToWindow() && a.page == MainActivity.Page.APPS) {
              input.requestFocus();
              a.getSystemService(InputMethodManager.class)
                  .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
            }
          },
          140);
    } else {
      col.setFocusableInTouchMode(true);
      col.requestFocus();
    }
    return col;
  }

  private void updateLayout() {
    boolean large = a.getResources().getConfiguration().fontScale > 1.3f;
    int cols = rows ? 1 : large || a.contentWidthDp() < 350 ? 3 : a.contentWidthDp() > 490 ? 5 : 4;
    list.setNumColumns(cols);
    list.setVerticalSpacing(d.dp(2));
    list.setHorizontalSpacing(d.dp(6));
    iconSize = rows ? 38 : Math.min(54, Math.max(36, (a.contentWidthDp() - 36) / cols - 16));
    if (switcher != null) {
      switcher.setImageDrawable(d.glyph(rows ? "grid" : "list", d.ink, 24));
      switcher.setContentDescription(rows ? a.t("Сетка", "Grid view") : a.t("Список", "List view"));
    }
    list.setAdapter(adapter);
    adjustRail();
  }

  private void activate(Row row) {
    if(one){
      a.haptic();
      int index=a.addingSlot;
      List<String> slots=a.store.slots();
      if(index<0 || index>=Orbit.count(slots)*Orbit.SIZE){a.back();return;}
      int previous=slots.indexOf(row.entry.id);
      if(previous>=0) slots=Orbit.swap(slots,previous,index);
      else {
        while(slots.size()<=index) slots.add("");
        slots.set(index,row.entry.id);
      }
      a.store.saveSlots(slots);
      a.editingSlot=-1;
      a.orbitPage=a.store.slots().indexOf(row.entry.id)/Orbit.SIZE;
      a.back();
    }else if (picker) {
      a.haptic();
      if (!favorites.remove(row.entry.id)) favorites.add(row.entry.id);
      a.store.list("favorites", new ArrayList<>(favorites));
      if(favorites.contains(row.entry.id))a.orbitPage=a.store.slots().indexOf(row.entry.id)/Orbit.SIZE;
      adapter.notifyDataSetChanged();
    } else if (hidden) {
      a.haptic();
      a.store.toggle("hidden", row.entry.id);
      refresh();
    } else a.launch(row.entry);
  }

  void refresh() {
    all.clear();
    Set<String> excluded = new HashSet<>(a.store.list("hidden"));
    for (Apps.Entry e : a.entries)
      if (excluded.contains(e.id) == hidden) all.add(new Row(e, a.name(e)));
    Collator alphabet = Collator.getInstance(a.locale());
    all.sort((x, y) -> alphabet.compare(x.title, y.title));
    initials.clear();
    for(Row row:all) {
      String title=row.title.trim();
      int code=title.isEmpty()?0:title.codePointAt(0);
      row.initial=Character.isLetter(code)?new String(Character.toChars(code)).toUpperCase(a.locale()):"#";
      initials.add(row.initial);
    }
    if(!initials.contains(initial)||initials.size()<4)initial=null;
    rail.setLetters(initials,initial);
    filter();
  }

  boolean clearInitial(){
    if(initial==null)return false;
    initial=null;
    rail.reset();
    filter();
    list.setSelection(0);
    return true;
  }

  private void adjustRail(){
    if(rail==null)return;
    boolean show=rows&&!hidden&&!picker&&!a.keyboardVisible()&&initials.size()>=4&&a.query.isEmpty()
      && a.getResources().getConfiguration().screenHeightDp>=440;
    rail.setVisibility(show?View.VISIBLE:View.GONE);
  }

  private void filter() {
    visible.clear();
    Search.Query q = new Search.Query(a.query);
    if (q.text.isEmpty()){
      for(Row row:all) if(initial==null||initial.equals(row.initial)) visible.add(row);
    }
    else {
      for (Row row : all) if ((row.rank = q.score(row.match)) >= 0) visible.add(row);
      visible.sort(Comparator.comparingInt(r -> r.rank));
    }
    if(initialBar!=null){
      initialBar.setVisibility(initial==null?View.GONE:View.VISIBLE);
      if(initial!=null)initialLabel.setText(initial);
    }
    adjustRail();
    empty.setText(
        a.loading
            ? a.t("Загрузка…", "Loading…")
            : hidden && all.isEmpty()
                ? a.t("Скрытых приложений нет", "No hidden apps")
                : a.t(
                    "Ничего не найдено. Попробуй другое название.",
                    "No apps found. Try another name."));
    adapter.notifyDataSetChanged();
  }

  private static final class Row {
    final Apps.Entry entry;
    final String title;
    final Search.Name match;
    int rank;
    String initial;

    Row(Apps.Entry entry, String title) {
      this.entry = entry;
      this.title = title;
      match = new Search.Name(title, entry.original);
    }
  }

  private final class Adapter extends BaseAdapter {
    public int getCount() {
      return visible.size();
    }

    public Object getItem(int index) {
      return visible.get(index);
    }

    public long getItemId(int index) {
      return index;
    }

    public View getView(int index, View recycled, ViewGroup parent) {
      Row row = visible.get(index);
      Apps.Entry e = row.entry;
      LinearLayout tile = (LinearLayout) recycled;
      if (tile == null) {
        tile = rows ? d.row() : d.column();
        tile.setGravity(rows ? Gravity.CENTER_VERTICAL : Gravity.CENTER_HORIZONTAL);
        tile.setPadding(
            d.dp(rows ? 8 : 1), d.dp(rows ? 10 : 7), d.dp(rows ? 12 : 1), d.dp(rows ? 10 : 5));
        tile.setBackground(d.ripple(Color.TRANSPARENT, 18));
        tile.addView(d.appIcon(e, iconSize), d.sized(iconSize, iconSize));
        TextView name = d.text("", rows ? 17 : 13, d.ink);
        d.weight(name, rows ? 480 : 520);
        name.setGravity(
            rows
                ? Gravity.START | Gravity.CENTER_VERTICAL
                : Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(d.dp(rows ? 16 : 0), d.dp(rows ? 0 : 9), d.dp(rows ? 9 : 0), 0);
        if (!rows) name.setMinLines(2);
        tile.addView(name, rows ? d.flex() : d.sized(-1, -2));
        if (picker || hidden)
          tile.addView(d.icon(hidden ? "eye" : "plus", d.muted), d.sized(30, 30));
        d.motion(tile);
      }
      d.bindIcon((ImageView) tile.getChildAt(0), e);
      TextView name = (TextView) tile.getChildAt(1);
      name.setText(row.title);
      name.setTextColor(e.quiet ? d.muted : d.ink);
      String desc = row.title + (e.work ? a.t(", рабочий профиль", ", work profile") : "");
      if (picker) {
        boolean selected = favorites.contains(e.id);
        ImageView tick = (ImageView) tile.getChildAt(2);
        tick.setImageDrawable(
            d.glyph(selected ? "check" : "plus", selected ? d.onAccent : d.muted, 20));
        tick.setBackground(d.shape(selected ? d.accent : d.soft, 15));
        d.pad(tick, 5);
        desc += selected ? a.t(", в избранном", ", in favorites") : a.t(", добавить", ", add");
      }
      tile.setContentDescription(desc);
      return tile;
    }
  }
}
