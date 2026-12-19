package com.novelreader.app;
import java.io.File;
import android.os.Environment;
// 如果用了 Context：
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

/** 把系统文件选择器返回的 content:// 转成真实文件路径 */
public class UriUtil {

    public static String getPath(Context c, Uri uri) {
        if (uri == null) return null;
        if ("file".equalsIgnoreCase(uri.getScheme())) return uri.getPath();
        if (isDocumentUri(c, uri)) {
            String id = DocumentsContract.getDocumentId(uri);
            if (id != null && id.contains(":")) {
                String[] parts = id.split(":");
                if (parts.length == 2) {
                    String type = parts[0];
                    if ("primary".equalsIgnoreCase(type)) {
                        return android.os.Environment.getExternalStorageDirectory() + "/" + parts[1];
                    }
                    File[] ext = c.getExternalFilesDirs(null);
                    if (ext != null) {
                        for (File f : ext) {
                            if (f != null && f.getAbsolutePath().contains("/" + type + "/")) {
                                String base = f.getAbsolutePath().split("/Android/")[0];
                                return base + "/" + parts[1];
                            }
                        }
                    }
                }
            }
        }
        String[] proj = {android.provider.MediaStore.MediaColumns.DATA};
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(uri, proj, null, null, null);
            if (cur != null && cur.moveToFirst()) {
                int i = cur.getColumnIndex(android.provider.MediaStore.MediaColumns.DATA);
                if (i >= 0) return cur.getString(i);
            }
        } catch (Exception ignored) {
        } finally {
            if (cur != null) cur.close();
        }
        return uri.getPath();
    }

    private static boolean isDocumentUri(Context c, Uri uri) {
        try {
            return DocumentsContract.isDocumentUri(c, uri);
        } catch (Throwable t) {
            return false;
        }
    }
}