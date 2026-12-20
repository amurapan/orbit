package app.tiho.fixture;

import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

public class ListService extends RemoteViewsService {
  @Override
  public RemoteViewsFactory onGetViewFactory(Intent intent) {
    return new RemoteViewsFactory() {
      public void onCreate() {}

      public void onDataSetChanged() {}

      public void onDestroy() {}

      public int getCount() {
        return 30;
      }

      public RemoteViews getViewAt(int position) {
        RemoteViews row = new RemoteViews(getPackageName(), R.layout.list_item);
        row.setTextViewText(R.id.item, "Task " + (position + 1));
        return row;
      }

      public RemoteViews getLoadingView() {
        return null;
      }

      public int getViewTypeCount() {
        return 1;
      }

      public long getItemId(int position) {
        return position;
      }

      public boolean hasStableIds() {
        return true;
      }
    };
  }
}
