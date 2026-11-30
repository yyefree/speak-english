package com.talkid.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * 只读的 apk 分发 Provider：把缓存目录里的更新包以 content:// 交给系统安装器。
 * 不用 AndroidX 的 FileProvider，项目本来就没有 androidx 依赖。
 */
public class ApkProvider extends ContentProvider {

    public static final String AUTHORITY = "com.talkid.app.fileprovider";
    private static final String NAME = "speak-english.apk";

    @Override public boolean onCreate() { return true; }

    private File target(Uri uri) throws FileNotFoundException {
        String last = uri.getLastPathSegment();
        if (last == null || !last.equals(NAME)) throw new FileNotFoundException("未知文件：" + last);
        File dir = new File(getContext().getCacheDir(), "update");
        File f = new File(dir, NAME);
        if (!f.exists()) throw new FileNotFoundException("更新包不存在");
        return f;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("只读");
        return ParcelFileDescriptor.open(target(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
                                  String[] selectionArgs, String sortOrder) {
        File f;
        try { f = target(uri); } catch (FileNotFoundException e) { return null; }
        String[] cols = projection != null ? projection
                : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor c = new MatrixCursor(cols);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = NAME;
            else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
            else row[i] = null;
        }
        c.addRow(row);
        return c;
    }

    @Override public String getType(Uri uri) { return "application/vnd.android.package-archive"; }

    @Override public Uri insert(Uri uri, ContentValues v) { throw new UnsupportedOperationException("只读"); }
    @Override public int delete(Uri uri, String s, String[] a) { throw new UnsupportedOperationException("只读"); }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException("只读"); }
}
