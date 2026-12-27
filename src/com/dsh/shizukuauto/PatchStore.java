package com.dsh.shizukuauto;

import android.content.Context;
import android.util.Log;
import org.json.JSONObject;
import java.io.*;

/** 小更新补丁：files/patch.json 中的 overrides 按原文覆盖界面文案，不重装 APK。 */
final class PatchStore {
    private static final String TAG = "ShizukuAutoPatch";
    private static JSONObject overrides;
    private static boolean loaded;

    private PatchStore() {}

    static synchronized String get(Context ctx, String key, String fallback) {
        if (!loaded) {
            loaded = true;
            File f = new File(ctx.getFilesDir(), "patch.json");
            if (f.isFile()) {
                try {
                    overrides = new JSONObject(read(f)).optJSONObject("overrides");
                } catch (Exception e) {
                    Log.w(TAG, "patch read failed", e);
                }
            }
        }
        if (overrides == null) return fallback;
        String v = overrides.optString(key, null);
        return v == null || v.isEmpty() ? fallback : v;
    }

    static synchronized int appliedVersion(Context ctx) {
        return ctx.getSharedPreferences("shizukuauto", Context.MODE_PRIVATE)
                .getInt("patch_version", 0);
    }

    static synchronized void save(Context ctx, File patchFile, int version) throws Exception {
        String text = read(patchFile);
        JSONObject root = new JSONObject(text);
        if (!(root.opt("overrides") instanceof JSONObject)) throw new Exception("补丁缺少 overrides");
        File dest = new File(ctx.getFilesDir(), "patch.json");
        File tmp = new File(ctx.getFilesDir(), "patch.json.tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(text.getBytes("UTF-8"));
        }
        if (dest.exists() && !dest.delete()) { tmp.delete(); throw new Exception("无法替换旧补丁"); }
        if (!tmp.renameTo(dest)) { tmp.delete(); throw new Exception("无法保存补丁"); }
        overrides = root.optJSONObject("overrides");
        loaded = true;
        ctx.getSharedPreferences("shizukuauto", Context.MODE_PRIVATE)
                .edit().putInt("patch_version", version).apply();
        Log.i(TAG, "patch saved, version=" + version);
    }

    static synchronized void clear(Context ctx) {
        new File(ctx.getFilesDir(), "patch.json").delete();
        overrides = null;
        loaded = true;
        ctx.getSharedPreferences("shizukuauto", Context.MODE_PRIVATE)
                .edit().remove("patch_version").apply();
    }

    private static String read(File f) throws Exception {
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) >= 0) {
                out.write(buf, 0, n);
                if (out.size() > 512 * 1024) throw new Exception("补丁过大");
            }
            return new String(out.toByteArray(), "UTF-8");
        }
    }
}
