package app.tiho.launcher;

import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

final class WallpaperScreen {
  private final MainActivity a;
  private final Design d;
  private final boolean compact;
  private final LinearLayout[] choices = new LinearLayout[Backdrop.KEYS.length];
  private int selected;
  private ImageView close, changePhoto;
  private TextView title;
  private TextView apply;
  private PlanetPreview preview;

  WallpaperScreen(MainActivity a, int scene) {
    this.a = a;
    d = a.d;
    selected = scene;
    compact = a.getResources().getConfiguration().screenHeightDp < 500;
  }

  View build() {
    LinearLayout col = d.column();
    col.setPadding(d.dp(18), d.dp(compact ? 6 : 16), d.dp(18), d.dp(compact ? 9 : 18));
    LinearLayout head = d.row();
    close = d.iconButton("close", a.t("Закрыть", "Close"), a::back);
    head.addView(close, d.sized(48, 48));
    title = d.strong(a.t("Обои", "Wallpaper"), 21, d.sky);
    title.setGravity(Gravity.CENTER);
    head.addView(title, d.flex());
    changePhoto =
        d.iconButton("landscape", a.t("Выбрать другое фото", "Choose another photo"), a::pickPhoto);
    head.addView(changePhoto, d.sized(48, 48));
    col.addView(head);
    PlanetPreview landscape=new PlanetPreview(a,selected,false,.5f);
    preview=landscape;
    landscape.setMinimumHeight(d.dp(compact?68:160));
    landscape.setOnTouchListener(
        new View.OnTouchListener() {
          float startX, startY;

          @Override
          public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
              case MotionEvent.ACTION_DOWN -> {
                startX = e.getX();
                startY = e.getY();
                return true;
              }
              case MotionEvent.ACTION_UP -> {
                float dx = e.getX() - startX;
                if (Math.abs(dx) > d.dp(54) && Math.abs(dx) > Math.abs(e.getY() - startY) * 1.4f) {
                  a.haptic();
                  int count = a.photo.available() ? choices.length : choices.length - 1;
                  select((selected + (dx < 0 ? 1 : -1) + count) % count);
                } else v.performClick();
              }
            }
            return true;
          }
        });
    col.addView(landscape, new LinearLayout.LayoutParams(-1, 0, 1));

    LinearLayout card = d.column();
    d.frost(card, 27, false);
    card.setPadding(d.dp(9), d.dp(13), d.dp(9), d.dp(13));
    LinearLayout strip = null;
    for (int i = 0; i < choices.length; i++) {
      if(i%4==0){
        strip=d.row();
        strip.setGravity(Gravity.TOP);
        card.addView(strip);
      }
      final int index = i;
      LinearLayout item = d.column();
      choices[i] = item;
      item.setGravity(Gravity.CENTER_HORIZONTAL);
      item.setPadding(d.dp(5), 0, d.dp(5), 0);
      FrameLayout outline = new FrameLayout(a);
      d.pad(outline, 4);
      FrameLayout thumbnail = new FrameLayout(a);
      thumbnail.setBackground(d.shape(d.bg, 13));
      thumbnail.setClipToOutline(true);
      View photo;
      if (i == PhotoWallpaper.INDEX && !a.photo.available()) {
        thumbnail.setBackground(d.shape(0x30ffffff, 13));
        photo = d.icon("plus", Design.IVORY);
        photo.setLayoutParams(new FrameLayout.LayoutParams(d.dp(26), d.dp(26), Gravity.CENTER));
      } else {
        photo = new View(a);
        photo.setBackground(d.art(i, true));
      }
      thumbnail.addView(photo);
      if(i<3)thumbnail.addView(new PlanetPreview(a,i,true,.5f));
      outline.addView(thumbnail, new FrameLayout.LayoutParams(-1, -1));
      item.addView(outline, d.sized(-1, compact ? 47 : 70));
      String name = Backdrop.name(a, i);
      TextView label = d.text(name, 12, Design.IVORY);
      label.setGravity(Gravity.CENTER);
      label.setPadding(0, d.dp(7), 0, 0);
      label.setMaxLines(1);
      label.setAutoSizeTextTypeUniformWithConfiguration(
          8, 12, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
      label.setHeight(d.dp(28));
      label.setEllipsize(android.text.TextUtils.TruncateAt.END);
      item.addView(label, d.sized(-1, -2));
      d.tappable(item, name, () -> select(index));
      strip.addView(item, d.flex());
    }
    col.addView(card);
    col.addView(d.space(compact ? 8 : 14));
    apply =
        d.primary(
            a.t("Применить", "Apply"),
            () -> {
              if (!a.photo.apply(selected)) {
                a.toast(a.t("Не удалось сохранить фото", "Could not save the photo"));
                return;
              }
              a.store.set("wallpaper", Backdrop.KEYS[selected]);
              a.back();
            });
    if (a.photoLoading) {
      apply.setEnabled(false);
      apply.setText(a.t("Загрузка фото…", "Opening photo…"));
      apply.setAlpha(.82f);
      changePhoto.setEnabled(false);
    }
    apply.setTextSize(16);
    apply.setMinHeight(d.dp(compact ? 48 : 54));
    apply.setTextColor(0xff101724);
    apply.setBackground(d.ripple(Design.IVORY, 20));
    col.addView(apply);
    update();
    ScrollView scroll = a.scroll(col);
    scroll.setFillViewport(true);
    return scroll;
  }

  private void select(int index) {
    if (a.photoLoading) return;
    if (index == PhotoWallpaper.INDEX && !a.photo.available()) {
      a.pickPhoto();
      return;
    }
    if (selected == index) return;
    selected = index;
    a.scene(index);
    preview.setScene(index);
    update();
  }

  private void update() {

    d.frost(close, 25, false);
    changePhoto.setVisibility(selected == PhotoWallpaper.INDEX ? View.VISIBLE : View.INVISIBLE);
    d.frost(changePhoto, 25, false);
    changePhoto.setColorFilter(Design.IVORY);
    close.setColorFilter(Design.IVORY);
    title.setTextColor(Design.IVORY);
    apply.setBackground(d.ripple(Backdrop.light(selected),20));
    for (int i = 0; i < choices.length; i++) {
      LinearLayout item = choices[i];
      boolean chosen = i == selected;
      GradientDrawable outline = d.shape(0, 17);
      if (chosen) outline.setStroke(d.dp(2), Design.IVORY);
      item.getChildAt(0).setBackground(outline);
      d.weight((TextView) item.getChildAt(1), chosen ? 670 : 440);
      item.setSelected(chosen);
      item.setAlpha(chosen ? 1 : .8f);
    }
  }
}
