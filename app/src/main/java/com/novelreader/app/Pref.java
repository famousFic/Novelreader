package com.novelreader.app;

import android.content.Context;
import android.content.SharedPreferences;

/** 记住上次打开的文件路径 */
public class Pref {
    private static final String N = "novel_cfg";

    static void set(Context c, String k, String v) {
        SharedPreferences p = c.getSharedPreferences(N, Context.MODE_PRIVATE);
        p.edit().putString(k, v).apply();
    }

    static String get(Context c, String k, String def) {
        return c.getSharedPreferences(N, Context.MODE_PRIVATE).getString(k, def);
    }
}
