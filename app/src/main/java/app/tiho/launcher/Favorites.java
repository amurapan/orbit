package app.tiho.launcher;

import java.util.*;

/** Private, on-device defaults only for the very first populated app list. */
final class Favorites {
  private static final Map<String, String> symbols = new HashMap<>();

  static {
    register(
        "phone",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.samsung.android.dialer",
        "com.android.contacts.dialer");
    register(
        "message",
        "com.google.android.apps.messaging",
        "com.android.messaging",
        "com.android.mms",
        "com.samsung.android.messaging");
    register(
        "compass",
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.android.browser",
        "com.sec.android.app.sbrowser",
        "com.brave.browser",
        "com.microsoft.emmx");
    register(
        "landscape",
        "com.google.android.apps.photos",
        "com.android.gallery3d",
        "com.sec.android.gallery3d",
        "com.miui.gallery");
    register(
        "camera",
        "com.android.camera",
        "com.google.android.googlecamera",
        "com.android.camera2",
        "com.sec.android.app.camera",
        "com.oplus.camera",
        "com.huawei.camera");
    register(
        "clock",
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.sec.android.app.clockpackage");
    register(
        "calendar",
        "com.google.android.calendar",
        "com.android.calendar",
        "com.samsung.android.calendar");
    register(
        "contact",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.samsung.android.app.contacts");
    register("mail", "com.google.android.gm", "com.android.email");
    register("pin", "com.google.android.apps.maps");
  }

  private static void register(String glyph, String... packages) {
    for (String pkg : packages) symbols.put(pkg, glyph);
  }

  static String symbol(Apps.Entry entry) {
    if (entry == null || entry.work || entry.shortcut != null) return null;
    return symbols.get(entry.component.getPackageName().toLowerCase(Locale.ROOT));
  }

  static void initialize(Store store, List<Apps.Entry> entries) {
    if (store.has("favorites") || store.bool("onboarded", false) || entries.isEmpty()) return;
    Set<String> hidden = new HashSet<>(store.list("hidden"));
    List<String> defaults = new ArrayList<>();
    for (String type :
        new String[] {
          "phone",
          "message",
          "compass",
          "landscape",
          "camera",
          "calendar",
          "clock",
          "contact",
          "mail",
          "pin"
        }) {
      for (Apps.Entry e : entries) {
        if (!e.quiet && !hidden.contains(e.id) && type.equals(symbol(e))) {
          defaults.add(e.id);
          break;
        }
      }
      if (defaults.size() == Orbit.SIZE) break;
    }
    store.list("favorites", defaults);
  }
}
