package app.tiho.launcher;

import android.app.Activity;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.os.Build;
import android.os.Bundle;
import android.os.UserManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Owns the Android widget transaction, including cancellation and process recreation. */
public final class Widgets {
  public static final int BIND = 410, CONFIGURE = 411, RECONFIGURE = 412;
  private static final int HOST_ID = 1729;
  private final MainActivity activity;
  private final Store store;
  public final AppWidgetHost host;
  public final AppWidgetManager manager;
  private LauncherApps.PinItemRequest pinRequest;

  public Widgets(MainActivity activity, Store store) {
    this.activity = activity;
    this.store = store;
    manager = AppWidgetManager.getInstance(activity);
    host =
        new AppWidgetHost(activity, HOST_ID) {
          @Override
          protected AppWidgetHostView onCreateView(
              android.content.Context context, int id, AppWidgetProviderInfo info) {
            // RemoteViews must use the platform inflater. An AppCompat activity's
            // inflater substitutes MaterialButton into the provider's unrelated theme.
            android.content.Context widgetContext =
                new android.view.ContextThemeWrapper(
                    context.getApplicationContext(), android.R.style.Theme_DeviceDefault);
            return new AppWidgetHostView(widgetContext) {
              private boolean innerScroll;

              @Override
              public boolean dispatchTouchEvent(android.view.MotionEvent event) {
                // RemoteViews may contain their own scrollable calendar or task list.
                // Protect those gestures; ordinary widget surfaces still scroll the home page.
                int action = event.getActionMasked();
                if (action == android.view.MotionEvent.ACTION_DOWN)
                  innerScroll = scrollableAt(this, event.getRawX(), event.getRawY());
                if (innerScroll && getParent() != null)
                  getParent().requestDisallowInterceptTouchEvent(true);
                boolean handled = super.dispatchTouchEvent(event);
                if (action == android.view.MotionEvent.ACTION_UP
                    || action == android.view.MotionEvent.ACTION_CANCEL) {
                  innerScroll = false;
                  if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                }
                return handled;
              }

              private boolean scrollableAt(android.view.View view, float x, float y) {
                int[] p = new int[2];
                view.getLocationOnScreen(p);
                if (x < p[0]
                    || y < p[1]
                    || x >= p[0] + view.getWidth()
                    || y >= p[1] + view.getHeight()) return false;
                if (view != this
                    && (view.canScrollVertically(-1)
                        || view.canScrollVertically(1)
                        || view.canScrollHorizontally(-1)
                        || view.canScrollHorizontally(1)
                        || view instanceof android.widget.AdapterViewAnimator)) return true;
                if (view instanceof android.view.ViewGroup group)
                  for (int i = 0; i < group.getChildCount(); i++)
                    if (scrollableAt(group.getChildAt(i), x, y)) return true;
                return false;
              }
            };
          }
        };
    Set<Integer> retained = new HashSet<>();
    for (Store.Widget w : store.widgets()) retained.add(w.id);
    retained.add(store.pending());
    for (int id : host.getAppWidgetIds()) if (!retained.contains(id)) host.deleteAppWidgetId(id);
  }

  public void start() {
    try {
      host.startListening();
    } catch (RuntimeException e) {
      activity.toast(activity.t("Не удалось обновить виджеты", "Couldn't refresh widgets"));
    }
  }

  public void stop() {
    host.stopListening();
  }

  public List<AppWidgetProviderInfo> providers() {
    List<AppWidgetProviderInfo> result = new ArrayList<>();
    for (var user : activity.getSystemService(UserManager.class).getUserProfiles()) {
      try {
        result.addAll(manager.getInstalledProvidersForProfile(user));
      } catch (RuntimeException ignored) {
      }
    }
    java.text.Collator collator = java.text.Collator.getInstance();
    result.sort(
        (a, b) ->
            collator.compare(
                a.loadLabel(activity.getPackageManager()),
                b.loadLabel(activity.getPackageManager())));
    return result;
  }

  public void add(AppWidgetProviderInfo info, boolean onHome) {
    bind(info, onHome, null);
  }

  private void bind(AppWidgetProviderInfo info, boolean home, LauncherApps.PinItemRequest pin) {
    cancel();
    try {
      if (info == null || pin != null && !pin.isValid()) {
        fail();
        return;
      }
      pinRequest = pin;
      long serial =
          activity.getSystemService(UserManager.class).getSerialNumberForUser(info.getProfile());
      int id = host.allocateAppWidgetId();
      store.beginWidget(id, home, info.provider.flattenToString(), serial, pin != null);
      Bundle sizes = options(info);
      if (manager.bindAppWidgetIdIfAllowed(id, info.getProfile(), info.provider, sizes)) {
        configure(id);
      } else {
        Intent intent =
            new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.getProfile())
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, sizes);
        activity.startActivityForResult(intent, BIND);
      }
    } catch (RuntimeException e) {
      fail();
    }
  }

  private Bundle options(AppWidgetProviderInfo info) {
    Bundle b = new Bundle();
    int width = activity.contentWidthDp() - 64;
    b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, Math.max(1, width));
    b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, Math.max(1, width));
    int height = initialHeight(info);
    b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height);
    b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height);
    b.putInt(
        AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
        AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);
    return b;
  }

  public int initialHeight(AppWidgetProviderInfo info) {
    int min = (int) Math.ceil(info.minHeight / activity.getResources().getDisplayMetrics().density);
    return Math.max(100, Math.min(640, min + 16));
  }

  void savePending(Bundle state) {
    if (pinRequest != null) state.putParcelable("widgetPin", pinRequest);
  }

  void restorePending(Bundle state) {
    if (state != null && store.pending() >= 0 && store.bool("pendingExternal", false))
      pinRequest = state.getParcelable("widgetPin");
  }

  public void pin(LauncherApps.PinItemRequest request) {
    try {
      bind(request.getAppWidgetProviderInfo(activity), true, request);
    } catch (RuntimeException unavailable) {
      fail();
    }
  }

  private AppWidgetProviderInfo boundProvider(int id) {
    AppWidgetProviderInfo info = manager.getAppWidgetInfo(id);
    if (info == null || id != store.pending()) return null;
    String requested = store.string("pendingProvider", info.provider.flattenToString());
    String user =
        Long.toString(
            activity.getSystemService(UserManager.class).getSerialNumberForUser(info.getProfile()));
    if (!requested.equals(info.provider.flattenToString())
        || !user.equals(store.string("pendingUser", user))) return null;
    return info;
  }

  private void configure(int id) {
    AppWidgetProviderInfo info = boundProvider(id);
    if (info == null) {
      fail();
      return;
    }
    // Externally requested widgets arrive configured by their own app.
    if (store.bool("pendingExternal", false)) {
      complete(id);
      return;
    }
    boolean optional =
        Build.VERSION.SDK_INT >= 31
            && (info.widgetFeatures & AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL)
                != 0
            && (info.widgetFeatures & AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0;
    if (info.configure != null && !optional) {
      try {
        host.startAppWidgetConfigureActivityForResult(activity, id, 0, CONFIGURE, null);
      } catch (RuntimeException e) {
        fail();
      }
    } else complete(id);
  }

  public void result(int request, int result, Intent data) {
    if (request == RECONFIGURE) {
      activity.render();
      return;
    }
    int id = store.pending();
    if (id < 0) return;
    if (result != Activity.RESULT_OK) {
      cancel();
      activity.render();
      return;
    }
    try {
      if (data != null && data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id) != id) {
        fail();
        return;
      }
      if (request == BIND) configure(id);
      else if (request == CONFIGURE) complete(id);
    } catch (RuntimeException unavailable) {
      fail();
    }
  }

  private void complete(int id) {
    AppWidgetProviderInfo info = boundProvider(id);
    if (info == null) {
      fail();
      return;
    }
    Store.Widget w = new Store.Widget();
    w.id = id;
    w.provider = info.provider.flattenToString();
    w.label = info.loadLabel(activity.getPackageManager());
    w.user = activity.getSystemService(UserManager.class).getSerialNumberForUser(info.getProfile());
    w.height = initialHeight(info);
    w.home = store.bool("pendingHome", true);
    List<Store.Widget> list = store.widgets();
    boolean exists = false;
    for (Store.Widget old : list) if (old.id == id) exists = true;
    if (!exists) {
      list.add(w);
      store.widgets(list);
    }
    if (store.bool("pendingExternal", false)) {
      // Acknowledge the pin only after Android has bound this provider to our host ID.
      Bundle extras = new Bundle();
      extras.putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
      boolean accepted = false;
      try {
        accepted = pinRequest != null && pinRequest.isValid() && pinRequest.accept(extras);
      } catch (RuntimeException expired) {
        /* A provider can withdraw its request while consent is open. */
      }
      if (!accepted) {
        list.removeIf(item -> item.id == id);
        store.widgets(list);
        fail();
        return;
      }
    }
    store.pending(-1);
    pinRequest = null;
    activity.widgetAdded(w.home);
  }

  public void cancel() {
    int pending = store.pending();
    if (pending >= 0) {
      boolean saved = false;
      for (Store.Widget w : store.widgets()) if (w.id == pending) saved = true;
      if (!saved) host.deleteAppWidgetId(pending);
    }
    store.pending(-1);
    pinRequest = null;
  }

  private void fail() {
    cancel();
    activity.toast(
        activity.t(
            "Не удалось добавить виджет. Попробуйте ещё раз.",
            "Couldn't add this widget. Please try again."));
    activity.render();
  }

  public AppWidgetHostView view(Store.Widget widget) {
    AppWidgetProviderInfo info = manager.getAppWidgetInfo(widget.id);
    if (info == null) return null;
    AppWidgetHostView view = host.createView(activity, widget.id, info);
    view.addOnLayoutChangeListener(
        (v, l, t, r, b, ol, ot, or, ob) -> {
          if (r - l <= 0 || b - t <= 0 || (r - l == or - ol && b - t == ob - ot)) return;
          float density = activity.getResources().getDisplayMetrics().density;
          int width = (int) ((r - l) / density), height = (int) ((b - t) / density);
          view.updateAppWidgetSize(null, width, height, width, height);
        });
    return view;
  }

  public void remove(int id) {
    List<Store.Widget> list = store.widgets();
    list.removeIf(w -> w.id == id);
    store.widgets(list);
    host.deleteAppWidgetId(id);
  }

  public void update(Store.Widget widget) {
    List<Store.Widget> list = store.widgets();
    for (int i = 0; i < list.size(); i++) if (list.get(i).id == widget.id) list.set(i, widget);
    store.widgets(list);
  }

  public void move(int id, int delta) {
    List<Store.Widget> list = store.widgets();
    for (int i = 0; i < list.size(); i++)
      if (list.get(i).id == id) {
        int to = i + delta;
        if (to >= 0 && to < list.size()) {
          Store.Widget w = list.remove(i);
          list.add(to, w);
          store.widgets(list);
        }
        break;
      }
  }

  public void reconfigure(int id) {
    try {
      host.startAppWidgetConfigureActivityForResult(activity, id, 0, RECONFIGURE, null);
    } catch (RuntimeException e) {
      activity.toast(
          activity.t("У виджета нет доступных настроек", "This widget has no available settings"));
    }
  }
}
