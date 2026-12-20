package app.tiho.fixture;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;

public class ListWidget extends AppWidgetProvider {
  @Override
  public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
    for (int id : ids) {
      RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.list_widget);
      Intent intent =
          new Intent(context, ListService.class).setData(Uri.parse("tiho-fixture://list/" + id));
      views.setRemoteAdapter(R.id.items, intent);
      manager.updateAppWidget(id, views);
    }
  }
}
