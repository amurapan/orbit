package app.tiho.launcher;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import androidx.exifinterface.media.ExifInterface;
import java.io.*;

/** The image provider is read only while importing. Only a bounded local JPEG is retained. */
final class PhotoWallpaper {
  static final int INDEX = 7;
  static final int REQUEST = 432;
  private static final int LONG_EDGE = 2400;
  private static final int MAX_PIXELS = 2_800_000;
  private static Bitmap active;

  private static File committed(Context context) {
    return new File(context.getFilesDir(), "home.jpg");
  }

  private final Context context;
  private File pending;
  private Bitmap draft;

  PhotoWallpaper(Context context, String staged) {
    this.context = context.getApplicationContext();
    if (staged != null && staged.matches("tiho-preview-[0-9]+[.]jpg")) {
      pending = new File(this.context.getCacheDir(), staged);
    }
  }

  boolean available() {
    return pending != null && pending.isFile() || committed(context).isFile();
  }

  String staged() {
    return pending != null ? pending.getName() : null;
  }

  Bitmap image() {
    if (pending != null) {
      if (draft == null) draft = BitmapFactory.decodeFile(pending.getPath());
      if (draft != null) return draft;
      cancel();
    }
    if (active == null && committed(context).isFile())
      active = BitmapFactory.decodeFile(committed(context).getPath());
    return active;
  }

  static final class Preview {
    final File file;
    final Bitmap bitmap;

    Preview(File file, Bitmap bitmap) {
      this.file = file;
      this.bitmap = bitmap;
    }

    void discard() {
      file.delete();
      bitmap.recycle();
    }
  }

  void preview(Preview result) {
    cancel();
    pending = result.file;
    draft = result.bitmap;
  }

  void cancel() {
    if (pending != null) pending.delete();
    pending = null;
    draft = null;
  }

  boolean apply(int index) {
    if (index == INDEX) {
      if (image() == null) return false;
      if (pending != null) {
        if (!pending.renameTo(committed(context))) return false;
        active = draft;
        pending = null;
      }
    } else {
      active = null;
      committed(context).delete();
    }
    cancel();
    return true;
  }

  /** Called from the file worker. Reject very large inputs before bitmap allocation. */
  Preview read(Uri uri) throws IOException {
    if (!ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()))
      throw new IOException("Expected a content URI");
    File input = File.createTempFile("tiho-input-", ".tmp", context.getCacheDir());
    try {
      try (InputStream in = context.getContentResolver().openInputStream(uri);
          FileOutputStream out = new FileOutputStream(input)) {
        if (in == null) throw new IOException("Image unavailable");
        int n, total = 0;
        byte[] bytes = new byte[32768];
        while ((n = in.read(bytes)) != -1) {
          total += n;
          if (total > 48 * 1024 * 1024) throw new IOException("Oversized file");
          out.write(bytes, 0, n);
        }
      }
      Bitmap bitmap = decode(input);
      File result = File.createTempFile("tiho-preview-", ".jpg", context.getCacheDir());
      try (FileOutputStream stream = new FileOutputStream(result)) {
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 94, stream))
          throw new IOException("Cannot save preview");
      } catch (IOException | RuntimeException e) {
        result.delete();
        throw e;
      } finally {
        bitmap.recycle();
      }
      Bitmap decoded = BitmapFactory.decodeFile(result.getPath());
      if (decoded == null) {
        result.delete();
        throw new IOException("Unreadable preview");
      }
      return new Preview(result, decoded);
    } finally {
      input.delete();
    }
  }

  static Bitmap decode(File input) throws IOException {
    BitmapFactory.Options opts = new BitmapFactory.Options();
    opts.inJustDecodeBounds = true;
    BitmapFactory.decodeFile(input.getPath(), opts);
    if (opts.outWidth <= 0 || opts.outHeight <= 0) throw new IOException("Unsupported format");
    int sample = 1;
    while ((opts.outWidth / (long) sample) * (opts.outHeight / sample) > 4_500_000L
        || Math.max(opts.outWidth, opts.outHeight) / sample > 3600) sample *= 2;
    opts.inSampleSize = sample;
    opts.inJustDecodeBounds = false;
    Bitmap original = BitmapFactory.decodeFile(input.getPath(), opts);
    if (original == null) throw new IOException("Cannot read image");
    int w = original.getWidth(), h = original.getHeight();
    float scale =
        Math.min(
            1,
            Math.min(
                LONG_EDGE / (float) Math.max(w, h),
                (float) Math.sqrt(MAX_PIXELS / (double) (w * h))));
    int orientation = ExifInterface.ORIENTATION_NORMAL;
    try {
      orientation =
          new ExifInterface(input.getPath())
              .getAttributeInt(ExifInterface.TAG_ORIENTATION, orientation);
    } catch (IOException ignored) {
    }
    Matrix transform = new Matrix();
    transform.setScale(scale, scale);
    switch (orientation) {
      case ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.postScale(-1, 1);
      case ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.postScale(1, -1);
      case ExifInterface.ORIENTATION_ROTATE_90 -> transform.postRotate(90);
      case ExifInterface.ORIENTATION_ROTATE_180 -> transform.postRotate(180);
      case ExifInterface.ORIENTATION_ROTATE_270 -> transform.postRotate(270);
      case ExifInterface.ORIENTATION_TRANSPOSE -> {
        transform.postRotate(90);
        transform.postScale(-1, 1);
      }
      case ExifInterface.ORIENTATION_TRANSVERSE -> {
        transform.postRotate(90);
        transform.postScale(1, -1);
      }
    }
    Bitmap bitmap = Bitmap.createBitmap(original, 0, 0, w, h, transform, true);
    if (bitmap != original) original.recycle();
    return bitmap;
  }
}
