package app.tiho.fixture;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class TestWidget extends AppWidgetProvider {
  @Override
  public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    for (int id : ids) update(c, m, id, getClass());
  }

  @Override
  public void onReceive(Context c, Intent i) {
    super.onReceive(c, i);
    if ("app.tiho.fixture.INCREMENT".equals(i.getAction())) {
      int id = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
      var prefs = c.getSharedPreferences("counter", 0);
      prefs.edit().putInt("count" + id, prefs.getInt("count" + id, 0) + 1).apply();
      update(c, AppWidgetManager.getInstance(c), id, getClass());
    }
  }

  static void update(Context c, AppWidgetManager m, int id, Class<?> type) {
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    v.setTextViewText(
        R.id.count, "Counter: " + c.getSharedPreferences("counter", 0).getInt("count" + id, 0));
    Intent click =
        new Intent(c, type)
            .setAction("app.tiho.fixture.INCREMENT")
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
    v.setOnClickPendingIntent(
        R.id.increment,
        PendingIntent.getBroadcast(
            c, id, click, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    m.updateAppWidget(id, v);
  }
}
