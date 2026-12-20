package app.tiho.fixture;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class ConfigureActivity extends Activity {
  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    setResult(RESULT_CANCELED);
    int id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(1);
    col.setPadding(40, 100, 40, 40);
    TextView title = new TextView(this);
    title.setText("Configure test widget");
    title.setTextSize(26);
    col.addView(title);
    Button save = new Button(this);
    save.setText("Save widget");
    col.addView(save);
    save.setOnClickListener(
        v -> {
          TestWidget.update(this, AppWidgetManager.getInstance(this), id, ConfiguredWidget.class);
          setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
          finish();
        });
    Button cancel = new Button(this);
    cancel.setText("Cancel widget");
    col.addView(cancel);
    cancel.setOnClickListener(v -> finish());
    setContentView(col);
  }
}
