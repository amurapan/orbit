package app.tiho.launcher;

import android.graphics.*;
import android.graphics.drawable.*;

/** Keeps the provider's adaptive layers, using the launcher's rounded-square mask. */
final class RoundedAppIcon extends Drawable implements Drawable.Callback {
  private final AdaptiveIconDrawable source;
  private final Drawable background, foreground;
  private final Path mask = new Path();
  private final float rounding;

  RoundedAppIcon(AdaptiveIconDrawable source) {
    this(source, .26f);
  }

  RoundedAppIcon(AdaptiveIconDrawable source, float rounding) {
    this.rounding = rounding;
    this.source = source;
    background = source.getBackground();
    foreground = source.getForeground();
    if (background != null) background.setCallback(this);
    if (foreground != null) foreground.setCallback(this);
  }

  @Override
  protected void onBoundsChange(Rect bounds) {
    mask.reset();
    float radius = Math.min(bounds.width(), bounds.height()) * rounding;
    mask.addRoundRect(new RectF(bounds), radius, radius, Path.Direction.CW);
    int dx = Math.round(bounds.width() * AdaptiveIconDrawable.getExtraInsetFraction());
    int dy = Math.round(bounds.height() * AdaptiveIconDrawable.getExtraInsetFraction());
    for (Drawable layer : new Drawable[] {background, foreground})
      if (layer != null)
        layer.setBounds(bounds.left - dx, bounds.top - dy, bounds.right + dx, bounds.bottom + dy);
  }

  @Override
  public void draw(Canvas canvas) {
    int save = canvas.save();
    canvas.clipPath(mask);
    if (background != null) background.draw(canvas);
    if (foreground != null) foreground.draw(canvas);
    canvas.restoreToCount(save);
  }

  @Override
  public int getIntrinsicWidth() {
    return source.getIntrinsicWidth();
  }

  @Override
  public int getIntrinsicHeight() {
    return source.getIntrinsicHeight();
  }

  @Override
  public void setAlpha(int alpha) {
    if (background != null) background.setAlpha(alpha);
    if (foreground != null) foreground.setAlpha(alpha);
    invalidateSelf();
  }

  @Override
  public void setColorFilter(ColorFilter filter) {
    if (background != null) background.setColorFilter(filter);
    if (foreground != null) foreground.setColorFilter(filter);
    invalidateSelf();
  }

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }

  @Override
  public void invalidateDrawable(Drawable who) {
    invalidateSelf();
  }

  @Override
  public void scheduleDrawable(Drawable who, Runnable what, long when) {
    scheduleSelf(what, when);
  }

  @Override
  public void unscheduleDrawable(Drawable who, Runnable what) {
    unscheduleSelf(what);
  }
}
