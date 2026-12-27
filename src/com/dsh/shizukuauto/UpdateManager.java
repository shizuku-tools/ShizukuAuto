package com.dsh.shizukuauto;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.util.Log;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

/** 更新清单解析、下载、校验与安装。 */
final class UpdateManager {
    private static final String TAG = "ShizukuAutoUpdate";

    interface Sink { void log(String msg); }
    interface Progress { void onProgress(long done, long total); }

    static final class Manifest {
        int versionCode, patchVersion;
        String versionName = "", apkUrl = "", sha256 = "", notes = "", source = "";
        String patchUrl = "", patchSha256 = "";
        long at;
    }

    /** 内置更新源：留空更新源输入框时默认走这里（主源 + 国内代理备用）。 */
    static final String[] BUILTIN_SOURCES = {
            "https://raw.githubusercontent.com/shizuku-tools/ShizukuAuto/main/update.json",
            "https://ghproxy.net/https://raw.githubusercontent.com/shizuku-tools/ShizukuAuto/main/update.json",
            "https://gh-proxy.com/https://raw.githubusercontent.com/shizuku-tools/ShizukuAuto/main/update.json"
    };

    static String builtinSource() { return BUILTIN_SOURCES[0]; }

    static boolean isBuiltin(String source) {
        if (source == null) return true;
        String s = source.trim();
        if (s.isEmpty()) return true;
        for (String b : BUILTIN_SOURCES) if (b.equals(s)) return true;
        return false;
    }

    /** 只用内置更新源。 */
    static String effectiveSource(Context ctx) {
        return builtinSource();
    }

    private UpdateManager() {}

    private static void log(Sink sink, String msg) {
        Log.i(TAG, msg);
        if (sink != null) sink.log(msg);
    }

    static File defaultManifestFile(Context ctx) {
        File base = ctx.getExternalFilesDir(null);
        return new File(new File(base == null ? ctx.getFilesDir() : base, "updates"), "update.json");
    }

    static String defaultSource(Context ctx) { return defaultManifestFile(ctx).getAbsolutePath(); }

    private static PackageInfo self(Context ctx) throws Exception {
        return ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
    }

    static int currentVersionCode(Context ctx) {
        try { return self(ctx).versionCode; } catch (Exception e) { return -1; }
    }

    static String currentVersionName(Context ctx) {
        try {
            String n = self(ctx).versionName;
            return n == null ? "" : n;
        } catch (Exception e) { return ""; }
    }

    static String displayVersionCode(int code) {
        if (code < 0) return String.valueOf(code);
        StringBuilder sb = new StringBuilder();
        for (char c : String.valueOf(code).toCharArray()) {
            if (sb.length() > 0) sb.append('.');
            sb.append(c);
        }
        return sb.toString();
    }

    static Manifest load(Context ctx, String source) throws Exception {
        String src = source == null ? "" : source.trim();
        if (src.isEmpty()) src = defaultSource(ctx);
        if (src.startsWith("file://")) src = new File(URI.create(src)).getAbsolutePath();
        String json = src.startsWith("http://") || src.startsWith("https://")
                ? httpText(src, 1024 * 1024) : read(new FileInputStream(new File(src)), 1024 * 1024);
        JSONObject o = new JSONObject(json);
        Manifest m = new Manifest();
        m.source = src;
        m.versionCode = o.getInt("versionCode");
        m.versionName = o.optString("versionName", "");
        m.apkUrl = o.optString("apkUrl", "");
        m.sha256 = o.optString("sha256", "");
        m.notes = o.optString("notes", "");
        m.patchUrl = o.optString("patchUrl", "");
        m.patchSha256 = o.optString("patchSha256", "");
        m.patchVersion = o.optInt("patchVersion", 0);
        if (m.apkUrl.isEmpty() && m.patchUrl.isEmpty()) {
            throw new Exception("update.json 缺少 apkUrl 和 patchUrl");
        }
        return m;
    }

    /** 30 秒内重复检查直接用上次结果；自动检查预热后，手动点检查基本秒回。 */
    private static final long CACHE_MS = 30_000L;
    private static volatile String lastGoodUrl;
    private static volatile Manifest lastGood;

    /** 内置源并行拉取，谁先成功用谁；整体最多等 7 秒。 */
    static Manifest loadAny(Context ctx, String source, Sink sink) throws Exception {
        if (!isBuiltin(source)) return load(ctx, source);
        Manifest cache = lastGood;
        if (cache != null && System.currentTimeMillis() - cache.at < CACHE_MS
                && lastGoodUrl != null) {
            log(sink, "使用刚检查过的结果");
            return cache;
        }
        java.util.concurrent.ExecutorService pool =
                java.util.concurrent.Executors.newFixedThreadPool(BUILTIN_SOURCES.length);
        java.util.concurrent.CompletionService<Manifest> done =
                new java.util.concurrent.ExecutorCompletionService<Manifest>(pool);
        final long stamp = System.currentTimeMillis();
        for (final String u : BUILTIN_SOURCES) {
            final String fresh = u + (u.contains("?") ? "&" : "?") + "_=" + stamp;
            done.submit(() -> load(ctx, fresh));
        }
        Exception last = null;
        long deadline = System.currentTimeMillis() + 7000L;
        try {
            for (int i = 0; i < BUILTIN_SOURCES.length; i++) {
                long left = deadline - System.currentTimeMillis();
                if (left <= 0) break;
                java.util.concurrent.Future<Manifest> f =
                        done.poll(left, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (f == null) break;
                try {
                    Manifest m = f.get();
                    lastGoodUrl = m.source;
                    m.at = System.currentTimeMillis();
                    lastGood = m;
                    log(sink, "更新源已连通");
                    return m;
                } catch (java.util.concurrent.ExecutionException e) {
                    last = e.getCause() instanceof Exception
                            ? (Exception) e.getCause() : new Exception(e.getCause());
                }
            }
        } finally {
            pool.shutdownNow();
        }
        throw new Exception("内置更新源连不上，检查网络后重试"
                + (last == null ? "" : "（" + last.getMessage() + "）"));
    }

    private static HttpURLConnection openHttp(String url) throws Exception {
        return openHttp(url, 4000, 6000);
    }

    private static HttpURLConnection openHttp(String url, int connectMs, int readMs)
            throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(connectMs);
        c.setReadTimeout(readMs);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "ShizukuAuto/1.5");
        c.connect();
        return c;
    }

    private static String httpText(String url, int max) throws Exception {
        HttpURLConnection c = openHttp(url);
        try (InputStream in = c.getInputStream()) {
            if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
            return read(in, max);
        } finally { c.disconnect(); }
    }

    private static String read(InputStream in, int max) throws Exception {
        try (InputStream src = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = src.read(buf)) >= 0) {
                out.write(buf, 0, n);
                if (out.size() > max) throw new Exception("文件过大");
            }
            return new String(out.toByteArray(), "UTF-8");
        }
    }

    private static String resolve(Manifest m, String url) throws Exception {
        String u = url.trim();
        if (u.startsWith("http://") || u.startsWith("https://")) return u;
        if (u.startsWith("file://")) return new File(URI.create(u)).getAbsolutePath();
        if (m.source.startsWith("http://") || m.source.startsWith("https://")) {
            return new URL(new URL(m.source), u).toString();
        }
        File f = new File(u);
        if (f.isAbsolute()) return f.getAbsolutePath();
        File parent = new File(m.source).getParentFile();
        return new File(parent == null ? new File(".") : parent, u).getAbsolutePath();
    }

    /** 直连和两个代理互为备选，单个连接被掐断就换下一个。 */
    private static java.util.List<String> downloadCandidates(String location) {
        java.util.ArrayList<String> list = new java.util.ArrayList<>();
        list.add(location);
        String direct = location;
        for (String p : new String[]{"https://ghproxy.net/", "https://gh-proxy.com/"}) {
            if (direct.startsWith(p)) direct = direct.substring(p.length());
        }
        if (direct.startsWith("https://github.com/")
                || direct.startsWith("https://raw.githubusercontent.com/")) {
            for (String p : new String[]{"https://gh-proxy.com/", "https://ghproxy.net/"}) {
                String u = p + direct;
                if (!list.contains(u)) list.add(u);
            }
            if (!list.contains(direct)) list.add(direct);
        }
        return list;
    }

    private static void fetchTo(String location, File dest, Progress p) throws Exception {
        if (dest.exists() && !dest.delete()) throw new Exception("无法删除旧更新文件");
        HttpURLConnection conn = null;
        try (InputStream in = location.startsWith("http://") || location.startsWith("https://")
                ? (conn = openHttp(location, 15000, 60000)).getInputStream()
                : new FileInputStream(new File(location))) {
            if (conn != null && conn.getResponseCode() != 200) {
                throw new Exception("下载 HTTP " + conn.getResponseCode());
            }
            long total = conn != null ? conn.getContentLength() : dest.exists() ? dest.length() : -1;
            long done = 0, lastReport = 0;
            if (p != null) p.onProgress(0, total);
            try (OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) >= 0) {
                    out.write(buf, 0, n);
                    done += n;
                    if (p != null) {
                        long now = System.currentTimeMillis();
                        if (now - lastReport >= 120L) {
                            lastReport = now;
                            p.onProgress(done, total);
                        }
                    }
                }
            }
            if (p != null) p.onProgress(done, total);
        } finally { if (conn != null) conn.disconnect(); }
    }

    private static File download(Context ctx, Manifest m, String url, String name,
                                 String expectSha, Sink sink, Progress p) throws Exception {
        String location = resolve(m, url);
        File dir = new File(ctx.getCacheDir(), "updates");
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("无法创建更新缓存目录");
        File dest = new File(dir, name);
        Exception last = null;
        boolean ok = false;
        if (location.startsWith("http://") || location.startsWith("https://")) {
            for (String u : downloadCandidates(location)) {
                try {
                    log(sink, "下载源：" + u);
                    if (p != null) p.onProgress(0, -1);
                    fetchTo(u, dest, p);
                    ok = true;
                    break;
                } catch (Exception e) {
                    last = e;
                    log(sink, "下载失败，换源重试：" + e.getMessage());
                }
            }
        } else {
            fetchTo(location, dest, p);
            ok = true;
        }
        if (!ok) {
            String msg = last == null ? "连接中断" : last.getMessage();
            throw new Exception("下载失败：" + (msg == null ? "连接中断" : msg));
        }
        if (expectSha != null && !expectSha.trim().isEmpty()) {
            String got = sha256(dest);
            if (!got.equalsIgnoreCase(expectSha.trim())) {
                dest.delete();
                throw new Exception("SHA-256 不匹配");
            }
            log(sink, "SHA-256 校验通过");
        }
        return dest;
    }

    static File downloadApk(Context ctx, Manifest m, Sink sink, Progress p) throws Exception {
        File f = download(ctx, m, m.apkUrl, "ShizukuAuto-update.apk", m.sha256, sink, p);
        log(sink, "下载完成：" + f.length() + " 字节");
        return f;
    }

    static File downloadPatch(Context ctx, Manifest m, Sink sink) throws Exception {
        return download(ctx, m, m.patchUrl, "patch.json", m.patchSha256, sink, null);
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) >= 0) md.update(buf, 0, n);
        }
        char[] h = "0123456789abcdef".toCharArray();
        byte[] d = md.digest();
        char[] out = new char[d.length * 2];
        for (int i = 0; i < d.length; i++) {
            out[i * 2] = h[(d[i] >> 4) & 0xf];
            out[i * 2 + 1] = h[d[i] & 0xf];
        }
        return new String(out);
    }

    private static String signerDigest(PackageInfo pi) throws Exception {
        Signature[] sigs = null;
        if (Build.VERSION.SDK_INT >= 28 && pi.signingInfo != null) {
            sigs = pi.signingInfo.getApkContentsSigners();
        }
        if (sigs == null || sigs.length == 0) sigs = pi.signatures;
        if (sigs == null || sigs.length == 0) return null;
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        String[] digests = new String[sigs.length];
        for (int i = 0; i < sigs.length; i++) digests[i] = sha256Hex(md.digest(sigs[i].toByteArray()));
        Arrays.sort(digests);
        return String.join("|", digests);
    }

    private static String sha256Hex(byte[] d) {
        char[] h = "0123456789abcdef".toCharArray();
        char[] out = new char[d.length * 2];
        for (int i = 0; i < d.length; i++) {
            out[i * 2] = h[(d[i] >> 4) & 0xf];
            out[i * 2 + 1] = h[d[i] & 0xf];
        }
        return new String(out);
    }

    static boolean verifySignature(Context ctx, File apk) throws Exception {
        PackageManager pm = ctx.getPackageManager();
        int flags = PackageManager.GET_SIGNATURES;
        if (Build.VERSION.SDK_INT >= 28) flags |= PackageManager.GET_SIGNING_CERTIFICATES;
        PackageInfo cur = pm.getPackageInfo(ctx.getPackageName(), flags);
        PackageInfo upd = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        if (upd == null) throw new Exception("无法解析更新 APK");
        if (upd.packageName != null && !ctx.getPackageName().equals(upd.packageName)) {
            throw new Exception("更新 APK 包名不一致：" + upd.packageName);
        }
        String a = signerDigest(cur), b = signerDigest(upd);
        if (a == null || b == null || !a.equals(b)) {
            throw new Exception("更新 APK 签名与当前应用不一致");
        }
        return true;
    }

    static boolean installWithAdb(Context ctx, File apk, Sink sink) {
        try {
            if (!AutoStarter.portOpen(5555)) return false;
            AutoStarter.runAdb(ctx, 8000, "connect", "127.0.0.1:5555");
            AutoStarter.CmdResult st = AutoStarter.runAdb(ctx, 8000,
                    "-s", "127.0.0.1:5555", "get-state");
            if (!"device".equals(st.output.trim())) return false;
            AutoStarter.CmdResult r = AutoStarter.runAdb(ctx, 180000,
                    "install", "-r", apk.getAbsolutePath());
            String out = r.output.toLowerCase(Locale.US);
            log(sink, "ADB 安装结果：" + r.output.trim());
            return out.contains("success") && !out.contains("failure");
        } catch (Exception e) {
            Log.e(TAG, "adb install failed", e);
            return false;
        }
    }

    static void installWithPackageInstaller(Context ctx, File apk, Sink sink) throws Exception {
        PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setSize(apk.length());
        params.setAppPackageName(ctx.getPackageName());
        int id = pi.createSession(params);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(apk);
                 OutputStream out = s.openWrite("base.apk", 0, apk.length())) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
                s.fsync(out);
            }
        }
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
        PendingIntent sender = PendingIntent.getBroadcast(ctx, id,
                new Intent(ctx, UpdateInstallReceiver.class), flags);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            s.commit(sender.getIntentSender());
        }
        log(sink, "已提交系统安装器，按弹窗确认");
    }
}
