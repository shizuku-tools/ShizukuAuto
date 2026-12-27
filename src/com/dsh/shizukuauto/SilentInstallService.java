package com.dsh.shizukuauto;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Binder;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 跨应用静默安装服务。
 *
 * 其他 App 绑定 {@link #ACTION_BIND}，拿到 {@link IInstallService} 后：
 *   - install(apkPath, replace, requester)   传本 App 可读的文件路径
 *   - installFd(fd, replace, requester)      传 ParcelFileDescriptor（推荐）
 *   - uninstall(packageName, requester)
 * 实际安装走本机 127.0.0.1:5555 的 ADB（libadbexec.so + 内置已授权 adbkey）。
 *
 * 默认关闭；只有白名单里的包，或用户切到“全部允许”后才放行。
 */
public class SilentInstallService extends Service {
    private static final String TAG = "ShizukuAutoSilent";

    public static final String ACTION_BIND = "com.dsh.shizukuauto.action.SILENT_INSTALL";
    public static final String PERMISSION = "com.dsh.shizukuauto.permission.SILENT_INSTALL";

    public static final int OK = 0;
    public static final int FAILED = 1;
    public static final int NOT_READY = 2;
    public static final int DENIED = 3;
    public static final int BAD_REQUEST = 4;

    public static final int MODE_OFF = 0;
    public static final int MODE_WHITELIST = 1;
    public static final int MODE_ALL = 2;

    private static final String PREFS = "shizukuauto";
    private static final String K_MODE = "silent_mode";
    private static final String K_ALLOW = "silent_allow";
    private static final String K_PENDING = "silent_pending";
    private static final String K_LAST = "silent_last";

    private final IInstallService.Stub binder = new IInstallService.Stub() {
        @Override public int install(String apkPath, boolean replace, String requester) {
            int gate = checkCaller();
            if (gate != OK) return gate;
            if (apkPath == null || apkPath.trim().isEmpty()) {
                return record(SilentInstallService.this, BAD_REQUEST, "apkPath 为空");
            }
            File f = new File(apkPath);
            if (!f.isFile() || !f.canRead()) {
                return record(SilentInstallService.this, BAD_REQUEST, "APK 不可读：" + apkPath);
            }
            if (!looksLikeApk(f)) {
                return record(SilentInstallService.this, BAD_REQUEST, "不是 APK 文件：" + apkPath);
            }
            return doInstall(f, replace, false);
        }

        @Override public int installFd(ParcelFileDescriptor apk, boolean replace, String requester) {
            int gate = checkCaller();
            if (gate != OK) return gate;
            if (apk == null) return record(SilentInstallService.this, BAD_REQUEST, "fd 为空");
            File dest = null;
            try {
                File dir = new File(getCacheDir(), "silent");
                if (!dir.exists() && !dir.mkdirs()) {
                    return record(SilentInstallService.this, FAILED, "无法创建缓存目录");
                }
                dest = new File(dir, "install_" + System.currentTimeMillis() + ".apk");
                InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(apk);
                OutputStream out = new FileOutputStream(dest);
                try {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
                    out.flush();
                } finally {
                    try { out.close(); } catch (Exception ignored) { }
                    try { in.close(); } catch (Exception ignored) { }
                }
                if (!looksLikeApk(dest)) {
                    return record(SilentInstallService.this, BAD_REQUEST, "fd 内容不是 APK");
                }
                return doInstall(dest, replace, true);
            } catch (Exception e) {
                Log.e(TAG, "installFd failed", e);
                return record(SilentInstallService.this, FAILED, "读取 fd 失败：" + e.getMessage());
            } finally {
                if (dest != null) {
                    try { dest.delete(); } catch (Exception ignored) { }
                }
            }
        }

        @Override public int uninstall(String packageName, String requester) {
            int gate = checkCaller();
            if (gate != OK) return gate;
            if (packageName == null || !packageName.matches("[A-Za-z0-9_.]+")) {
                return record(SilentInstallService.this, BAD_REQUEST, "包名不合法");
            }
            try {
                if (!AutoStarter.portOpen(5555)) {
                    return record(SilentInstallService.this, NOT_READY, "5555 未开启：请先在 Shizuku 激活 App 里激活");
                }
                AutoStarter.ensureAdbKey(SilentInstallService.this);
                AutoStarter.runAdb(SilentInstallService.this, 8000, "connect", "127.0.0.1:5555");
                AutoStarter.CmdResult st = AutoStarter.runAdb(SilentInstallService.this, 8000,
                        "-s", "127.0.0.1:5555", "get-state");
                String state = st.output.trim();
                if (!"device".equals(state)) {
                    return record(SilentInstallService.this, NOT_READY, "ADB 状态：" + state);
                }
                AutoStarter.CmdResult r = AutoStarter.runAdb(SilentInstallService.this, 120000,
                        "-s", "127.0.0.1:5555", "uninstall", packageName);
                String out = r.output.trim();
                boolean ok = out.toLowerCase(Locale.US).contains("success");
                Log.i(TAG, "uninstall " + packageName + " -> " + out);
                return record(SilentInstallService.this, ok ? OK : FAILED, out);
            } catch (Exception e) {
                Log.e(TAG, "uninstall failed", e);
                return record(SilentInstallService.this, FAILED, "卸载异常：" + e.getMessage());
            }
        }

        @Override public boolean isReady() {
            return AutoStarter.portOpen(5555);
        }

        @Override public String getVersion() {
            try {
                return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            } catch (Exception e) {
                return "";
            }
        }

        @Override public String getLastResult() {
            return getSharedPreferences(PREFS, MODE_PRIVATE).getString(K_LAST, "");
        }
    };

    @Override public IBinder onBind(Intent intent) {
        return binder;
    }

    // ---------- 调用方校验 ----------

    private int checkCaller() {
        int uid = Binder.getCallingUid();
        if (uid == Process.myUid()) return OK;
        String pkg = callerPackage(uid);
        Log.i(TAG, "caller uid=" + uid + " pkg=" + pkg + " mode=" + getMode(this));
        int mode = getMode(this);
        if (mode == MODE_OFF) {
            recordDenied(pkg, "服务已关闭");
            return record(SilentInstallService.this, DENIED, "对方已关闭跨应用静默安装");
        }
        if (mode == MODE_ALL) {
            Log.i(TAG, "allow(all) " + pkg);
            return OK;
        }
        if (pkg != null && getAllow(this).contains(pkg)) {
            Log.i(TAG, "allow(whitelist) " + pkg);
            return OK;
        }
        recordDenied(pkg, "不在白名单");
        return record(SilentInstallService.this, DENIED, "调用方 " + (pkg == null ? ("uid " + uid) : pkg) + " 不在白名单");
    }

    private String callerPackage(int uid) {
        try {
            String[] pkgs = getPackageManager().getPackagesForUid(uid);
            if (pkgs != null && pkgs.length > 0) return pkgs[0];
        } catch (Exception ignored) {
        }
        return null;
    }

    private void recordDenied(String pkg, String why) {
        if (pkg == null) return;
        addPending(this, pkg);
        Log.i(TAG, "deny " + pkg + ": " + why);
    }

    // ---------- 安装 ----------

    private boolean looksLikeApk(File f) {
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            byte[] h = new byte[4];
            int n = in.read(h);
            return n == 4 && h[0] == 'P' && h[1] == 'K' && h[2] == 3 && h[3] == 4;
        } catch (Exception e) {
            return false;
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) { }
        }
    }

    private int doInstall(File apk, boolean replace, boolean temp) {
        return installApk(this, apk, replace, "self");
    }

    /** 供本应用 UI 与其他调用方共用的安装入口。 */
    static int installApk(Context ctx, File apk, boolean replace, String requester) {
        try {
            if (!AutoStarter.portOpen(5555)) {
                return record(ctx, NOT_READY, "5555 未开启：请先在 Shizuku 激活 App 里激活");
            }
            AutoStarter.ensureAdbKey(ctx);
            AutoStarter.runAdb(ctx, 8000, "connect", "127.0.0.1:5555");
            AutoStarter.CmdResult st = AutoStarter.runAdb(ctx, 8000,
                    "-s", "127.0.0.1:5555", "get-state");
            String state = st.output.trim();
            if (!"device".equals(state)) {
                return record(ctx, NOT_READY, "ADB 状态：" + state + "（可能需要在 USB 调试弹窗允许）");
            }
            String[] args = replace
                    ? new String[]{"-s", "127.0.0.1:5555", "install", "-r", apk.getAbsolutePath()}
                    : new String[]{"-s", "127.0.0.1:5555", "install", apk.getAbsolutePath()};
            AutoStarter.CmdResult r = AutoStarter.runAdb(ctx, 300000, args);
            String out = r.output.trim();
            String lower = out.toLowerCase(Locale.US);
            boolean ok = lower.contains("success") && !lower.contains("failure");
            Log.i(TAG, "install " + apk.getName() + " by " + requester + " -> " + out);
            return record(ctx, ok ? OK : FAILED, out);
        } catch (Exception e) {
            Log.e(TAG, "install failed", e);
            return record(ctx, FAILED, "安装异常：" + e.getMessage());
        }
    }

    static int record(Context ctx, int code, String msg) {
        String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                .format(new Date());
        String line = stamp + "  code=" + code + "  " + (msg == null ? "" : msg);
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_LAST, line).apply();
        return code;
    }

    // ---------- 配置（UI 与服务共用） ----------

    static int getMode(Context ctx) {
        return ctx.getSharedPreferences(PREFS, MODE_PRIVATE).getInt(K_MODE, MODE_OFF);
    }

    static void setMode(Context ctx, int mode) {
        ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(K_MODE, mode).apply();
    }

    static Set<String> getAllow(Context ctx) {
        return parseList(ctx.getSharedPreferences(PREFS, MODE_PRIVATE).getString(K_ALLOW, ""));
    }

    static String getAllowText(Context ctx) {
        Set<String> s = getAllow(ctx);
        StringBuilder sb = new StringBuilder();
        for (String p : s) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(p);
        }
        return sb.toString();
    }

    static void setAllow(Context ctx, String text) {
        Set<String> s = parseList(text);
        StringBuilder sb = new StringBuilder();
        for (String p : s) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(p);
        }
        ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(K_ALLOW, sb.toString()).apply();
    }

    static void addAllow(Context ctx, String pkg) {
        if (pkg == null || pkg.isEmpty()) return;
        Set<String> s = getAllow(ctx);
        s.add(pkg);
        StringBuilder sb = new StringBuilder();
        for (String p : s) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(p);
        }
        ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(K_ALLOW, sb.toString()).apply();
    }

    static Set<String> getPending(Context ctx) {
        return parseList(ctx.getSharedPreferences(PREFS, MODE_PRIVATE).getString(K_PENDING, ""));
    }

    static void addPending(Context ctx, String pkg) {
        if (pkg == null || pkg.isEmpty()) return;
        Set<String> s = getPending(ctx);
        if (s.add(pkg)) {
            StringBuilder sb = new StringBuilder();
            for (String p : s) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(p);
            }
            ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(K_PENDING, sb.toString()).apply();
        }
    }

    static void removePending(Context ctx, String pkg) {
        Set<String> s = getPending(ctx);
        if (s.remove(pkg)) {
            StringBuilder sb = new StringBuilder();
            for (String p : s) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(p);
            }
            ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(K_PENDING, sb.toString()).apply();
        }
    }

    static void clearPending(Context ctx) {
        ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(K_PENDING, "").apply();
    }

    static String getLast(Context ctx) {
        return ctx.getSharedPreferences(PREFS, MODE_PRIVATE).getString(K_LAST, "");
    }

    private static Set<String> parseList(String s) {
        Set<String> out = new HashSet<String>();
        if (s == null) return out;
        String[] parts = s.split("[,\\n\\s]+");
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (p.isEmpty()) continue;
            if (!p.matches("[A-Za-z0-9_.]+")) continue;
            out.add(p);
        }
        return out;
    }
}
