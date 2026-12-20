package app.tiho.launcher;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.os.Bundle;
import java.util.Arrays;
import org.json.JSONArray;
import org.json.JSONObject;

/** Runs against Android's real JSON/preferences implementation in an isolated store. */
public final class StateChecks extends Instrumentation {
  private int checks;

  @Override
  public void onCreate(Bundle args) {
    super.onCreate(args);
    start();
  }

  @Override
  public void onStart() {
    Bundle result = new Bundle();
    try {
      Context context =
          new ContextWrapper(getTargetContext()) {
            @Override
            public SharedPreferences getSharedPreferences(String name, int mode) {
              return super.getSharedPreferences("test_" + name, mode);
            }
          };
      context.getSharedPreferences("tiho", 0).edit().clear().commit();
      checkImageRotation(context);
      Store store = new Store(context);
      Apps.Entry camera = entry("com.android.camera2"),
          phone = entry("com.android.dialer"),
          other = entry("app.tiho.other");
      java.util.List<Apps.Entry> installed = Arrays.asList(camera, other, phone);
      Favorites.initialize(store, java.util.Collections.emptyList());
      check(!store.has("favorites"), "empty package scan can be retried");
      Favorites.initialize(store, installed);
      check(
          store.list("favorites").equals(Arrays.asList(phone.id, camera.id)),
          "seeds installed favorites in functional order");
      check(
          "message".equals(Favorites.symbol(entry("com.android.messaging"))),
          "stock messaging uses the same symbol on Android 8");
      store.list("favorites", java.util.Collections.emptyList());
      Favorites.initialize(store, installed);
      check(store.list("favorites").isEmpty(), "explicit empty selection stays empty");
      context.getSharedPreferences("tiho", 0).edit().clear().commit();
      store.set("onboarded", true);
      Favorites.initialize(store, installed);
      check(!store.has("favorites"), "upgrade without favorites keeps choice");
      context.getSharedPreferences("tiho", 0).edit().clear().commit();
      phone.work = true;
      store.toggle("hidden", camera.id);
      Favorites.initialize(store, installed);
      check(store.list("favorites").isEmpty(), "does not seed work, hidden or unknown apps");
      check(
          Favorites.symbol(phone) == null && Favorites.symbol(other) == null,
          "no replacement of badged icons");
      context.getSharedPreferences("tiho", 0).edit().clear().commit();
      store.saveSlots(Arrays.asList("",camera.id,"","",phone.id));
      String moved = store.exportBackup();
      store.toggle("favorites",camera.id);
      check(store.slots().indexOf(phone.id)==4,"removal retains the remaining direction");
      store.importBackup(moved);
      check(store.slots().indexOf(camera.id)==1 && store.slots().indexOf(phone.id)==4, "custom slots round trip");
      JSONObject corrupt=new JSONObject(moved);
      corrupt.put("orbitSlots",new JSONArray().put(phone.id));
      reject(store,corrupt.toString());
      check(moved.equals(store.exportBackup()),"bad directions rejected atomically");
      JSONObject preOrbit=new JSONObject(moved);
      preOrbit.remove("orbitSlots");
      store.importBackup(preOrbit.toString());
      check(store.slots().equals(Arrays.asList(camera.id,phone.id)),"2.0 backup assigns seats clockwise");
      context.getSharedPreferences("tiho", 0).edit().clear().commit();
      store.set("wallpaper", "photo");
      String privatePhoto = store.exportBackup();
      check(
          new JSONObject(privatePhoto)
              .getJSONObject("settings")
              .getString("wallpaper")
              .equals("amber"),
          "no photo in backup");
      store.set("wallpaper", "coast");
      store.set("homeLabels", false);
      store.set("lineIcons", false);
      store.set("listMode", true);

      store.list("favorites", Arrays.asList("0|pkg/A", "0|pkg/B"));
      store.move("favorites", "0|pkg/A", -1);
      check(store.list("favorites").get(0).equals("0|pkg/A"), "first cannot move up");
      store.move("favorites", "0|pkg/A", 1);
      check(store.list("favorites").get(1).equals("0|pkg/A"), "favorite order");
      store.setAlias("0|pkg/A", "Личное");
      store.toggle("hidden", "0|pkg/B");
      store.set("intention", "Прогуляться");
      store.set("theme", "dark");
      store.set("glass", false);
      store.set("motion", false);
      String backup = store.exportBackup();
      store.set("theme", "light");
      store.setAlias("0|pkg/A", "");
      store.importBackup(backup);
      check(store.string("theme", "").equals("dark"), "theme round trip");
      check(store.string("wallpaper", "").equals("coast"), "wallpaper round trip");
      check(
          !store.bool("homeLabels", true)
              && !store.bool("lineIcons", true)
              && store.bool("listMode", false),
          "new appearance options round trip");
      JSONObject badScene = new JSONObject(backup);
      badScene.getJSONObject("settings").put("wallpaper", "invalid");
      reject(store, badScene.toString());
      check(store.exportBackup().equals(backup), "bad wallpaper does not alter preferences");
      JSONObject badOption = new JSONObject(backup);
      badOption.getJSONObject("settings").put("homeLabels", new JSONObject());
      reject(store, badOption.toString());
      check(
          store.exportBackup().equals(backup), "invalid labels setting does not alter preferences");
      check(
          !store.bool("glass", true) && !store.bool("motion", true), "glass and motion round trip");
      JSONObject legacy = new JSONObject(backup);
      legacy.getJSONObject("settings").remove("glass");
      legacy.getJSONObject("settings").remove("motion");
      for (String key : new String[] {"wallpaper", "homeLabels", "lineIcons", "listMode"})
        legacy.getJSONObject("settings").remove(key);
      store.importBackup(legacy.toString());
      check(
          store.bool("homeLabels", false)
              && store.bool("lineIcons", false)
              && store.bool("listMode", false),
          "old backups get icon defaults");
      check("amber".equals(store.string("wallpaper", "")), "old backups get amber");
      check(
          store.list("favorites").equals(Arrays.asList("0|pkg/B", "0|pkg/A")),
          "legacy backup retains order");
      check(
          store.bool("glass", false) && store.bool("motion", false),
          "old backups get visual defaults");
      store.importBackup(backup);
      JSONObject malformed = new JSONObject(backup);
      malformed.getJSONObject("settings").put("glass", new JSONObject());
      reject(store, malformed.toString());
      check(store.exportBackup().equals(backup), "malformed glass setting is atomic");
      check(store.alias("0|pkg/A", "").equals("Личное"), "unicode alias round trip");
      check(store.list("hidden").contains("0|pkg/B"), "hidden apps round trip");
      check(store.string("intention", "").equals("Прогуляться"), "note round trip");
      for (String invalid :
          Arrays.asList(
              "{}",
              "not json",
              new JSONObject(backup).put("version", 2).toString(),
              new JSONObject(backup).put("format", "other").toString())) {
        reject(store, invalid);
        check(store.exportBackup().equals(backup), "invalid import is atomic");
      }
      JSONObject invalid = new JSONObject(backup);
      invalid.getJSONObject("settings").put("textSize", 999);
      reject(store, invalid.toString());
      check(store.exportBackup().equals(backup), "invalid size is atomic");
      invalid = new JSONObject(backup);
      invalid.getJSONObject("settings").put("theme", "unknown");
      reject(store, invalid.toString());
      invalid = new JSONObject(backup);
      invalid.getJSONObject("settings").remove("icons");
      reject(store, invalid.toString());
      check(store.exportBackup().equals(backup), "missing boolean is atomic");
      JSONObject duplicate =
          new JSONObject(backup)
              .put("favorites", new JSONArray(Arrays.asList("0|pkg/A", "0|pkg/A")));
      duplicate.remove("orbitSlots");
      store.importBackup(duplicate.toString());
      check(store.list("favorites").size() == 1, "deduplicates favorites");
      Store.Widget widget = new Store.Widget();
      widget.id = 91;
      widget.height = 220;
      widget.home = true;
      widget.provider = "pkg/Widget";
      widget.label = "Calendar";
      widget.user = 0;
      store.widgets(Arrays.asList(widget));
      store.beginWidget(92, true, "pkg/Widget", 0, true);
      Store reopened = new Store(context);
      check(reopened.pending() == 92, "pending survives recreation");
      check(
          reopened.bool("pendingExternal", false)
              && reopened.bool("pendingHome", false)
              && "pkg/Widget".equals(reopened.string("pendingProvider", ""))
              && "0".equals(reopened.string("pendingUser", "")),
          "pin target survives recreation");
      reopened.pending(-1);
      check(
          !reopened.has("pendingExternal")
              && !reopened.has("pendingProvider")
              && !reopened.has("pendingUser")
              && reopened.pending() < 0,
          "cancel clears pending transaction");
      check(reopened.widgets().get(0).height == 220, "widget height survives recreation");
      check(
          !new JSONObject(reopened.exportBackup())
              .getJSONArray("widgetLayouts")
              .getJSONObject(0)
              .has("id"),
          "backup does not export live widget IDs");
      reopened.importBackup(backup);
      check(reopened.widgets().get(0).id == 91, "restore retains local widget bindings");
      store.setAlias("0|pkg/A", "   ");
      check(store.alias("0|pkg/A", "Original").equals("Original"), "blank alias restores original");
      store.toggle("favorites", "0|pkg/C");
      store.toggle("favorites", "0|pkg/C");
      check(!store.list("favorites").contains("0|pkg/C"), "favorite toggle removes entry");
      context.getSharedPreferences("tiho", 0).edit().clear().commit();
      Activity oldActivity =
          startActivitySync(
              new android.content.Intent(getTargetContext(), MainActivity.class)
                  .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
      // The main queue may be idle before the system delivers the relaunch on API 26.
      ActivityMonitor recreation = addMonitor(MainActivity.class.getName(), null, false);
      runOnMainSync(oldActivity::recreate);
      Activity current = waitForMonitorWithTimeout(recreation, 10000);
      waitForIdleSync();
      check(
          current != null && current != oldActivity && oldActivity.isDestroyed(),
          "activity recreated before testing the late callback");
      runOnMainSync(() -> ((MainActivity) oldActivity).loadApps());
      check(!current.isDestroyed(), "late refresh on destroyed activity is safe");
      checkHomeLabels((MainActivity) current);
      result.putString("stream", "\nPASS: " + checks + " Android state checks\n");
      finish(Activity.RESULT_OK, result);
    } catch (Throwable e) {
      result.putString(
          "stream",
          "\nFAIL after " + checks + " checks: " + android.util.Log.getStackTraceString(e));
      finish(Activity.RESULT_CANCELED, result);
    }
  }

  private void checkHomeLabels(MainActivity current) {
    for (int slot : new int[] {78, 88, 96, 111, 125}) {
      boolean[] layout = {true, true};
      StringBuilder clipped = new StringBuilder();
      runOnMainSync(
          () -> {
            OrbitView home = new OrbitView(current,java.util.Collections.emptyList(),0,null,null);
            int baseline = -1;
            for (String title : new String[] {"Телефон", "Сообщения", "Chrome", "Фото", "Камера","Календарь"}) {
              android.widget.TextView label = home.caption(title);
              int width = current.d.dp(slot);
              label.measure(
                  android.view.View.MeasureSpec.makeMeasureSpec(
                      width, android.view.View.MeasureSpec.EXACTLY),
                  android.view.View.MeasureSpec.makeMeasureSpec(
                      0, android.view.View.MeasureSpec.UNSPECIFIED));
              label.layout(0, 0, width, label.getMeasuredHeight());
              if (label.getLineCount() != 1 || label.getLayout().getEllipsisCount(0) != 0) {
                clipped.append(title).append(" ");
                layout[0] = false;
              }
              if (baseline < 0) baseline = label.getBaseline();
              layout[1] &= baseline == label.getBaseline();
            }
          });
      check(layout[0], "no orphan letters or ellipses at " + slot + " dp: " + clipped);
      check(layout[1], "aligned baselines at " + slot + " dp");
    }
  }

  private void checkImageRotation(Context context) throws Exception {
    java.io.File input =
        java.io.File.createTempFile("tiho-orientation-", ".jpg", context.getCacheDir());
    try {
      android.graphics.Bitmap image =
          android.graphics.Bitmap.createBitmap(120, 60, android.graphics.Bitmap.Config.ARGB_8888);
      android.graphics.Canvas canvas = new android.graphics.Canvas(image);
      canvas.drawColor(android.graphics.Color.BLUE);
      android.graphics.Paint paint = new android.graphics.Paint();
      paint.setColor(android.graphics.Color.RED);
      canvas.drawRect(0, 0, 60, 60, paint);
      try (java.io.FileOutputStream stream = new java.io.FileOutputStream(input)) {
        image.compress(android.graphics.Bitmap.CompressFormat.JPEG, 96, stream);
      }
      image.recycle();
      androidx.exifinterface.media.ExifInterface exif =
          new androidx.exifinterface.media.ExifInterface(input.getAbsolutePath());
      exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION, "6");
      exif.saveAttributes();
      android.graphics.Bitmap upright = PhotoWallpaper.decode(input);
      check(upright.getWidth() == 60 && upright.getHeight() == 120, "EXIF 90 degrees swaps axes");
      check(
          android.graphics.Color.red(upright.getPixel(30, 24)) > 200
              && android.graphics.Color.blue(upright.getPixel(30, 95)) > 200,
          "EXIF 90 degrees preserves top and bottom");
      upright.recycle();
      try (java.io.FileOutputStream stream = new java.io.FileOutputStream(input)) {
        stream.write(1);
      }
      try {
        PhotoWallpaper.decode(input);
        throw new AssertionError("invalid image accepted");
      } catch (java.io.IOException expected) {
        check(true, "invalid image rejected");
      }
    } finally {
      input.delete();
    }
  }

  private static Apps.Entry entry(String pkg) {
    Apps.Entry app = new Apps.Entry();
    app.id = "0|" + pkg + "/Main";
    app.component = new android.content.ComponentName(pkg, "Main");
    app.original = pkg;
    return app;
  }

  private void check(boolean value, String message) {
    if (!value) throw new AssertionError(message);
    checks++;
  }

  private void reject(Store store, String invalid) throws Exception {
    boolean rejected = false;
    try {
      store.importBackup(invalid);
    } catch (org.json.JSONException e) {
      rejected = true;
    }
    check(rejected, "reject invalid backup");
  }
}
