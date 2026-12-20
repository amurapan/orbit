package app.tiho.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.ShortcutInfo;
import android.graphics.drawable.Drawable;
import android.os.Process;
import android.os.UserHandle;
import android.os.UserManager;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;

public final class Apps {
  public final LauncherApps launcher;
  private final Context context;
  private final UserManager users;
  private final android.util.LruCache<Entry, Drawable.ConstantState> icons =
      new android.util.LruCache<>(64);

  public Apps(Context context) {
    this.context = context;
    launcher = context.getSystemService(LauncherApps.class);
    users = context.getSystemService(UserManager.class);
  }

  public List<Entry> load() {
    List<Entry> result = new ArrayList<>();
    for (UserHandle user : users.getUserProfiles()) {
      try {
        long serial = users.getSerialNumberForUser(user);
        boolean quiet = users.isQuietModeEnabled(user);
        boolean work = !user.equals(Process.myUserHandle());
        for (LauncherActivityInfo info : launcher.getActivityList(null, user)) {
          if (info.getComponentName().getPackageName().equals(context.getPackageName())) continue;
          Entry e = new Entry();
          e.component = info.getComponentName();
          e.user = user;
          e.serial = serial;
          try {
            e.original = info.getLabel().toString();
          } catch (RuntimeException brokenResource) {
            e.original = info.getComponentName().getPackageName();
          }
          e.id = serial + "|" + e.component.flattenToString();
          e.info = info;
          e.work = work;
          e.quiet = quiet;
          result.add(e);
        }
        if (launcher.hasShortcutHostPermission()) {
          LauncherApps.ShortcutQuery query =
              new LauncherApps.ShortcutQuery()
                  .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED);
          List<ShortcutInfo> shortcuts = launcher.getShortcuts(query, user);
          if (shortcuts != null)
            for (ShortcutInfo s : shortcuts) {
              Entry e = new Entry();
              e.component =
                  new ComponentName(
                      s.getPackage(),
                      s.getActivity() == null ? "" : s.getActivity().getClassName());
              e.user = user;
              e.serial = serial;
              e.original = String.valueOf(s.getShortLabel());
              e.shortcut = s;
              e.id = serial + "|shortcut|" + s.getPackage() + "|" + s.getId();
              e.work = work;
              e.quiet = quiet;
              result.add(e);
            }
        }
      } catch (RuntimeException ignored) {
        /* A locked profile must not break the personal list. */
      }
    }
    Collator collator = Collator.getInstance();
    result.sort((a, b) -> collator.compare(a.original, b.original));
    return result;
  }

  static boolean sameEntries(List<Entry> before, List<Entry> after) {
    if (before.size() != after.size()) return false;
    for (int i = 0; i < before.size(); i++) {
      Entry a = before.get(i), b = after.get(i);
      if (!a.id.equals(b.id) || !a.original.equals(b.original) || a.quiet != b.quiet) return false;
      if (a.shortcut != null
          && b.shortcut != null
          && a.shortcut.getLastChangedTimestamp() != b.shortcut.getLastChangedTimestamp())
        return false;
    }
    return true;
  }

  public void launch(Entry e) {
    if (e.shortcut != null) launcher.startShortcut(e.shortcut, null, null);
    else launcher.startMainActivity(e.component, e.user, null, null);
  }

  public Drawable icon(Entry e) {
    try {
      Drawable.ConstantState cached = icons.get(e);
      if (cached != null) return cached.newDrawable(context.getResources()).mutate();
      Drawable result =
          e.shortcut != null
              ? launcher.getShortcutBadgedIconDrawable(
                  e.shortcut, context.getResources().getDisplayMetrics().densityDpi)
              : e.info.getBadgedIcon(0);
      if (result == null) return context.getPackageManager().getDefaultActivityIcon();
      Drawable.ConstantState state = result.getConstantState();
      if (state != null) icons.put(e, state);
      return result.mutate();
    } catch (RuntimeException ex) {
      return context.getPackageManager().getDefaultActivityIcon();
    }
  }

  public static final class Entry {
    public String id, original;
    public ComponentName component;
    public UserHandle user;
    public long serial;
    public boolean work, quiet;
    LauncherActivityInfo info;
    public ShortcutInfo shortcut;
  }
}
