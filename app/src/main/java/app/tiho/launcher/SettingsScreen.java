package app.tiho.launcher;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class SettingsScreen {
  private final MainActivity a;
  private final Design d;
  private LinearLayout group;

  SettingsScreen(MainActivity a) {
    this.a = a;
    d = a.d;
  }

  View build() {
    LinearLayout frame = d.column();
    frame.addView(a.header(a.t("Настройки", "Settings"), null));
    LinearLayout col = d.column();
    col.addView(sceneCard());
    section(col, a.t("Главный экран", "Home screen"));
    option(
        col,
        a.t("Избранное", "Favorites"),
        Integer.toString(a.store.list("favorites").size()),
        () -> a.go(MainActivity.Page.EDIT));
    toggle(col, a.t("Часы", "Clock"), null, "clock", true);
    toggle(col, a.t("Дата", "Date"), null, "date", true);
    toggle(col, a.t("Личная заметка", "Personal note"), null, "serene", false);
    section(col, a.t("Значки и подписи", "Icons and labels"));
    toggle(
        col,
        a.t("Контурные значки", "Line icons"),
        a.t("Для совместимых приложений на орбите", "For supported apps on the orbit"),
        "lineIcons",
        true);
    toggle(col, a.t("Названия приложений", "App names"), null, "homeLabels", true);
    option(
        col,
        a.t("Шрифт подписей", "Label font"),
        a.store.string("typeface", "sans").equals("serif") ? a.t("Книжный", "Serif") : "Onest",
        () ->
            select(
                "typeface",
                a.t("Шрифт подписей", "Label font"),
                new String[] {"sans", "serif"},
                new String[] {"Onest", a.t("Книжный", "Serif")},
                false));
    option(
        col,
        a.t("Размер подписей", "Label size"),
        Integer.toString(Math.max(11, Math.min(18, a.store.integer("textSize", 29) - 16))),
        this::textSize);
    section(col, a.t("Интерфейс", "Interface"));
    String[] themes = {
      a.t("Как в системе", "Follow system"),
      a.t("Светлая", "Light"),
      a.t("Тёмная", "Dark"),
      "AMOLED · " + a.t("чёрная", "black")
    };
    option(
        col,
        a.t("Тема меню", "Menu theme"),
        label(
            a.store.string("theme", "dark"),
            new String[] {"system", "light", "dark", "amoled"},
            themes),
        () ->
            select(
                "theme",
                a.t("Тема меню", "Menu theme"),
                new String[] {"system", "light", "dark", "amoled"},
                themes,
                true));

    toggle(col, a.t("Прозрачность", "Transparency"), a.t("Панель выбора обоев","Wallpaper controls"), "glass", true);
    toggle(col, a.t("Анимации", "Animations"), null, "motion", true);
    toggle(
        col,
        a.t("Клавиатура в списке", "Keyboard in library"),
        a.t("Начинай ввод сразу после свайпа вверх", "Type immediately after swiping up"),
        "autoKeyboard",
        false);
    toggle(col, a.t("Тактильный отклик", "Haptic feedback"), null, "haptics", true);
    option(
        col,
        a.t("Язык", "Language"),
        label(
            a.store.string("language", "system"),
            new String[] {"system", "ru", "en"},
            new String[] {a.t("Как в системе", "Follow system"), "Русский", "English"}),
        () ->
            select(
                "language",
                a.t("Язык", "Language"),
                new String[] {"system", "ru", "en"},
                new String[] {a.t("Как в системе", "Follow system"), "Русский", "English"},
                true));
    option(
        col,
        a.t("Скрытые приложения", "Hidden apps"),
        Integer.toString(a.store.list("hidden").size()),
        () -> a.go(MainActivity.Page.HIDDEN));
    option(
        col,
        a.t("Основной лаунчер", "Default launcher"),
        a.isDefaultHome() ? a.t("Тихо", "Tiho") : a.t("Выбрать Тихо", "Choose Tiho"),
        a::defaultHome);
    section(col, a.t("ВАШИ ДАННЫЕ", "YOUR DATA"));
    option(col, a.t("Сохранить настройки", "Back up settings"), "", a::exportBackup);
    option(col, a.t("Восстановить из файла", "Restore from a file"), "", a::importBackup);
    TextView backup =
        d.text(
            a.t(
                "В копию войдут настройки, заметка и списки приложений. Личное фото останется на"
                    + " устройстве. На новом телефоне виджеты нужно добавить заново.",
                "Backups include settings, your note and app lists. Personal photos stay on this"
                    + " device. Add widgets again on a new phone."),
            12,
            d.muted);
    backup.setLineSpacing(d.dp(4), 1);
    backup.setPadding(d.dp(8), d.dp(12), d.dp(8), 0);
    col.addView(backup);
    section(col, a.t("О ПРИЛОЖЕНИИ", "ABOUT"));
    option(col, a.t("Как пользоваться", "How to use Tiho"), "", this::help);
    option(
        col,
        a.t("Конфиденциальность", "Privacy"),
        a.t("Всё на устройстве", "On your device"),
        () ->
            a.dialog(
                a.alert(a.t("Ваш экран — только ваш", "Your space stays yours"))
                    .setMessage(
                        a.t(
                            "Тихо работает без доступа к интернету. Здесь нет аккаунтов, рекламы и"
                                + " аналитики.\n\n"
                                + "Список приложений нужен для поиска и запуска. Скрытие убирает"
                                + " значок из списка и поиска, но не ставит пароль.\n\n"
                                + "Личные обои хранятся в папке Тихо. При смене фона локальная"
                                + " копия удаляется, оригинал остаётся на месте. Резервная копия"
                                + " сохраняется в выбранный файл.\n\n"
                                + "Виджеты принадлежат другим приложениям. Они сами управляют"
                                + " своими данными и доступом к сети.",
                            "Tiho works without internet access. No accounts, ads or analytics.\n\n"
                                + "The app list powers search and launching. Hiding apps removes"
                                + " them from the library and search, without adding a"
                                + " password.\n\n"
                                + "Tiho keeps a private copy of your wallpaper. Changing the"
                                + " wallpaper removes that copy and leaves the original untouched."
                                + " Backups go to a file you select.\n\n"
                                + "Other apps control their own widgets, data and network use."))
                    .setPositiveButton(a.t("Понятно", "Got it"), null)
                    .create()));
    option(
        col,
        a.t("Лицензии", "Open-source licenses"),
        "",
        () -> {
          try (var stream = a.getAssets().open("third-party-notices.txt")) {
            var bytes = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
            a.dialog(
                a.alert(a.t("Лицензии", "Open-source licenses"))
                    .setMessage(bytes.toString("UTF-8"))
                    .setPositiveButton(a.t("Закрыть", "Close"), null)
                    .create());
          } catch (java.io.IOException e) {
            a.toast(a.t("Не удалось открыть лицензии", "Couldn't open licenses"));
          }
        });
    col.addView(d.space(28));
    TextView footer = d.label(a.t("Тихо 3.0.0", "Tiho 3.0.0"));
    footer.setGravity(Gravity.CENTER);
    col.addView(footer);
    col.addView(d.space(30));
    android.widget.ScrollView scroll = a.scroll(col);
    scroll.setId(R.id.settings_scroll);
    frame.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    return frame;
  }

  private View sceneCard() {
    android.widget.FrameLayout card = new android.widget.FrameLayout(a);
    card.setBackground(d.shape(d.bg, 23));
    card.setClipToOutline(true);
    View art = new View(a);
    art.setBackground(new Backdrop(a, d.scene, false, false));
    card.addView(art);
    card.addView(new PlanetPreview(a,d.scene,true,.66f));
    LinearLayout row = d.row();
    row.setMinimumHeight(d.dp(125));
    d.pad(row, 22);
    row.setBackground(
        new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
            new int[] {0xd6060b16, 0x29040a14, 0x0f04111b}));
    LinearLayout labels = d.column();
    labels.addView(d.strong(a.t("Обои", "Wallpaper"), 23, Design.IVORY));
    labels.addView(d.space(4));
    labels.addView(d.text(Backdrop.name(a, d.scene), 14, Design.IVORY));
    row.addView(labels, d.flex());
    android.widget.ImageView arrow = d.icon("arrow", Design.IVORY);
    arrow.setBackground(d.shape(0x520c1619, 21));
    d.pad(arrow, 9);
    row.addView(arrow, d.sized(42, 42));
    card.addView(row, new android.widget.FrameLayout.LayoutParams(-1, -2));
    d.tappable(card, a.t("Обои", "Wallpaper"), () -> a.go(MainActivity.Page.WALLPAPER));
    return card;
  }

  private void section(LinearLayout parent, String title) {
    parent.addView(d.space(26));
    TextView label = d.label(title.substring(0, 1) + title.substring(1).toLowerCase(a.locale()));
    label.setTextSize(14);
    label.setPadding(d.dp(8), 0, 0, d.dp(10));
    parent.addView(label);
    group = d.column();
    group.setBackground(d.shape(d.surface, 22));
    group.setClipToOutline(true);
    parent.addView(group);
  }

  private void addRow(View row) {
    if (group.getChildCount() > 0) {
      View line = d.rule();
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, d.dp(.5f));
      lp.setMargins(d.dp(18), 0, d.dp(18), 0);
      group.addView(line, lp);
    }
    group.addView(row);
  }

  private void option(LinearLayout parent, String title, String value, Runnable action) {
    LinearLayout row = d.row();
    row.setPadding(d.dp(18), d.dp(14), d.dp(14), d.dp(14));
    row.setMinimumHeight(d.dp(57));
    row.setBackground(d.ripple(0, 10));
    TextView name = d.text(title, 15, d.ink);
    row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
    TextView val = d.text(value, 12, d.muted);
    val.setMaxWidth(d.dp(112));
    val.setGravity(Gravity.END);
    val.setPadding(d.dp(8), 0, d.dp(6), 0);
    row.addView(val);
    row.addView(d.icon("chevron", d.muted), new LinearLayout.LayoutParams(d.dp(16), d.dp(16)));
    row.setOnClickListener(
        v -> {
          a.haptic();
          action.run();
        });
    row.setFocusable(true);
    d.motion(row);
    addRow(row);
  }

  private void toggle(
      LinearLayout parent, String title, String summary, String key, boolean fallback) {
    LinearLayout row = d.row();
    row.setPadding(d.dp(18), d.dp(14), d.dp(14), d.dp(14));
    row.setMinimumHeight(d.dp(57));
    row.setPadding(d.dp(18), d.dp(5), d.dp(14), d.dp(5));
    row.setBackground(d.ripple(0, 10));
    LinearLayout info = d.column();
    info.addView(d.text(title, 15, d.ink));
    if (summary != null) {
      info.setPadding(0, d.dp(8), 0, d.dp(8));
      TextView sub = d.text(summary, 12, d.muted);
      sub.setLineSpacing(d.dp(2), 1);
      info.addView(d.space(4));
      info.addView(sub);
    }
    row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
    androidx.appcompat.widget.SwitchCompat toggle = new androidx.appcompat.widget.SwitchCompat(a);
    toggle.setMinWidth(d.dp(52));
    toggle.setMinHeight(d.dp(48));
    toggle.setShowText(false);
    android.graphics.drawable.GradientDrawable thumb = d.shape(0xffffffff, 15);
    thumb.setSize(d.dp(26), d.dp(26));
    toggle.setThumbDrawable(new android.graphics.drawable.InsetDrawable(thumb, d.dp(2)));
    android.graphics.drawable.GradientDrawable track = d.shape(0xffffffff, 16);
    track.setSize(d.dp(50), d.dp(30));
    toggle.setTrackDrawable(track);
    toggle.setSplitTrack(false);
    toggle.setThumbTintList(android.content.res.ColorStateList.valueOf(0xfff7fafc));
    int[][] states = {new int[] {android.R.attr.state_checked}, new int[] {}};
    toggle.setTrackTintList(
        new android.content.res.ColorStateList(
            states, new int[] {d.accent, d.dark ? 0xff445357 : 0xffcdd4d2}));
    toggle.setChecked(a.store.bool(key, fallback));
    toggle.setContentDescription(title);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.setMarginStart(d.dp(14));
    row.addView(toggle, lp);
    toggle.setOnCheckedChangeListener(
        (v, checked) -> {
          a.haptic();
          a.store.set(key, checked);
        });
    row.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
    addRow(row);
  }

  private String label(String value, String[] ids, String[] titles) {
    for (int i = 0; i < ids.length; i++) if (ids[i].equals(value)) return titles[i];
    return titles[0];
  }

  private void select(
      String key, String title, String[] values, String[] labels, boolean recreate) {
    int selected = 0;
    for (int i = 0; i < values.length; i++)
      if (values[i].equals(a.store.string(key,"theme".equals(key)?"dark":values[0]))) selected = i;
    String[] icons = new String[values.length];
    icons[selected] = "check";
    a.choices(
        title,
        labels,
        icons,
        i -> {
          a.store.set(key, values[i]);
          if (recreate) a.recreate();
          else a.render();
        });
  }

  private void textSize() {
    LinearLayout col = d.column();
    d.pad(col, 24);
    TextView sample =
        d.text(
            a.t("Камера", "Camera"),
            Math.max(11, Math.min(18, a.store.integer("textSize", 29) - 16)),
            d.ink);
    if (a.store.string("typeface", "sans").equals("serif")) sample.setTypeface(Typeface.SERIF);
    else d.weight(sample, 500);
    sample.setGravity(Gravity.CENTER);
    col.addView(sample, new LinearLayout.LayoutParams(-1, d.dp(80)));
    int[] size = {Math.max(27, Math.min(34, a.store.integer("textSize", 29)))};
    TextView value = d.label(String.format(a.locale(), "%d", size[0] - 16));
    value.setGravity(Gravity.CENTER);
    col.addView(value);
    LinearLayout controls = d.row();
    for (int delta : new int[] {-1, 1}) {
      TextView action =
          d.button(
              delta < 0 ? a.t("Меньше", "Smaller") : a.t("Больше", "Larger"),
              () -> {
                size[0] = Math.max(27, Math.min(34, size[0] + delta));
                sample.setTextSize(size[0] - 16);
                value.setText(String.format(a.locale(), "%d", size[0] - 16));
              });
      action.setGravity(Gravity.CENTER);
      controls.addView(action, new LinearLayout.LayoutParams(0, -2, 1));
    }
    col.addView(controls);
    a.dialog(
        a.alert(a.t("Размер текста", "Text size"))
            .setView(col)
            .setNegativeButton(a.t("Отмена", "Cancel"), null)
            .setPositiveButton(
                a.t("Сохранить", "Save"),
                (v, w) -> {
                  a.store.set("textSize", size[0]);
                  a.render();
                })
            .create());
  }

  private void help() {
    a.dialog(a.alert(a.t("Как пользоваться","How to use Tiho"))
      .setMessage(a.t(
        "Запуск\nНажми на значок или проведи от планеты в его сторону. Когда сверху появится нужное имя, отпусти палец. Чтобы отменить, вернись в центр.\n\n"+
        "Поиск\nКоснись планеты, чтобы начать ввод. Проведи вверх по фону, чтобы увидеть все приложения. В режиме списка веди по буквам справа, чтобы отобрать приложения.\n\n"+
        "Избранное\nУдерживай значок для действий с приложением. Чтобы изменить расположение, нажми на ползунки внизу и выбери «Избранное». Нажми на значок, затем на его новое место. В каждой орбите шесть мест. Меняй орбиты свайпом по фону или стрелками.\n\n"+
        "Виджеты\nНажми «Виджеты», чтобы открыть календарь и виджеты. В меню виджета можно изменить высоту и закрепить его на главном экране. Чтобы добавить виджет сразу на главный экран, удерживай фон.",
        "Launch\nTap an icon or slide from the planet in its direction. Release when its name appears above. Move back to the center to cancel.\n\n"+
        "Search\nTap the planet to type. Swipe up on the sky for all apps. In list view, slide over the letters on the right to filter by initial.\n\n"+
        "Favorites\nHold an icon for app actions. Tap the sliders at the bottom and choose Favorites. Tap an icon, then its new spot. Each orbit holds six apps. Swipe across the sky or tap the arrows to switch orbits.\n\n"+
        "Widgets\nTap Widgets for your calendar and widgets. Open a widget’s menu to resize it or pin it to Home. Hold the wallpaper to add a widget directly to Home."))
      .setPositiveButton(a.t("Понятно","Got it"),null).create());
  }
}
