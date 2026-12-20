package app.tiho.launcher;

import android.app.role.RoleManager;
import android.appwidget.AppWidgetHostView;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
  public enum Page {
    HOME,
    APPS,
    WIDGETS,
    SETTINGS,
    HIDDEN,
    EDIT,
    PICK,
    WALLPAPER,
    PROVIDERS
  }

  public Store store;
  PhotoWallpaper photo;
  private int photoGeneration;
  boolean photoLoading;
  public Design d;
  public Apps apps;
  public Widgets widgets;
  public List<Apps.Entry> entries = new ArrayList<>();
  public Page page = Page.HOME;
  public boolean loading = true;
  public String query = "";
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final Handler main = new Handler(Looper.getMainLooper());
  private final ArrayDeque<Page> history = new ArrayDeque<>();
  private final java.util.EnumMap<Page, Integer> positions = new java.util.EnumMap<>(Page.class);
  private Page drawn;
  private GestureRoot root;
  private FrameLayout frame;
  private AppScreen appScreen;
  private Insets insets = Insets.NONE;
  private boolean animateNext, returning, focusSearch;
  private boolean keyboard;
  private int preview = -1;
  private Page last = Page.HOME;
  boolean pickerHome;
  int orbitPage;
  int editingSlot=-1;
  int addingSlot=-1;
  private boolean gestureClaimed;
  void changeOrbit(int delta) {
    int count=Orbit.count(store.slots());
    if(count<2)return;
    orbitPage=Math.floorMod(orbitPage+delta,count);
    haptic();
    render();
  }
  private Runnable keyboardListener;
  private int loadGeneration;
  private boolean destroyed;
  private boolean packagesDirty;
  private AlertDialog activeDialog, pinDialog;
  private final Runnable refreshTask = this::loadApps;
  private final LauncherApps.Callback callback =
      new LauncherApps.Callback() {
        @Override
        public void onPackageRemoved(String p, UserHandle u) {
          scheduleRefresh();
        }

        @Override
        public void onPackageAdded(String p, UserHandle u) {
          scheduleRefresh();
        }

        @Override
        public void onPackageChanged(String p, UserHandle u) {
          packagesDirty = true;
          scheduleRefresh();
        }

        @Override
        public void onPackagesAvailable(String[] p, UserHandle u, boolean replacing) {
          scheduleRefresh();
        }

        @Override
        public void onPackagesUnavailable(String[] p, UserHandle u, boolean replacing) {
          scheduleRefresh();
        }

        @Override
        public void onShortcutsChanged(
            String p, List<android.content.pm.ShortcutInfo> s, UserHandle u) {
          scheduleRefresh();
        }
      };

  @Override
  public void onCreate(Bundle saved) {
    store = new Store(this);
    photo = new PhotoWallpaper(this, saved == null ? null : saved.getString("photoPreview"));
    String theme = store.string("theme", "dark");
    boolean dark =
        theme.equals("dark")
            || theme.equals("amoled")
            || (theme.equals("system")
                && (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES);
    setTheme(dark ? R.style.AppTheme_Dark : R.style.AppTheme);
    super.onCreate(saved);
    apps = new Apps(this);
    widgets = new Widgets(this, store);
    widgets.restorePending(saved);
    if (saved != null) {
      try {
        page = Page.valueOf(saved.getString("page", "HOME"));
      } catch (IllegalArgumentException ignored) {
      }
      query = saved.getString("query", "");
      pickerHome = saved.getBoolean("pickerHome");
      orbitPage=saved.getInt("orbitPage");
      editingSlot=saved.getInt("editingSlot",-1);
      addingSlot=saved.getInt("addingSlot",-1);
      preview = saved.getInt("preview", -1);
      ArrayList<String> savedHistory = saved.getStringArrayList("history");
      if (savedHistory != null)
        for (String key : savedHistory) {
          try {
            history.addLast(Page.valueOf(key));
          } catch (IllegalArgumentException ignored) {
          }
        }
    }
    apps.launcher.registerCallback(callback, main);
    getOnBackPressedDispatcher()
        .addCallback(
            this,
            new androidx.activity.OnBackPressedCallback(true) {
              @Override
              public void handleOnBackPressed() {
                back();
              }
            });
    prepareWindow();
    render();
    loadApps();
    if (saved == null || saved.getBoolean("confirmingPin")) handlePin(getIntent());
  }

  @Override
  protected void onStart() {
    super.onStart();
    widgets.start();
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (!loading) scheduleRefresh();
  }

  @Override
  protected void onStop() {
    widgets.stop();
    super.onStop();
  }

  @Override
  protected void onDestroy() {
    destroyed = true;
    main.removeCallbacksAndMessages(null);
    worker.shutdownNow();
    apps.launcher.unregisterCallback(callback);
    if (activeDialog != null) activeDialog.dismiss();
    super.onDestroy();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    widgets.savePending(out);
    out.putBoolean("confirmingPin", pinDialog != null && pinDialog.isShowing());
    out.putString("page", page.name());
    out.putString("query", query);
    ArrayList<String> stack = new ArrayList<>();
    for (Page p : history) stack.add(p.name());
    out.putStringArrayList("history", stack);
    out.putBoolean("pickerHome", pickerHome);
    out.putInt("orbitPage",orbitPage);
    out.putInt("editingSlot",editingSlot);
    out.putInt("addingSlot",addingSlot);
    out.putInt("preview", preview);
    out.putString("photoPreview", photo.staged());
    super.onSaveInstanceState(out);
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    if (!handlePin(intent)) {
      if (activeDialog != null) activeDialog.dismiss();
      go(Page.HOME);
    }
  }

  void back() {
    if(appScreen!=null&&appScreen.clearInitial())return;
    if (page == Page.HOME) {
      if(orbitPage!=0){orbitPage=0;render();}
      return;
    }
    if(page==Page.EDIT&&editingSlot>=0){editingSlot=-1;render();return;}
    navigate(history.isEmpty() ? Page.HOME : history.removeLast(), true);
  }

  public String t(String ru, String en) {
    String lang = store.string("language", "system");
    boolean russian =
        lang.equals("ru")
            || (lang.equals("system")
                && getResources()
                    .getConfiguration()
                    .getLocales()
                    .get(0)
                    .getLanguage()
                    .equals("ru"));
    return russian ? ru : en;
  }

  public Locale locale() {
    return t("ru", "en").equals("ru") ? new Locale("ru") : Locale.ENGLISH;
  }

  public void toast(String message) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
  }

  public void haptic() {
    if (store.bool("haptics", true) && root != null)
      root.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
  }

  private void scheduleRefresh() {
    if (destroyed) return;
    main.removeCallbacks(refreshTask);
    main.postDelayed(refreshTask, 160);
  }

  public void loadApps() {
    if (destroyed) return;
    int generation = ++loadGeneration;
    worker.execute(
        () -> {
          List<Apps.Entry> loaded = apps.load();
          main.post(
              () -> {
                if (destroyed || generation != loadGeneration) return;
                boolean changed = loading || packagesDirty || !Apps.sameEntries(entries, loaded);
                packagesDirty = false;
                Favorites.initialize(store, loaded);
                if (!loaded.isEmpty() && !store.bool("onboarded", false))
                  store.set("onboarded", true);
                if (changed) entries = loaded;
                loading = false;
                if (changed) {
                  if (appScreen != null) appScreen.refresh();
                  else if (page == Page.HOME || page == Page.EDIT) render();
                }
              });
        });
  }

  public Apps.Entry entry(String id) {
    for (Apps.Entry e : entries) if (e.id.equals(id)) return e;
    return null;
  }

  public String name(Apps.Entry entry) {
    return store.alias(entry.id, entry.original);
  }

  public void launch(Apps.Entry entry) {
    haptic();
    if (entry.quiet) {
      toast(
          t(
              "Включите рабочий профиль в настройках Android",
              "Turn on your work profile in Android settings"));
      return;
    }
    try {
      apps.launch(entry);
      if (page != Page.HOME) navigate(Page.HOME, true);
    } catch (RuntimeException e) {
      toast(t("Приложение недоступно. Обновляю список.", "App unavailable. Refreshing the list."));
      loadApps();
    }
  }

  public void open(Intent intent) {
    try {
      startActivity(intent);
    } catch (RuntimeException e) {
      toast(
          t("На устройстве нет приложения для этого действия", "No app available for this action"));
    }
  }

  public void hideKeyboard() {
    View focus = getCurrentFocus();
    if (focus != null) {
      getSystemService(InputMethodManager.class).hideSoftInputFromWindow(focus.getWindowToken(), 0);
      focus.clearFocus();
    }
  }

  public void go(Page next) {
    if (next != Page.HOME && next != page) history.addLast(page);
    navigate(next, false);
  }

  private void navigate(Page next, boolean back) {
    hideKeyboard();
    if(next!=Page.PICK)addingSlot=-1;
    if(next!=Page.EDIT && next!=Page.PICK)editingSlot=-1;
    if (next == Page.HOME) history.clear();
    if (page == Page.WALLPAPER && next != page) {
      photoGeneration++;
      photoLoading = false;
      photo.cancel();
    }
    last = page;
    animateNext = page != next;
    returning = back;
    if (animateNext) query = "";
    if (next == Page.WALLPAPER && page != next) preview = d.scene;
    page = next;
    render();
  }

  void search() {
    focusSearch = true;
    go(Page.APPS);
  }

  void pickWidgets(boolean home) {
    pickerHome = home;
    go(Page.PROVIDERS);
  }

  public int contentWidthDp() {
    int available = getResources().getDisplayMetrics().widthPixels - insets.left - insets.right;
    return Math.min(600, Math.round(available / getResources().getDisplayMetrics().density));
  }

  private void prepareWindow() {
    WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    getWindow().setStatusBarColor(Color.TRANSPARENT);
    getWindow().setNavigationBarColor(Color.TRANSPARENT);
    if (Build.VERSION.SDK_INT >= 29) getWindow().setNavigationBarContrastEnforced(false);
    root = new GestureRoot();
    root.setFocusableInTouchMode(true);
    setContentView(root);
    ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (view, value) -> {
          Insets bars =
              value.getInsets(
                  WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
          Insets ime = value.getInsets(WindowInsetsCompat.Type.ime());
          boolean visible = ime.bottom > bars.bottom;
          insets = Insets.of(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
          applyInsets();
          if (visible != keyboard) {
            keyboard = visible;
            if (keyboardListener != null) keyboardListener.run();
          }
          return value;
        });
    root.requestApplyInsets();
  }

  private void applyInsets() {
    if (frame != null) frame.setPadding(insets.left, insets.top, insets.right, insets.bottom);
  }

  boolean keyboardVisible() {
    return keyboard;
  }

  void onKeyboard(Runnable callback) {
    keyboardListener = callback;
    callback.run();
  }

  void scene(int id) {
    preview = id;
    android.graphics.drawable.Drawable next = d.art(id, false);
    android.graphics.drawable.Drawable current = frame.getBackground();
    if (page == Page.WALLPAPER && current != null && d.animated()) {
      if (current instanceof android.graphics.drawable.TransitionDrawable layers)
        current = layers.getDrawable(1);
      var fade =
          new android.graphics.drawable.TransitionDrawable(
              new android.graphics.drawable.Drawable[] {current, next});
      frame.setBackground(fade);
      fade.startTransition(260);
    } else frame.setBackground(next);
    setBars(false,false);
  }

  private void setBars(boolean darkStatus, boolean darkNav) {
    var controller = WindowCompat.getInsetsController(getWindow(), root);
    controller.setAppearanceLightStatusBars(darkStatus);
    controller.setAppearanceLightNavigationBars(darkNav);
  }

  private ScrollView pageScroll(View screen) {
    if (screen instanceof ScrollView scroll) return scroll;
    if (screen instanceof AppWidgetHostView) return null;
    if (screen instanceof ViewGroup box)
      for (int i = 0; i < box.getChildCount(); i++) {
        ScrollView found = pageScroll(box.getChildAt(i));
        if (found != null) return found;
      }
    return null;
  }

  public void render() {
    if (destroyed) return;
    if (drawn != null) {
      ScrollView previous = pageScroll(frame);
      if (previous != null) positions.put(drawn, previous.getScrollY());
      if (page != drawn && !returning) positions.remove(page);
    }
    drawn = page;
    d = new Design(this, store);
    appScreen = null;
    keyboardListener = null;
    FrameLayout old = frame;
    for (int i = root.getChildCount() - 1; i >= 0; i--) {
      View screen = root.getChildAt(i);
      screen.animate().cancel();
      if (screen != old) root.removeView(screen);
    }
    frame = new FrameLayout(this);
    boolean art = page == Page.HOME || page == Page.EDIT || page == Page.WALLPAPER;
    if (art) {
      int id =
          page == Page.WALLPAPER && preview >= 0 && preview < Backdrop.KEYS.length
              ? preview
              : d.scene;
      if (id == PhotoWallpaper.INDEX && !photo.available()) id = d.scene;
      scene(id);
    } else {
      frame.setBackgroundColor(d.bg);
      setBars(!d.dark, !d.dark);
    }
    applyInsets();
    View content =
        switch (page) {
          case HOME -> new HomeScreen(this).build();
          case APPS, PICK, HIDDEN -> {
            appScreen = new AppScreen(this);
            yield appScreen.build(focusSearch);
          }
          case EDIT -> new FavoriteScreen(this).build();
          case WIDGETS -> new WidgetScreen(this).build();
          case PROVIDERS -> new WidgetScreen(this).picker(pickerHome);
          case SETTINGS -> new SettingsScreen(this).build();
          case WALLPAPER -> new WallpaperScreen(this, preview).build();
        };
    focusSearch = false;
    int side = art ? 0 : d.dp(18);
    FrameLayout.LayoutParams lp =
        new FrameLayout.LayoutParams(
            getResources().getDisplayMetrics().widthPixels > d.dp(600) ? d.dp(600) - 2 * side : -1,
            -1,
            Gravity.CENTER_HORIZONTAL);
    lp.setMargins(side, 0, side, 0);
    frame.addView(content, lp);
    int offset = positions.getOrDefault(page, 0);
    if (offset > 0) {
      ScrollView current = pageScroll(frame);
      if (current != null) current.post(() -> current.scrollTo(0, offset));
    }
    boolean animated = old != null && animateNext && d.animated();
    animateNext = false;
    if (old != null)
      old.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    if (!animated) {
      root.removeAllViews();
      root.addView(frame);
    } else {
      boolean horizontal = page == Page.WIDGETS || returning && last == Page.WIDGETS;
      boolean close = returning || page == Page.HOME;
      root.addView(frame, close ? 0 : -1);
      View moving = close ? old : frame;
      float x = horizontal ? d.dp(50) : 0, y = horizontal ? 0 : d.dp(48);
      moving.setAlpha(close ? 1 : .18f);
      moving.setTranslationX(close ? 0 : x);
      moving.setTranslationY(close ? 0 : y);
      moving
          .animate()
          .alpha(close ? 0 : 1)
          .translationX(close ? x : 0)
          .translationY(close ? y : 0)
          .setDuration(close ? 190 : 270)
          .setInterpolator(new android.view.animation.PathInterpolator(.18f, .84f, .24f, 1))
          .withEndAction(() -> root.removeView(old))
          .start();
    }
    returning = false;
  }

  LinearLayout header(String title, View action) {
    LinearLayout row = d.row();
    row.setPadding(0, d.dp(10), 0, d.dp(15));
    row.addView(d.iconButton("back", t("Назад", "Back"), this::back), d.sized(48, 48));
    TextView name = d.strong(title, 25, d.ink);
    name.setPadding(d.dp(3), d.dp(4), d.dp(3), d.dp(4));
    name.setMaxLines(2);
    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
    row.addView(name, d.flex());
    if (action != null) row.addView(action, new LinearLayout.LayoutParams(-2, -2));
    return row;
  }

  public ScrollView scroll(View child) {
    ScrollView s = new ScrollView(this);
    s.setFillViewport(false);
    s.setClipToPadding(false);
    s.setVerticalScrollBarEnabled(false);
    s.addView(child);
    return s;
  }

  public void dialog(AlertDialog dialog) {
    if (activeDialog != null) activeDialog.dismiss();
    activeDialog = dialog;
    dialog.setOnDismissListener(
        v -> {
          if (activeDialog == dialog) activeDialog = null;
          if (pinDialog == dialog) pinDialog = null;
        });
    dialog.show();
    if (dialog.getWindow() != null) {
      dialog.getWindow().setDimAmount(.42f);
      dialog.getWindow().setBackgroundDrawable(d.shape(d.surface, 28));
      dialog.getWindow().setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
      android.view.WindowManager.LayoutParams lp = dialog.getWindow().getAttributes();
      lp.y = d.dp(18);
      dialog.getWindow().setAttributes(lp);
      dialog
          .getWindow()
          .setLayout(
              Math.min(getResources().getDisplayMetrics().widthPixels - d.dp(24), d.dp(540)), -2);
      d.enter(dialog.getWindow().getDecorView());
    }

    for (int which :
        new int[] {
          AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL
        }) {
      android.widget.Button button = dialog.getButton(which);
      if (button != null) {
        button.setTextColor(d.accent);
        button.setAllCaps(false);
      }
    }
  }

  public AlertDialog.Builder alert(String title) {
    return new AlertDialog.Builder(this).setTitle(title);
  }

  public void choices(String title, String[] items, java.util.function.IntConsumer action) {
    choices(title, items, null, action);
  }

  public void choices(
      String title, String[] items, String[] icons, java.util.function.IntConsumer action) {
    LinearLayout sheet = d.column();
    sheet.setPadding(d.dp(14), d.dp(8), d.dp(14), d.dp(16));
    LinearLayout intro = d.row();
    intro.setPadding(d.dp(12), d.dp(4), 0, d.dp(6));
    TextView heading = d.strong(title, 21, d.ink);
    heading.setMaxLines(2);
    heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
    intro.addView(heading, d.flex());
    AlertDialog menu = new AlertDialog.Builder(this).setView(scroll(sheet)).create();
    intro.addView(d.iconButton("close", t("Закрыть", "Close"), menu::dismiss), d.sized(48, 48));
    sheet.addView(intro);
    sheet.addView(d.rule());
    sheet.addView(d.space(6));
    for (int i = 0; i < items.length; i++) {
      int index = i;
      String glyph = icons != null && i < icons.length ? icons[i] : null;
      LinearLayout row = d.row();
      row.setMinimumHeight(d.dp(55));
      row.setBackground(d.ripple(Color.TRANSPARENT, 14));
      row.setPadding(d.dp(12), d.dp(9), d.dp(12), d.dp(9));
      int ink = "trash".equals(glyph) ? d.danger : d.ink;
      boolean selection = icons != null && java.util.Arrays.asList(icons).contains("check");
      if (!selection && glyph != null) row.addView(d.icon(glyph, ink), d.sized(23, 23));
      TextView item = d.text(items[i], 16, ink);
      d.weight(item, 490);
      item.setPadding(selection || glyph == null ? 0 : d.dp(16), 0, 0, 0);
      row.addView(item, d.flex());
      if (selection && glyph != null) {
        row.setSelected(true);
        item.setTextColor(d.accent);
        row.addView(d.icon(glyph, d.accent), d.sized(23, 23));
      }
      d.tappable(
          row,
          items[i],
          () -> {
            menu.dismiss();
            action.accept(index);
          });
      sheet.addView(row);
    }
    dialog(menu);
  }

  public void confirm(String title, String message, String positive, Runnable action) {
    dialog(
        alert(title)
            .setMessage(message)
            .setNegativeButton(t("Отмена", "Cancel"), null)
            .setPositiveButton(positive, (v, w) -> action.run())
            .create());
  }

  public void defaultHome() {
    if (Build.VERSION.SDK_INT >= 29) {
      RoleManager roles = getSystemService(RoleManager.class);
      if (roles.isRoleAvailable(RoleManager.ROLE_HOME)
          && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
        startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME), 420);
        return;
      }
    }
    open(new Intent(Settings.ACTION_HOME_SETTINGS));
  }

  public boolean isDefaultHome() {
    if (Build.VERSION.SDK_INT >= 29)
      return getSystemService(RoleManager.class).isRoleHeld(RoleManager.ROLE_HOME);
    var resolved =
        getPackageManager()
            .resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0);
    return resolved != null
        && resolved.activityInfo != null
        && getPackageName().equals(resolved.activityInfo.packageName);
  }

  void homeMenu() {
    ArrayList<String> labels =
        new ArrayList<>(
            java.util.Arrays.asList(
                t("Избранное", "Favorites"), t("Добавить виджет", "Add widget"),
                t("Обои", "Wallpaper"), t("Настройки", "Settings")));
    if (!isDefaultHome()) labels.add(t("Сделать основным", "Set as default"));
    choices(
        t("Главный экран", "Home screen"),
        labels.toArray(new String[0]),
        new String[] {"star", "tiles", "landscape", "sliders", "home"},
        i -> {
          switch (i) {
            case 0 -> go(Page.EDIT);
            case 1 -> pickWidgets(true);
            case 2 -> go(Page.WALLPAPER);
            case 3 -> go(Page.SETTINGS);
            case 4 -> defaultHome();
          }
        });
  }

  private void appChanged() {
    if (appScreen != null) appScreen.refresh();
    else render();
  }

  public void appMenu(Apps.Entry entry) {
    boolean favorite = store.list("favorites").contains(entry.id),
        hidden = store.list("hidden").contains(entry.id);
    choices(
        name(entry),
        new String[] {
          favorite
              ? t("Убрать с главного", "Remove from home")
              : t("На главный экран", "Add to home"),
          t("Переименовать", "Rename"),
          hidden ? t("Показать в списке", "Unhide app") : t("Скрыть приложение", "Hide app"),
          t("О приложении", "App info"),
          entry.shortcut == null
              ? t("Удалить приложение", "Uninstall app")
              : t("Удалить ярлык", "Remove shortcut")
        },
        new String[] {favorite ? "minus" : "star", "edit", "eye", "info", "trash"},
        which -> {
          switch (which) {
            case 0 -> {
              store.toggle("favorites", entry.id);
              if (!favorite && hidden) store.toggle("hidden", entry.id);
              appChanged();
            }
            case 1 -> rename(entry);
            case 2 -> {
              if (hidden) {
                store.toggle("hidden", entry.id);
                appChanged();
              } else
                confirm(
                    t("Скрыть приложение?", "Hide this app?"),
                    t(
                        "Оно исчезнет из поиска и с главного экрана. Вернуть его можно в настройках"
                            + " → Скрытые приложения. Это не блокировка приложения.",
                        "It will disappear from search and home. Restore it in Settings → Hidden"
                            + " apps. This does not lock the app."),
                    t("Скрыть", "Hide"),
                    () -> {
                      store.toggle("hidden", entry.id);
                      List<String> f = store.list("favorites");
                      f.remove(entry.id);
                      store.list("favorites", f);
                      appChanged();
                    });
            }
            case 3 -> {
              try {
                apps.launcher.startAppDetailsActivity(entry.component, entry.user, null, null);
              } catch (RuntimeException ex) {
                toast(t("Сведения недоступны", "App info unavailable"));
              }
            }
            case 4 -> {
              if (entry.shortcut != null) {
                confirm(
                    t("Удалить ярлык?", "Remove shortcut?"),
                    t(
                        "Само приложение останется на устройстве.",
                        "The app will stay on your device."),
                    t("Удалить", "Remove"),
                    () -> removeShortcut(entry));
                break;
              }
              Intent intent =
                  new Intent(
                      Intent.ACTION_DELETE,
                      Uri.parse("package:" + entry.component.getPackageName()));
              intent.putExtra(Intent.EXTRA_USER, entry.user);
              open(intent);
            }
          }
        });
  }

  private void removeShortcut(Apps.Entry entry) {
    try {
      List<String> retained = new ArrayList<>();
      List<android.content.pm.ShortcutInfo> pinned =
          apps.launcher.getShortcuts(
              new LauncherApps.ShortcutQuery()
                  .setPackage(entry.shortcut.getPackage())
                  .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED),
              entry.user);
      if (pinned != null)
        for (var shortcut : pinned)
          if (!shortcut.getId().equals(entry.shortcut.getId())) retained.add(shortcut.getId());
      apps.launcher.pinShortcuts(entry.shortcut.getPackage(), retained, entry.user);
      for (String key : new String[] {"favorites", "hidden"}) {
        List<String> ids = store.list(key);
        ids.remove(entry.id);
        store.list(key, ids);
      }
      store.setAlias(entry.id, "");
      loadApps();
      appChanged();
    } catch (RuntimeException e) {
      toast(t("Не удалось удалить ярлык", "Couldn't remove shortcut"));
    }
  }

  private void rename(Apps.Entry entry) {
    EditText input = d.field(entry.original);
    input.setSingleLine();
    input.setText(name(entry));
    input.setSelectAllOnFocus(true);
    input.setFilters(
        new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(80)});
    input.setHint(entry.original);
    LinearLayout wrapper = d.column();
    d.pad(wrapper, 24);
    wrapper.addView(input);
    dialog(
        alert(t("Имя приложения", "App name"))
            .setView(wrapper)
            .setNegativeButton(t("Отмена", "Cancel"), null)
            .setNeutralButton(
                t("Сбросить", "Reset"),
                (v, w) -> {
                  store.setAlias(entry.id, "");
                  appChanged();
                })
            .setPositiveButton(
                t("Сохранить", "Save"),
                (v, w) -> {
                  store.setAlias(entry.id, input.getText().toString());
                  appChanged();
                })
            .create());
  }

  public void widgetAdded(boolean home) {
    Page target = home ? Page.HOME : Page.WIDGETS;
    if (page == Page.PROVIDERS && history.peekLast() == target) back();
    else if (page != target) go(target);
    else render();
    toast(t("Виджет добавлен", "Widget added"));
  }

  private boolean handlePin(Intent intent) {
    if (intent == null
        || (!LauncherApps.ACTION_CONFIRM_PIN_APPWIDGET.equals(intent.getAction())
            && !LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT.equals(intent.getAction()))) return false;
    LauncherApps.PinItemRequest request;
    try {
      request = apps.launcher.getPinItemRequest(intent);
    } catch (RuntimeException e) {
      return false;
    }
    if (request == null || !request.isValid()) return false;
    store.set("onboarded", true);
    render();
    String label =
        request.getRequestType() == LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET
            ? request.getAppWidgetProviderInfo(this).loadLabel(getPackageManager())
            : String.valueOf(request.getShortcutInfo().getShortLabel());
    confirm(
        t("Добавить на главный экран?", "Add to home?"),
        label,
        t("Добавить", "Add"),
        () -> {
          if (request.getRequestType() == LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET)
            widgets.pin(request);
          else {
            try {
              var s = request.getShortcutInfo();
              if (request.accept()) {
                long serial =
                    getSystemService(android.os.UserManager.class)
                        .getSerialNumberForUser(s.getUserHandle());
                String id = serial + "|shortcut|" + s.getPackage() + "|" + s.getId();
                List<String> f = store.list("favorites");
                if (!f.contains(id)) f.add(id);
                store.list("favorites", f);
                loadApps();
                go(Page.HOME);
              }
            } catch (RuntimeException e) {
              toast(t("Не удалось добавить ярлык", "Couldn't pin shortcut"));
            }
          }
        });
    pinDialog = activeDialog;
    return true;
  }

  void pickPhoto() {
    try {
      startActivityForResult(
          new Intent(Intent.ACTION_OPEN_DOCUMENT)
              .setType("image/*")
              .addCategory(Intent.CATEGORY_OPENABLE),
          PhotoWallpaper.REQUEST);
    } catch (RuntimeException e) {
      toast(t("Не удалось открыть галерею", "Cannot open the image picker"));
    }
  }

  private void preparePhoto(Uri uri) {
    int generation = ++photoGeneration;
    photoLoading = true;
    render();
    worker.execute(
        () -> {
          try {
            PhotoWallpaper.Preview temporary = photo.read(uri);
            main.post(
                () -> {
                  if (destroyed || page != Page.WALLPAPER || generation != photoGeneration) {
                    temporary.discard();
                    return;
                  }
                  photoLoading = false;
                  photo.preview(temporary);
                  preview = PhotoWallpaper.INDEX;
                  render();
                });
          } catch (Exception e) {
            onUi(
                () -> {
                  if (page == Page.WALLPAPER && generation == photoGeneration) {
                    photoLoading = false;
                    render();
                    toast(
                        t(
                            "Не удалось открыть фото. Попробуй другой файл.",
                            "Could not load the photo. Try another file."));
                  }
                });
          }
        });
  }

  public void exportBackup() {
    Intent intent =
        new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .setType("application/json")
            .addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_TITLE, "tiho-backup.json");
    startActivityForResult(intent, 430);
  }

  public void importBackup() {
    startActivityForResult(
        new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .setType("*/*")
            .addCategory(Intent.CATEGORY_OPENABLE),
        431);
  }

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (destroyed) return;
    if (request == Widgets.BIND || request == Widgets.CONFIGURE || request == Widgets.RECONFIGURE) {
      widgets.result(request, result, data);
      return;
    }
    if (request == 420) {
      render();
      return;
    }
    if (result != RESULT_OK || data == null || data.getData() == null) return;
    Uri uri = data.getData();
    if (request == PhotoWallpaper.REQUEST && page == Page.WALLPAPER) {
      preparePhoto(uri);
      return;
    }
    if (request != 430 && request != 431) return;
    // Document providers may fetch a cloud file. Never block input on their I/O.
    worker.execute(
        () -> {
          if (request == 430) {
            try (var stream = getContentResolver().openOutputStream(uri, "wt")) {
              if (stream == null) throw new java.io.IOException();
              stream.write(store.exportBackup().getBytes(StandardCharsets.UTF_8));
              onUi(() -> toast(t("Копия сохранена", "Backup saved")));
            } catch (Exception e) {
              onUi(() -> toast(t("Не удалось сохранить файл", "Couldn't save the file")));
            }
          } else if (request == 431) {
            try (var stream = getContentResolver().openInputStream(uri);
                var bytes = new ByteArrayOutputStream()) {
              if (stream == null) throw new java.io.IOException();
              byte[] buffer = new byte[8192];
              int n;
              while ((n = stream.read(buffer)) != -1) {
                if (bytes.size() + n > 1_000_000) throw new java.io.IOException();
                bytes.write(buffer, 0, n);
              }
              String json = bytes.toString(StandardCharsets.UTF_8.name());
              onUi(
                  () ->
                      confirm(
                          t("Восстановить настройки?", "Restore settings?"),
                          t(
                              "Тема, избранное, имена и скрытые приложения будут заменены."
                                  + " Установленные виджеты сохранятся. На новом телефоне виджеты"
                                  + " нужно добавить заново.",
                              "Theme, favorites, names, and hidden apps will be replaced. Existing"
                                  + " widgets will stay. On a new phone, add widgets again."),
                          t("Восстановить", "Restore"),
                          () -> {
                            try {
                              store.importBackup(json);
                              photo.apply(Backdrop.index(store.string("wallpaper", "amber")));
                              recreate();
                            } catch (Exception e) {
                              toast(
                                  t(
                                      "Это не поддерживаемая резервная копия Тихо",
                                      "This is not a supported Tiho backup"));
                            }
                          }));
            } catch (Exception e) {
              onUi(() -> toast(t("Не удалось прочитать файл", "Couldn't read the file")));
            }
          }
        });
  }

  private void onUi(Runnable action) {
    main.post(
        () -> {
          if (!destroyed) action.run();
        });
  }

  private final class GestureRoot extends FrameLayout {
    private float startX, startY;
    private boolean blocked;

    GestureRoot() {
      super(MainActivity.this);
    }

    @Override public void requestDisallowInterceptTouchEvent(boolean disallow){
      if(disallow) gestureClaimed=true;
      super.requestDisallowInterceptTouchEvent(disallow);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
      int action = event.getActionMasked();
      if (action == MotionEvent.ACTION_DOWN) {
        gestureClaimed=false;
        startX = event.getX();
        startY = event.getY();
        blocked =
            activeDialog != null
                || !(page == Page.HOME || page == Page.WIDGETS)
                || touchesWidget(frame, (int) event.getRawX(), (int) event.getRawY());
        scrollable = page == Page.HOME && canScrollDown(frame);
      }
      if(action==MotionEvent.ACTION_POINTER_DOWN)blocked=true;
      if (!blocked && !gestureClaimed && action == MotionEvent.ACTION_MOVE && event.getPointerCount() == 1) {
        float dx = event.getX() - startX, dy = event.getY() - startY;
        boolean across = Math.abs(dx) > d.dp(72) && Math.abs(dx) > Math.abs(dy) * 1.7f;
        boolean up =
            page == Page.HOME && !scrollable && -dy > d.dp(62) && -dy > Math.abs(dx) * 1.45f;
        if (across || up) {
          blocked = true;
          MotionEvent cancel = MotionEvent.obtain(event);
          cancel.setAction(MotionEvent.ACTION_CANCEL);
          super.dispatchTouchEvent(cancel);
          cancel.recycle();
          Page origin = page;
          post(
              () -> {
                if (!destroyed && origin == page && activeDialog == null) {
                  if (!up && origin==Page.HOME&&Orbit.count(store.slots())>1) {
                    changeOrbit(dx<0?1:-1);
                    return;
                  }
                  haptic();
                  if (up) go(Page.APPS);
                  else if (origin == Page.WIDGETS) back();
                  else go(Page.WIDGETS);
                }
              });
          return true;
        }
      }
      return super.dispatchTouchEvent(event);
    }

    private boolean scrollable;

    private boolean canScrollDown(View view) {
      if (view instanceof ScrollView) return view.canScrollVertically(1);
      if (view instanceof ViewGroup group)
        for (int i = 0; i < group.getChildCount(); i++)
          if (canScrollDown(group.getChildAt(i))) return true;
      return false;
    }

    private boolean touchesWidget(View view, int x, int y) {
      if (view instanceof AppWidgetHostView) {
        int[] pos = new int[2];
        view.getLocationOnScreen(pos);
        return x >= pos[0]
            && x < pos[0] + view.getWidth()
            && y >= pos[1]
            && y < pos[1] + view.getHeight();
      }
      if (view instanceof ViewGroup group)
        for (int i = 0; i < group.getChildCount(); i++)
          if (touchesWidget(group.getChildAt(i), x, y)) return true;
      return false;
    }
  }
}
