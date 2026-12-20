package app.tiho.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Small atomic state documents; widget IDs never leave this installation. */
public final class Store {
  private final SharedPreferences prefs;
  private String aliasDocument;
  private JSONObject aliasCache;

  public Store(Context context) {
    prefs = context.getSharedPreferences("tiho", Context.MODE_PRIVATE);
  }

  boolean has(String key) {
    return prefs.contains(key);
  }

  public String string(String key, String fallback) {
    return prefs.getString(key, fallback);
  }

  public boolean bool(String key, boolean fallback) {
    return prefs.getBoolean(key, fallback);
  }

  public int integer(String key, int fallback) {
    return prefs.getInt(key, fallback);
  }

  public void set(String key, String value) {
    prefs.edit().putString(key, value).apply();
  }

  public void set(String key, boolean value) {
    prefs.edit().putBoolean(key, value).apply();
  }

  public void set(String key, int value) {
    prefs.edit().putInt(key, value).apply();
  }

  public List<String> list(String key) {
    List<String> result = new ArrayList<>();
    try {
      JSONArray a = new JSONArray(string(key, "[]"));
      for (int i = 0; i < a.length(); i++) result.add(a.getString(i));
    } catch (JSONException ignored) {
    }
    return result;
  }

  public void list(String key, List<String> value) {
    if ("favorites".equals(key)) {
      List<String> before = list("favorites");
      List<String> next = Orbit.arrange(list("orbitSlots"), value);
      // A pure reorder is explicit. Retain the vacant slots between the occupied ones.
      if (before.size()==value.size() && !before.equals(value)
          && new HashSet<>(before).equals(new HashSet<>(value))) {
        int n=0;
        for(int i=0;i<next.size();i++) if(!next.get(i).isEmpty()) next.set(i,value.get(n++));
      }
      saveSlots(next);
    } else set(key, new JSONArray(value).toString());
  }

  List<String> slots(){
    // Upgrade older lists lazily, without changing the stored order on read.
    return Orbit.arrange(list("orbitSlots"), list("favorites"));
  }

  void saveSlots(List<String> slots) {
    List<String> compact = Orbit.compact(slots);
    prefs.edit().putString("orbitSlots",new JSONArray(compact).toString())
      .putString("favorites",new JSONArray(Orbit.occupied(compact)).toString()).apply();
  }

  public void toggle(String key, String id) {
    List<String> entries = list(key);
    if (!entries.remove(id)) entries.add(id);
    list(key, entries);
  }

  public String alias(String id, String fallback) {
    try {
      String document = string("aliases", "{}");
      if (!document.equals(aliasDocument)) {
        aliasCache = new JSONObject(document);
        aliasDocument = document;
      }
      return aliasCache.optString(id, fallback);
    } catch (JSONException e) {
      return fallback;
    }
  }

  public void setAlias(String id, String name) {
    try {
      JSONObject a = new JSONObject(string("aliases", "{}"));
      if (name.trim().isEmpty()) a.remove(id);
      else a.put(id, name.trim());
      set("aliases", a.toString());
    } catch (JSONException ignored) {
    }
  }

  public void move(String key, String id, int direction) {
    List<String> a = list(key);
    int from = a.indexOf(id), to = from + direction;
    if (from >= 0 && to >= 0 && to < a.size()) {
      a.remove(from);
      a.add(to, id);
      list(key, a);
    }
  }

  public List<Widget> widgets() {
    List<Widget> result = new ArrayList<>();
    try {
      JSONArray a = new JSONArray(string("widgets", "[]"));
      for (int i = 0; i < a.length(); i++) result.add(Widget.from(a.getJSONObject(i)));
    } catch (JSONException ignored) {
    }
    return result;
  }

  public void widgets(List<Widget> widgets) {
    JSONArray a = new JSONArray();
    for (Widget w : widgets) a.put(w.json());
    // Commit before accepting an external pin request or completing an add transaction.
    prefs.edit().putString("widgets", a.toString()).commit();
  }

  /** Persist binding details together. Android can recreate the host in its consent dialog. */
  void beginWidget(int id, boolean home, String provider, long user, boolean external) {
    prefs
        .edit()
        .putInt("pendingWidget", id)
        .putBoolean("pendingHome", home)
        .putString("pendingProvider", provider)
        .putString("pendingUser", Long.toString(user))
        .putBoolean("pendingExternal", external)
        .commit();
  }

  public void pending(int id) {
    SharedPreferences.Editor e = prefs.edit().putInt("pendingWidget", id);
    if (id < 0)
      e.remove("pendingHome")
          .remove("pendingProvider")
          .remove("pendingUser")
          .remove("pendingExternal");
    e.commit();
  }

  public int pending() {
    return integer("pendingWidget", -1);
  }

  public String exportBackup() throws JSONException {
    JSONObject root = new JSONObject().put("format", "tiho").put("version", 1);
    JSONObject settings = new JSONObject();
    for (String key : new String[] {"theme", "accent", "typeface", "language"})
      settings.put(key, string(key, key.equals("theme")?"dark":"system"));
    for (String key : new String[] {"icons", "haptics", "clock", "date", "autoKeyboard", "serene"})
      settings.put(
          key,
          bool(key, !key.equals("autoKeyboard") && !key.equals("icons") && !key.equals("serene")));
    settings.put(
        "wallpaper",
        "photo".equals(string("wallpaper", ""))
            ? "amber"
            : string("wallpaper", string("theme", "system").equals("amoled") ? "black" : "amber"));
    settings.put("homeLabels", bool("homeLabels", true));
    settings.put("lineIcons", bool("lineIcons", true));
    settings.put("listMode", bool("listMode", true));
    settings.put("glass", bool("glass", true));
    settings.put("motion", bool("motion", true));
    settings.put("textSize", integer("textSize", 29));
    settings.put("intention", string("intention", ""));
    root.put("settings", settings)
        .put("favorites", new JSONArray(list("favorites")))
        .put("orbitSlots", new JSONArray(slots()))
        .put("hidden", new JSONArray(list("hidden")))
        .put("aliases", new JSONObject(string("aliases", "{}")));
    JSONArray layouts = new JSONArray();
    for (Widget w : widgets()) {
      JSONObject j = w.json();
      j.remove("id");
      layouts.put(j);
    }
    return root.put("widgetLayouts", layouts).toString(2);
  }

  public void importBackup(String input) throws JSONException {
    if (input.length() > 1_000_000) throw new JSONException("File too large");
    JSONObject root = new JSONObject(input);
    if (!"tiho".equals(root.getString("format")) || root.getInt("version") != 1)
      throw new JSONException("Unknown format");
    JSONObject s = root.getJSONObject("settings"), aliases = root.getJSONObject("aliases");
    List<String> favorites = validatedIds(root.getJSONArray("favorites")),
        hidden = validatedIds(root.getJSONArray("hidden"));
    List<String> slots=new ArrayList<>(favorites);
    if(root.has("orbitSlots")){
      JSONArray raw=root.getJSONArray("orbitSlots");
      if(raw.length()>2000*Orbit.SIZE)throw new JSONException("Too many slots");
      slots.clear();
      for(int i=0;i<raw.length();i++){
        Object id=raw.get(i);
        if(!(id instanceof String))throw new JSONException("Invalid position");
        slots.add((String) id);
      }
      if (!Orbit.occupied(slots).equals(favorites)) throw new JSONException("Positions mismatch");
      slots=Orbit.compact(slots);
    }
    JSONObject cleanedAliases = new JSONObject();
    var keys = aliases.keys();
    int count = 0;
    while (keys.hasNext()) {
      String key = keys.next();
      String value = aliases.getString(key);
      if (++count > 2000 || key.length() > 500 || value.length() > 80)
        throw new JSONException("Invalid alias");
      cleanedAliases.put(key, value);
    }
    String theme = allowed(s.getString("theme"), "system", "light", "dark", "amoled");
    String accent = allowed(s.getString("accent"), "system", "clay", "sage", "blue", "plum");
    String font = allowed(s.getString("typeface"), "system", "sans", "serif");
    String lang = allowed(s.getString("language"), "system", "ru", "en");
    int size = s.getInt("textSize");
    if (size < 22 || size > 42) throw new JSONException("Invalid size");
    String intention = s.optString("intention", "");
    if (intention.length() > 120) throw new JSONException("Invalid note");
    // Validate everything before the single atomic preferences write.
    SharedPreferences.Editor e =
        prefs
            .edit()
            .putString("theme", theme)
            .putString("accent", accent)
            .putString("typeface", font)
            .putString("language", lang)
            .putInt("textSize", size);
    e.putString(
        "wallpaper",
        s.has("wallpaper")
            ? allowed(s.getString("wallpaper"), "amber","tide","rose","lake", "coast", "dunes", "black")
            : theme.equals("amoled") ? "black" : "amber");
    e.putBoolean("homeLabels", !s.has("homeLabels") || s.getBoolean("homeLabels"));
    e.putBoolean("lineIcons", !s.has("lineIcons") || s.getBoolean("lineIcons"));
    e.putBoolean("listMode", !s.has("listMode") || s.getBoolean("listMode"));
    e.putBoolean("glass", s.has("glass") ? s.getBoolean("glass") : true);
    e.putBoolean("motion", s.has("motion") ? s.getBoolean("motion") : true);
    for (String key : new String[] {"icons", "haptics", "clock", "date", "autoKeyboard", "serene"})
      e.putBoolean(key, s.getBoolean(key));
    if (intention.isEmpty()) e.remove("intention");
    else e.putString("intention", intention);
    e.putString("orbitSlots",new JSONArray(slots).toString())
        .putString("favorites", new JSONArray(favorites).toString())
        .putString("hidden", new JSONArray(hidden).toString())
        .putString("aliases", cleanedAliases.toString())
        .commit();
  }

  private static List<String> validatedIds(JSONArray a) throws JSONException {
    if (a.length() > 2000) throw new JSONException("Too many apps");
    List<String> ids = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (int i = 0; i < a.length(); i++) {
      String id = a.getString(i);
      if (id.length() > 500 || id.trim().isEmpty()) throw new JSONException("Invalid app");
      if (seen.add(id)) ids.add(id);
    }
    return ids;
  }

  private static String allowed(String value, String... choices) throws JSONException {
    for (String choice : choices) if (choice.equals(value)) return value;
    throw new JSONException("Invalid setting");
  }

  public static final class Widget {
    public int id, height;
    public boolean home;
    public String provider, label;
    public long user;

    public JSONObject json() {
      JSONObject j = new JSONObject();
      try {
        j.put("id", id)
            .put("height", height)
            .put("home", home)
            .put("provider", provider)
            .put("label", label)
            .put("user", user);
      } catch (JSONException ignored) {
      }
      return j;
    }

    static Widget from(JSONObject j) throws JSONException {
      Widget w = new Widget();
      w.id = j.getInt("id");
      w.height = Math.max(72, Math.min(640, j.optInt("height", 180)));
      w.home = j.optBoolean("home");
      w.provider = j.getString("provider");
      w.label = j.optString("label", "Widget");
      w.user = j.optLong("user", 0);
      return w;
    }
  }
}
