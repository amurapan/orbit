package app.tiho.launcher;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Small original line icons, drawn on a common 24-unit grid. */
final class Glyph extends Drawable {
  private static final float STROKE = 1.55f;
  private final String kind;
  private final Path path = new Path();
  private final Matrix grid = new Matrix();
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

  Glyph(String kind, int color) {
    this.kind = kind;
    p.setColor(color);
    p.setStrokeWidth(STROKE);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
    p.setStyle(Paint.Style.STROKE);
  }

  @Override
  protected void onBoundsChange(Rect bounds) {
    grid.setScale(bounds.width() / 24f, bounds.height() / 24f);
  }

  @Override
  public void draw(Canvas c) {
    if (getBounds().isEmpty()) return;
    int save = c.save();
    c.translate(getBounds().left, getBounds().top);
    c.save();
    c.concat(grid);
    path.rewind();
    switch (kind) {
      case "grid" -> {
        p.setStyle(Paint.Style.FILL);
        for (int i = 5; i < 21; i += 7)
          for (int j = 5; j < 21; j += 7) c.drawCircle(i, j, 1.65f, p);
        p.setStyle(Paint.Style.STROKE);
      }
      case "list" -> {
        for (int j = 6; j < 20; j += 6) {
          c.drawLine(4, j, 5, j, p);
          c.drawLine(9, j, 20, j, p);
        }
      }
      case "tiles" -> {
        c.drawRoundRect(3, 3, 10, 14, 2.3f, 2.3f, p);
        c.drawRoundRect(14, 3, 21, 10, 2.3f, 2.3f, p);
        c.drawRoundRect(14, 14, 21, 21, 2.3f, 2.3f, p);
        c.drawLine(3.5f, 18.5f, 9.5f, 18.5f, p);
      }
      case "landscape" -> {
        c.drawRoundRect(2.5f, 3.5f, 21.5f, 20.5f, 4, 4, p);
        c.drawCircle(15.8f, 8.5f, 1.75f, p);
        path.moveTo(3, 16);
        path.lineTo(8, 10.8f);
        path.lineTo(14, 17);
        path.lineTo(17.5f, 13.5f);
        path.lineTo(21, 17);
      }
      case "horizon" -> {
        c.drawArc(5, 7, 19, 21, 180, 180, false, p);
        c.drawLine(2, 14, 22, 14, p);
        c.drawLine(5, 18, 19, 18, p);
        c.drawLine(9, 21, 15, 21, p);
        c.drawLine(12, 2, 12, 4, p);
        c.drawLine(3, 5, 4.5f, 6.5f, p);
        c.drawLine(21, 5, 19.5f, 6.5f, p);
      }
      case "info" -> {
        c.drawCircle(12, 12, 9, p);
        c.drawLine(12, 11, 12, 16.5f, p);
        c.drawPoint(12, 7.25f, p);
      }
      case "minus" -> c.drawLine(6, 12, 18, 12, p);
      case "star" -> {
        for (int i = 0; i < 10; i++) {
          double angle = i * Math.PI / 5 - Math.PI / 2;
          float r = i % 2 == 0 ? 9.6f : 4.9f;
          float x = 12 + r * (float) Math.cos(angle), y = 12 + r * (float) Math.sin(angle);
          if (i == 0) path.moveTo(x, y);
          else path.lineTo(x, y);
        }
        path.close();
      }
      case "eye" -> {
        path.moveTo(2, 12);
        path.quadTo(12, -2, 22, 12);
        path.quadTo(12, 26, 2, 12);
        c.drawCircle(12, 12, 3, p);
      }
      case "trash" -> {
        c.drawLine(4, 6, 20, 6, p);
        c.drawLine(9, 3, 15, 3, p);
        path.moveTo(6, 6);
        path.lineTo(7, 20);
        path.lineTo(17, 20);
        path.lineTo(18, 6);
        c.drawLine(10, 10, 10, 16, p);
        c.drawLine(14, 10, 14, 16, p);
      }
      case "arrow" -> {
        path.moveTo(13, 5);
        path.lineTo(20, 12);
        path.lineTo(13, 19);
        c.drawLine(4, 12, 20, 12, p);
      }
      case "phone" -> {
        path.moveTo(4, 3.5f);
        path.quadTo(2, 5, 4, 11);
        path.cubicTo(5, 15, 11, 21, 18, 21);
        path.quadTo(21, 21, 21, 17);
        path.lineTo(16, 14);
        path.lineTo(13, 16);
        path.quadTo(9, 14, 8, 11);
        path.lineTo(10, 8);
        path.lineTo(7, 3);
        path.close();
      }
      case "message" -> {
        path.moveTo(5, 17);
        path.cubicTo(0, 10, 5, 3.8f, 12, 3.8f);
        path.cubicTo(24, 3.8f, 24, 19.5f, 12, 19.5f);
        path.quadTo(10, 19.5f, 8.5f, 18.8f);
        path.lineTo(4, 20.4f);
        path.close();
        c.drawLine(8, 10, 16, 10, p);
        c.drawLine(8, 13.5f, 13.5f, 13.5f, p);
      }
      case "camera" -> {
        path.moveTo(5, 7);
        path.lineTo(8, 7);
        path.lineTo(9.5f, 4.5f);
        path.lineTo(14.5f, 4.5f);
        path.lineTo(16, 7);
        path.lineTo(19, 7);
        path.quadTo(21.5f, 7, 21.5f, 9.5f);
        path.lineTo(21.5f, 17.5f);
        path.quadTo(21.5f, 20, 19, 20);
        path.lineTo(5, 20);
        path.quadTo(2.5f, 20, 2.5f, 17.5f);
        path.lineTo(2.5f, 9.5f);
        path.quadTo(2.5f, 7, 5, 7);
        c.drawCircle(12, 13, 3.75f, p);
      }
      case "compass" -> {
        c.drawCircle(12, 12, 9.3f, p);
        path.moveTo(16.9f, 7.1f);
        path.lineTo(13.9f, 13.9f);
        path.lineTo(7.1f, 16.9f);
        path.lineTo(10.1f, 10.1f);
        path.close();
      }
      case "calendar" -> {
        c.drawRoundRect(3, 5, 21, 21, 4, 4, p);
        c.drawLine(3, 10, 21, 10, p);
        c.drawLine(8, 3, 8, 7, p);
        c.drawLine(16, 3, 16, 7, p);
        c.drawPoint(8, 15, p);
        c.drawPoint(12, 15, p);
        c.drawPoint(16, 15, p);
      }
      case "contact" -> {
        c.drawCircle(12, 8, 4.2f, p);
        path.moveTo(4, 20.5f);
        path.cubicTo(4, 12.5f, 20, 12.5f, 20, 20.5f);
      }
      case "mail" -> {
        c.drawRoundRect(2.5f, 5, 21.5f, 19, 3, 3, p);
        path.moveTo(3, 7);
        path.lineTo(12, 13);
        path.lineTo(21, 7);
      }
      case "pin" -> {
        path.moveTo(12, 21);
        path.cubicTo(-12, -3, 36, -3, 12, 21);
        c.drawCircle(12, 9.5f, 2.5f, p);
      }
      case "sliders" -> {
        c.drawLine(3, 7, 8, 7, p);
        c.drawLine(13, 7, 21, 7, p);
        c.drawCircle(10.5f, 7, 2.5f, p);
        c.drawLine(3, 17, 12, 17, p);
        c.drawLine(17, 17, 21, 17, p);
        c.drawCircle(14.5f, 17, 2.5f, p);
      }

      case "search" -> {
        c.drawCircle(10.5f, 10.5f, 6.2f, p);
        c.drawLine(15.1f, 15.1f, 20, 20, p);
      }
      case "home" -> {
        path.moveTo(3, 10.5f);
        path.lineTo(12, 3);
        path.lineTo(21, 10.5f);
        path.moveTo(5, 9);
        path.lineTo(5, 20);
        path.lineTo(10, 20);
        path.lineTo(10, 14);
        path.lineTo(14, 14);
        path.lineTo(14, 20);
        path.lineTo(19, 20);
        path.lineTo(19, 9);
      }
      case "widgets" -> {
        c.drawRoundRect(3, 3, 10, 10, 2, 2, p);
        c.drawRoundRect(14, 3, 21, 10, 2, 2, p);
        c.drawRoundRect(3, 14, 10, 21, 2, 2, p);
        c.drawRoundRect(14, 14, 21, 21, 2, 2, p);
      }
      case "settings" -> {
        c.drawCircle(12, 12, 6.6f, p);
        c.drawCircle(12, 12, 2.4f, p);
        for (int i = 0; i < 8; i++) {
          c.save();
          c.rotate(i * 45, 12, 12);
          c.drawLine(12, 2.5f, 12, 4.2f, p);
          c.restore();
        }
      }
      case "plus" -> {
        c.drawLine(5, 12, 19, 12, p);
        c.drawLine(12, 5, 12, 19, p);
      }
      case "close" -> {
        c.drawLine(6, 6, 18, 18, p);
        c.drawLine(18, 6, 6, 18, p);
      }
      case "check" -> {
        path.moveTo(5, 12);
        path.lineTo(10, 17);
        path.lineTo(19, 7);
      }
      case "chevron" -> {
        path.moveTo(9, 5);
        path.lineTo(16, 12);
        path.lineTo(9, 19);
      }
      case "back" -> {
        path.moveTo(15, 5);
        path.lineTo(8, 12);
        path.lineTo(15, 19);
      }
      case "edit" -> {
        path.moveTo(5, 15);
        path.lineTo(16, 4);
        path.lineTo(20, 8);
        path.lineTo(9, 19);
        path.lineTo(4, 20);
        path.close();
        c.drawLine(14, 6, 18, 10, p);
      }
      case "more" -> {
        p.setStyle(Paint.Style.FILL);
        for (int x = 5; x <= 19; x += 7) c.drawCircle(x, 12, 1.5f, p);
        p.setStyle(Paint.Style.STROKE);
      }
      case "up" -> {
        path.moveTo(6, 14);
        path.lineTo(12, 8);
        path.lineTo(18, 14);
      }
      case "down" -> {
        path.moveTo(6, 10);
        path.lineTo(12, 16);
        path.lineTo(18, 10);
      }
      case "moon" -> {
        path.moveTo(17, 4);
        path.cubicTo(8, 0, 1, 11, 7, 18);
        path.cubicTo(12, 24, 22, 18, 21, 12);
        path.cubicTo(12, 17, 9, 7, 17, 4);
      }
      case "sparkle" -> {
        path.moveTo(12, 3);
        path.quadTo(11, 11, 3, 12);
        path.quadTo(11, 13, 12, 21);
        path.quadTo(13, 13, 21, 12);
        path.quadTo(13, 11, 12, 3);
      }
      case "clock" -> {
        c.drawCircle(12, 12, 8.5f, p);
        c.drawLine(12, 6, 12, 12, p);
        c.drawLine(12, 12, 16, 14, p);
      }
      default -> c.drawRoundRect(4, 4, 20, 20, 5, 5, p);
    }
    c.restore();
    // Draw paths at their final resolution. Android 8 can cache small paths
    // before scaling, blurring their outlines compared to primitive shapes.
    if (!path.isEmpty()) {
      path.transform(grid);
      p.setStrokeWidth(STROKE * Math.min(getBounds().width(), getBounds().height()) / 24f);
      c.drawPath(path, p);
      p.setStrokeWidth(STROKE);
    }
    c.restoreToCount(save);
  }

  public void setAlpha(int alpha) {
    p.setAlpha(alpha);
    invalidateSelf();
  }

  public void setColorFilter(ColorFilter filter) {
    p.setColorFilter(filter);
    invalidateSelf();
  }

  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
