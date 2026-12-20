package app.tiho.launcher;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared palette, type scale and touch feedback. */
public final class Design {
  public final MainActivity a;
  final int bg, ink, muted, surface, line, accent, soft, onAccent, danger;
  final boolean dark;
  final int scene, sky, warm;
  final Typeface font;
  static final int IVORY = 0xfffbf8f3;

  Design(MainActivity a, Store store) {
    this.a = a;
    String theme = store.string("theme", "dark");
    dark =
        theme.equals("dark")
            || theme.equals("amoled")
            || (theme.equals("system")
                && (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES);
    font = a.getResources().getFont(R.font.onest);
    int saved=Backdrop.index(store.string("wallpaper",theme.equals("amoled")?"black":"amber"));
    scene=saved==PhotoWallpaper.INDEX&&!a.photo.available()?0:saved;
    sky=IVORY;
    warm=Backdrop.light(scene);
    bg = theme.equals("amoled") ? Color.BLACK : dark ? 0xff080e1b : 0xfff8f7f5;
    ink = dark ? 0xfff6f6fb : 0xff131925;
    muted = dark ? 0xffb3bece : 0xff555f71;
    surface = dark ? 0xff131d2d : 0xffffffff;
    line = dark ? 0xff293344 : 0xffdedfe6;
    accent=dark ? warm : switch(Backdrop.planet(scene)){
      case 1 -> 0xff00577f;
      case 2 -> 0xff9d345e;
      default -> 0xff9e3f14;
    };
    onAccent=dark?0xff101828:Color.WHITE;
    soft = dark ? 0xff1c273b : 0xffebecf1;
    danger = dark ? 0xffff9c99 : 0xffb22f27;
  }

  void weight(TextView view, int w) {
    view.setTypeface(font);
    view.setFontVariationSettings("'wght' " + w);
  }

  TextView strong(String s, float size, int color) {
    TextView v = text(s, size, color);
    weight(v, 600);
    v.setLetterSpacing(size > 20 ? -.04f : -.016f);
    return v;
  }

  android.graphics.drawable.Drawable art(int index, boolean small) {
    return new Backdrop(a, index, small, !small);
  }

  void frost(View view, float radius, boolean light) {
    boolean glass = a.store.bool("glass", true);
    GradientDrawable shape =
        shape(
            light ? (glass ? 0x43fff9e9 : 0xffffecd5) : (glass ? 0x88314145 : 0xff25363b), radius);
    if (glass) {
      shape.setColors(
          light ? new int[] {0x70fff8eb, 0x36ffeacf} : new int[] {0xab48575b, 0x8a23363a});
      shape.setOrientation(GradientDrawable.Orientation.TL_BR);
      shape.setStroke(Math.max(1, dp(.65f)), light ? 0x80ffffff : 0x38ffffff);
    }
    view.setBackground(shape);
    view.setClipToOutline(true);
  }

  void tappable(View v, String description, Runnable action) {
    v.setFocusable(true);
    if (description != null) v.setContentDescription(description);
    motion(v);
    v.setOnClickListener(
        x -> {
          a.haptic();
          action.run();
        });
  }

  LinearLayout.LayoutParams sized(int w, int h) {
    return new LinearLayout.LayoutParams(w > 0 ? dp(w) : w, h > 0 ? dp(h) : h);
  }

  LinearLayout.LayoutParams flex() {
    return new LinearLayout.LayoutParams(0, -2, 1);
  }

  public int dp(float value) {
    return Math.round(value * a.getResources().getDisplayMetrics().density);
  }

  public LinearLayout column() {
    LinearLayout v = new LinearLayout(a);
    v.setOrientation(LinearLayout.VERTICAL);
    return v;
  }

  public LinearLayout row() {
    LinearLayout v = new LinearLayout(a);
    v.setOrientation(LinearLayout.HORIZONTAL);
    v.setGravity(Gravity.CENTER_VERTICAL);
    return v;
  }

  public TextView text(String text, float size, int color) {
    TextView v = new TextView(a);
    v.setText(text);
    v.setTextSize(size);
    v.setLetterSpacing(-.015f);
    v.setTextColor(color);
    v.setTypeface(font);
    v.setFontFeatureSettings("kern");
    v.setIncludeFontPadding(false);
    return v;
  }

  public TextView label(String text) {
    TextView v = text(text, 14, muted);
    weight(v, 580);
    return v;
  }

  public TextView button(String title, Runnable action) {
    TextView v = text(title, 14, ink);
    v.setMinHeight(dp(48));
    v.setMinWidth(dp(48));
    v.setGravity(Gravity.CENTER);
    v.setPadding(dp(12), dp(10), dp(12), dp(10));
    v.setBackground(ripple(Color.TRANSPARENT, 10));
    motion(v);
    v.setFocusable(true);
    v.setOnClickListener(
        x -> {
          a.haptic();
          action.run();
        });
    return v;
  }

  public TextView primary(String title, Runnable action) {
    TextView v = button(title, action);
    weight(v, 580);
    v.setTextColor(onAccent);
    v.setBackground(ripple(accent, 17));
    v.setPadding(dp(20), dp(12), dp(20), dp(12));
    return v;
  }

  void panel(View v, int radius) {
    v.setBackground(shape(surface, radius));
    v.setClipToOutline(true);
  }

  android.widget.EditText field(String hint) {
    android.widget.EditText v = new android.widget.EditText(a);
    v.setSingleLine();
    v.setTextSize(16);
    v.setTypeface(font);
    v.setTextColor(ink);
    v.setHintTextColor(muted);
    v.setBackground(shape(soft, 16));
    v.setPadding(dp(16), dp(10), dp(14), dp(10));
    v.setMinHeight(dp(52));
    v.setHint(hint);
    return v;
  }

  public android.graphics.drawable.Drawable glyph(String name, int color, int size) {
    Glyph g = new Glyph(name, color);
    g.setBounds(0, 0, dp(size), dp(size));
    return g;
  }

  public android.widget.ImageView icon(String name, int color) {
    android.widget.ImageView v = new android.widget.ImageView(a);
    v.setImageDrawable(glyph(name, color, 24));
    v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    return v;
  }

  public android.widget.ImageView iconButton(String icon, String description, Runnable action) {
    android.widget.ImageView v = icon(icon, ink);
    v.setContentDescription(description);
    v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    v.setFocusable(true);
    v.setMinimumWidth(dp(48));
    v.setMinimumHeight(dp(48));
    pad(v, 13);
    v.setBackground(ripple(Color.TRANSPARENT, 12));
    motion(v);
    v.setOnClickListener(
        x -> {
          a.haptic();
          action.run();
        });
    return v;
  }

  android.widget.ImageView favoriteIcon(Apps.Entry app, int size) {
    if (android.os.Build.VERSION.SDK_INT >= 33
        && !app.work
        && app.shortcut == null
        && a.store.bool("lineIcons", true)) {
      android.graphics.drawable.Drawable icon = a.apps.icon(app);
      if (icon instanceof android.graphics.drawable.AdaptiveIconDrawable adaptive
          && adaptive.getMonochrome() != null) {
        var mono = adaptive.getMonochrome().mutate();
        mono.setTint(sky);
        var image = new android.widget.ImageView(a);
        image.setImageDrawable(
            new RoundedAppIcon(
                new android.graphics.drawable.AdaptiveIconDrawable(
                    new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT), mono),
                .32f));
        image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
      }
    }
    android.widget.ImageView image=appIcon(app,size);
    image.setBackground(null);
    image.setClipToOutline(false);
    return image;
  }

  public android.widget.ImageView appIcon(Apps.Entry app, int size) {
    android.widget.ImageView v = new android.widget.ImageView(a);
    bindIcon(v, app);
    v.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
    v.setBackground(shape(dark ? 0x12ffffff : 0x45ffffff, size * .26f));
    v.setClipToOutline(true);
    v.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
    v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    return v;
  }

  void bindIcon(android.widget.ImageView v, Apps.Entry app) {
    if (v.getTag() == app) return;
    v.setTag(app);
    android.graphics.drawable.Drawable drawable = a.apps.icon(app);
    // Preserve system work-profile badges and shortcut artwork as supplied by Android.
    if (!app.work
        && app.shortcut == null
        && drawable instanceof android.graphics.drawable.AdaptiveIconDrawable adaptive)
      drawable = new RoundedAppIcon(adaptive);
    v.setImageDrawable(drawable);
    v.setAlpha(app.quiet ? .46f : 1f);
  }

  LinearLayout searchBox(
      android.widget.EditText input, String query, java.util.function.Consumer<String> onChange) {
    LinearLayout bar = row();
    bar.setPadding(dp(17), 0, dp(3), 0);
    bar.setBackground(shape(soft, 18));
    bar.addView(icon("search", muted), sized(21, 21));
    input.setBackground(null);
    input.setPadding(dp(11), dp(8), 0, dp(8));
    input.setInputType(
        android.text.InputType.TYPE_CLASS_TEXT
            | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
    bar.addView(input, flex());
    View clear =
        iconButton("close", a.t("Очистить поиск", "Clear search"), () -> input.setText(""));
    clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
    bar.addView(clear, sized(48, 48));
    input.setText(query);
    input.setSelection(input.length());
    input.addTextChangedListener(
        new android.text.TextWatcher() {
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          public void afterTextChanged(android.text.Editable e) {}

          public void onTextChanged(CharSequence s, int start, int before, int count) {
            clear.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
            onChange.accept(s.toString());
          }
        });
    return bar;
  }

  public boolean animated() {
    return a.store.bool("motion", true) && android.animation.ValueAnimator.areAnimatorsEnabled();
  }

  public void motion(View v) {
    if (!animated()) return;
    android.animation.StateListAnimator states = new android.animation.StateListAnimator();
    var press =
        android.animation.ObjectAnimator.ofPropertyValuesHolder(
            v,
            android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, .965f),
            android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, .965f));
    press.setDuration(110);
    var release =
        android.animation.ObjectAnimator.ofPropertyValuesHolder(
            v,
            android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 1f),
            android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f));
    release.setDuration(340);
    release.setInterpolator(new android.view.animation.OvershootInterpolator(1.1f));
    states.addState(new int[] {android.R.attr.state_pressed}, press);
    states.addState(new int[] {}, release);
    v.setStateListAnimator(states);
  }

  public void enter(View view) {
    if (!animated()) return;
    view.setAlpha(.72f);
    view.setTranslationY(dp(12));
    view.animate()
        .alpha(1)
        .translationY(0)
        .setDuration(250)
        .setInterpolator(new android.view.animation.PathInterpolator(.2f, .75f, .2f, 1f))
        .start();
  }

  public GradientDrawable shape(int color, float radius) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(radius));
    return d;
  }

  public GradientDrawable outline(int color, float radius) {
    GradientDrawable d = shape(color, radius);
    d.setStroke(dp(1), line);
    return d;
  }

  public RippleDrawable ripple(int color, float radius) {
    return new RippleDrawable(
        ColorStateList.valueOf((ink & 0xffffff) | 0x1f000000),
        shape(color, radius),
        shape(Color.WHITE, radius));
  }

  public View space(int height) {
    View v = new View(a);
    v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(height)));
    return v;
  }

  public View rule() {
    View v = new View(a);
    v.setBackgroundColor(line);
    v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(1)));
    return v;
  }

  public void pad(View v, int n) {
    v.setPadding(dp(n), dp(n), dp(n), dp(n));
  }

  public void margin(View v, int top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = dp(top);
    v.setLayoutParams(p);
  }
}
