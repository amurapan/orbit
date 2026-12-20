package app.tiho.launcher;

import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetProviderInfo;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

final class WidgetScreen {
  private final MainActivity a;
  private final Design d;

  WidgetScreen(MainActivity a) {
    this.a = a;
    d = a.d;
  }

  View build() {
    LinearLayout col = d.column();
    View add =
        d.iconButton("plus", a.t("Добавить виджет", "Add widget"), () -> a.pickWidgets(false));
    add.setBackground(d.ripple(d.soft, 24));
    col.addView(a.header(a.t("Виджеты", "Widgets"), add));
    LinearLayout body = d.column();
    List<Store.Widget> widgets = a.store.widgets();
    body.addView(
        new CalendarCard(
                a, widgets.isEmpty() && a.getResources().getConfiguration().screenHeightDp >= 540)
            .build());
    body.addView(d.space(17));
    for (Store.Widget widget : widgets) {
      body.addView(card(widget));
      body.addView(d.space(17));
    }
    if (widgets.isEmpty()) {
      TextView action = d.primary(a.t("Добавить виджет", "Add widget"), () -> a.pickWidgets(false));
      action.setTextSize(16);
      action.setMinHeight(d.dp(54));
      body.addView(action);
    }
    body.addView(d.space(23));
    col.addView(a.scroll(body), new LinearLayout.LayoutParams(-1, 0, 1));
    return col;
  }

  View card(Store.Widget widget) {
    LinearLayout card = d.column();
    if (a.page != MainActivity.Page.HOME) {
      d.panel(card, 24);
      card.setPadding(d.dp(10), d.dp(5), d.dp(10), d.dp(10));
      LinearLayout header = d.row();
      TextView label = d.strong(widget.label, 15, d.ink);
      label.setMaxLines(2);
      label.setEllipsize(android.text.TextUtils.TruncateAt.END);
      label.setPadding(d.dp(8), 0, d.dp(6), 0);
      header.addView(label, d.flex());
      if (widget.home) {
        TextView badge = d.label(a.t("На главной", "On home"));
        badge.setTextColor(d.accent);
        badge.setTextSize(12);
        header.addView(badge);
      }
      header.addView(
          d.iconButton(
              "more",
              a.t("Настройки виджета · ", "Widget options · ") + widget.label,
              () -> menu(widget)),
          d.sized(48, 48));
      card.addView(header);
    }
    AppWidgetHostView hosted = null;
    try {
      hosted = a.widgets.view(widget);
    } catch (RuntimeException ignored) {
    }
    if (hosted == null) {
      d.panel(card, 24);
      TextView unavailable =
          d.text(
              a.t(
                  "Виджет недоступен. Приложение удалено или профиль выключен.",
                  "Widget unavailable. The app may have been removed or its profile turned off."),
              14,
              d.muted);
      unavailable.setPadding(d.dp(12), d.dp(20), d.dp(12), d.dp(20));
      unavailable.setMinHeight(d.dp(90));
      card.addView(unavailable);
      card.addView(
          d.button(
              a.t("Удалить с экрана", "Remove from screen"),
              () -> {
                a.widgets.remove(widget.id);
                a.render();
              }));
    } else {
      // Provider content owns its touches and scrolling; no drag listener overlays it.
      card.addView(hosted, new LinearLayout.LayoutParams(-1, d.dp(widget.height)));
    }
    return card;
  }

  private void menu(Store.Widget widget) {
    List<Store.Widget> all = a.store.widgets();
    int index = -1;
    for (int i = 0; i < all.size(); i++) if (all.get(i).id == widget.id) index = i;
    AppWidgetProviderInfo provider = a.widgets.manager.getAppWidgetInfo(widget.id);
    String[] names = {
      widget.home
          ? a.t("Убрать с главного экрана", "Remove from home")
          : a.t("На главный экран", "Add to home"),
      a.t("Изменить высоту", "Resize height"),
      a.t("Настройки виджета", "Widget settings"),
      a.t("Переместить выше", "Move up"),
      a.t("Переместить ниже", "Move down"),
      a.t("Удалить виджет", "Remove widget")
    };
    String[] icons = {"home", "sliders", "settings", "up", "down", "trash"};
    boolean[] available = {
      provider != null,
      provider != null && (provider.resizeMode & AppWidgetProviderInfo.RESIZE_VERTICAL) != 0,
      provider != null && provider.configure != null,
      index > 0,
      index >= 0 && index < all.size() - 1,
      true
    };
    ArrayList<String> titles = new ArrayList<>(), glyphs = new ArrayList<>();
    ArrayList<Integer> actions = new ArrayList<>();
    for (int i = 0; i < available.length; i++)
      if (available[i]) {
        titles.add(names[i]);
        glyphs.add(icons[i]);
        actions.add(i);
      }
    a.choices(
        widget.label,
        titles.toArray(new String[0]),
        glyphs.toArray(new String[0]),
        chosen -> {
          int which = actions.get(chosen);
          switch (which) {
            case 0 -> {
              widget.home = !widget.home;
              a.widgets.update(widget);
              a.render();
            }
            case 1 -> resize(widget);
            case 2 -> a.widgets.reconfigure(widget.id);
            case 3 -> {
              a.widgets.move(widget.id, -1);
              a.render();
            }
            case 4 -> {
              a.widgets.move(widget.id, 1);
              a.render();
            }
            case 5 ->
                a.confirm(
                    a.t("Удалить виджет?", "Remove widget?"),
                    a.t(
                        "Приложение и его данные останутся на телефоне.",
                        "The app and its data will stay on your phone."),
                    a.t("Удалить", "Remove"),
                    () -> {
                      a.widgets.remove(widget.id);
                      a.render();
                    });
          }
        });
  }

  private void resize(Store.Widget widget) {
    AppWidgetProviderInfo info = a.widgets.manager.getAppWidgetInfo(widget.id);
    if (info == null) {
      a.toast(a.t("Виджет недоступен", "Widget unavailable"));
      return;
    }
    if ((info.resizeMode & AppWidgetProviderInfo.RESIZE_VERTICAL) == 0) {
      a.toast(
          a.t(
              "Разработчик этого виджета зафиксировал его высоту",
              "This widget has a fixed height"));
      return;
    }
    float density = a.getResources().getDisplayMetrics().density;
    int min =
        Math.max(
            48,
            (int)
                Math.ceil(
                    (info.minResizeHeight > 0 ? info.minResizeHeight : info.minHeight) / density));
    int max = 640;
    if (android.os.Build.VERSION.SDK_INT >= 31 && info.maxResizeHeight > 0)
      max = Math.max(min, Math.min(640, (int) (info.maxResizeHeight / density)));
    final int upper = Math.max(min, max);
    int[] height = {Math.max(min, Math.min(upper, widget.height))};
    LinearLayout col = d.column();
    d.pad(col, 24);
    TextView value =
        d.text(String.format(a.locale(), a.t("Высота: %d", "Height: %d"), height[0]), 18, d.ink);
    value.setContentDescription(a.t("Высота виджета", "Widget height"));
    col.addView(value);
    LinearLayout controls = d.row();
    for (int delta : new int[] {-16, 16}) {
      TextView action =
          d.button(
              delta < 0 ? a.t("Меньше", "Smaller") : a.t("Больше", "Larger"),
              () -> {
                height[0] = Math.max(min, Math.min(upper, height[0] + delta));
                value.setText(
                    String.format(a.locale(), a.t("Высота: %d", "Height: %d"), height[0]));
              });
      action.setGravity(android.view.Gravity.CENTER);
      controls.addView(action, new LinearLayout.LayoutParams(0, -2, 1));
    }
    col.addView(controls);
    TextView note =
        d.text(
            a.t(
                "Ширина подстраивается под экран. Содержимое обновится после сохранения.",
                "Width follows your screen. Content will adapt when you save."),
            13,
            d.muted);
    col.addView(note);
    a.dialog(
        a.alert(a.t("Размер виджета", "Widget size"))
            .setView(col)
            .setNegativeButton(a.t("Отмена", "Cancel"), null)
            .setPositiveButton(
                a.t("Сохранить", "Save"),
                (v, w) -> {
                  widget.height = height[0];
                  a.widgets.update(widget);
                  a.render();
                })
            .create());
  }

  View picker(boolean home) {
    LinearLayout col = d.column();
    LinearLayout header = a.header(a.t("Добавить виджет", "Add widget"), null);
    col.addView(header);
    EditText input = d.field(a.t("Поиск виджетов", "Search widgets"));
    java.util.List<Provider> all = new ArrayList<>(), visible = new ArrayList<>();
    for (AppWidgetProviderInfo info : a.widgets.providers()) {
      all.add(new Provider(info));
    }
    BaseAdapter adapter =
        new BaseAdapter() {
          public int getCount() {
            return visible.size();
          }

          public Object getItem(int i) {
            return visible.get(i);
          }

          public long getItemId(int i) {
            return i;
          }

          public View getView(int i, View recycled, ViewGroup parent) {
            Provider p = visible.get(i);
            LinearLayout row = d.row();
            row.setPadding(d.dp(2), d.dp(11), d.dp(2), d.dp(11));
            row.setBackground(d.ripple(android.graphics.Color.TRANSPARENT, 18));
            android.widget.ImageView icon = new android.widget.ImageView(a);
            android.graphics.drawable.Drawable preview = null;
            try {
              preview = p.info.loadPreviewImage(a, 0);
            } catch (RuntimeException ignored) {
            }
            if (preview == null)
              try {
                preview = p.info.loadIcon(a, 0);
              } catch (RuntimeException ignored) {
              }
            icon.setImageDrawable(preview != null ? preview : d.glyph("tiles", d.muted, 24));
            icon.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            icon.setBackground(d.shape(d.soft, 17));
            d.pad(icon, 7);
            row.addView(icon, d.sized(72, 66));
            LinearLayout label = d.column();
            label.setPadding(d.dp(15), 0, d.dp(6), 0);
            TextView title = d.strong(p.title, 16, d.ink);
            title.setMaxLines(3);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.addView(title);
            label.addView(d.space(4));
            label.addView(d.text(p.owner, 13, d.muted));
            row.addView(label, d.flex());
            row.addView(d.icon("plus", d.accent), d.sized(22, 22));
            row.setContentDescription(p.title + " · " + p.owner);
            d.motion(row);
            return row;
          }
        };
    ListView view = new ListView(a);
    view.setDivider(null);
    view.setVerticalScrollBarEnabled(false);
    view.setSelector(
        new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
    view.setAdapter(adapter);
    java.util.function.Consumer<String> filter =
        q -> {
          a.query = q;
          Search.Query search = new Search.Query(q);
          visible.clear();
          for (Provider p : all) if (search.score(p.name) >= 0) visible.add(p);
          adapter.notifyDataSetChanged();
          view.setSelection(0);
        };
    col.addView(d.searchBox(input, a.query, filter));
    input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    TextView hint =
        d.text(
            home
                ? a.t("На главный экран", "Add to home screen")
                : a.t("На экран виджетов", "Add to widgets page"),
            14,
            d.muted);
    hint.setPadding(d.dp(5), d.dp(15), 0, d.dp(5));
    col.addView(hint);
    TextView empty =
        d.text(
            all.isEmpty()
                ? a.t("Приложений с виджетами пока нет.", "No widgets available yet.")
                : a.t("Виджеты не найдены", "No matching widgets"),
            16,
            d.muted);
    empty.setGravity(android.view.Gravity.CENTER);
    android.widget.FrameLayout body = new android.widget.FrameLayout(a);
    body.addView(view);
    body.addView(empty);
    view.setEmptyView(empty);
    col.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
    view.setOnItemClickListener(
        (parent, v, index, id) -> {
          a.hideKeyboard();
          a.haptic();
          a.widgets.add(visible.get(index).info, home);
        });
    a.onKeyboard(
        () -> {
          boolean compact =
              a.keyboardVisible() || a.getResources().getConfiguration().screenHeightDp < 480;
          header.setPadding(0, d.dp(compact ? 0 : 10), 0, d.dp(compact ? 5 : 15));
          hint.setVisibility(compact ? View.GONE : View.VISIBLE);
          header.setVisibility(
              a.keyboardVisible() && a.getResources().getConfiguration().screenHeightDp < 480
                  ? View.GONE
                  : View.VISIBLE);
        });
    filter.accept(a.query);
    col.setFocusableInTouchMode(true);
    col.requestFocus();
    return col;
  }

  private final class Provider {
    final AppWidgetProviderInfo info;
    final String title, owner;
    final Search.Name name;

    Provider(AppWidgetProviderInfo info) {
      this.info = info;
      String pkg = info.provider.getPackageName();
      String app = pkg;
      try {
        app =
            a.getPackageManager()
                .getApplicationLabel(a.getPackageManager().getApplicationInfo(pkg, 0))
                .toString();
      } catch (Exception ignored) {
      }
      String label = null;
      try {
        label = info.loadLabel(a.getPackageManager());
      } catch (RuntimeException ignored) {
      }
      title = label == null ? app : label;
      owner =
          info.getProfile().equals(android.os.Process.myUserHandle())
              ? app
              : app + a.t(" · рабочий профиль", " · work");
      name = new Search.Name(title + " " + owner, pkg);
    }
  }
}
