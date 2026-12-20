package app.tiho.fixture;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

public final class PinActivity extends Activity {
  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    col.setPadding(32, 100, 32, 32);
    Button widget = new Button(this);
    widget.setText("Request widget pin");
    col.addView(widget);
    widget.setOnClickListener(
        v ->
            AppWidgetManager.getInstance(this)
                .requestPinAppWidget(new ComponentName(this, TestWidget.class), null, null));
    Button shortcut = new Button(this);
    shortcut.setText("Request shortcut pin");
    col.addView(shortcut);
    shortcut.setOnClickListener(
        v -> {
          ShortcutInfo info =
              new ShortcutInfo.Builder(this, "counter-shortcut")
                  .setShortLabel("Counter shortcut")
                  .setIcon(Icon.createWithResource(this, android.R.drawable.ic_menu_view))
                  .setIntent(new Intent(this, PinActivity.class).setAction(Intent.ACTION_VIEW))
                  .build();
          getSystemService(ShortcutManager.class).requestPinShortcut(info, null);
        });
    setContentView(col);
  }
}
