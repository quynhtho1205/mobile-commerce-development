package vn.edu.uel.fridgemate.scan;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

/** Tạo chỗ lưu ảnh chụp và đọc ảnh với kích thước vừa phải. */
public final class Photos {
    private static final int MAX_SIDE = 1600;

    private Photos() { }

    public static Uri newPhoto(Context c) throws IOException {
        File dir = new File(c.getCacheDir(), "photos");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Không tạo được thư mục ảnh");
        return FileProvider.getUriForFile(c, c.getPackageName() + ".files", File.createTempFile("photo", ".jpg", dir));
    }

    /** Xóa ảnh đã chụp để không giữ hình trong nhà người dùng lâu hơn cần thiết. */
    public static void clear(Context c) {
        File[] files = new File(c.getCacheDir(), "photos").listFiles();
        if (files != null) for (File f : files) f.delete();
    }

    /** Đọc ảnh đã thu nhỏ và xoay đúng chiều. Không gọi ở luồng giao diện. */
    public static Bitmap load(Context c, Uri uri) throws IOException {
        BitmapFactory.Options size = new BitmapFactory.Options();
        size.inJustDecodeBounds = true;
        try (InputStream in = open(c, uri)) {
            BitmapFactory.decodeStream(in, null, size);
        }
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 1;
        while (Math.max(size.outWidth, size.outHeight) / (o.inSampleSize * 2) >= MAX_SIDE) o.inSampleSize *= 2;
        Bitmap b;
        try (InputStream in = open(c, uri)) {
            b = BitmapFactory.decodeStream(in, null, o);
        }
        if (b == null) throw new IOException("Không đọc được ảnh");
        int degrees;
        try (InputStream in = open(c, uri)) {
            degrees = new ExifInterface(in).getRotationDegrees();
        }
        float scale = Math.min(1f, (float) MAX_SIDE / Math.max(b.getWidth(), b.getHeight()));
        if (degrees == 0 && scale == 1f) return b;
        Matrix m = new Matrix();
        m.postScale(scale, scale);
        m.postRotate(degrees);
        return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
    }

    private static InputStream open(Context c, Uri uri) throws IOException {
        try {
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) throw new IOException("Không mở được ảnh");
            return in;
        } catch (SecurityException e) {
            throw new IOException(e);
        }
    }
}
