package com.dsh.shizukuauto;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 内置 adb 与漏洞二进制的统一执行入口。 */
final class AutoStarter {
    static final String TAG = "ShizukuAuto";
    static final String PKG = "moe.shizuku.privileged.api";
    static final String START_SH =
            "/storage/emulated/0/Android/data/moe.shizuku.privileged.api/files/start.sh";
    static final int ADB_SERVER_PORT = 15037;

    interface Sink { void log(String msg); }

    static final class CmdResult {
        final int code;
        final String output;
        CmdResult(int code, String output) { this.code = code; this.output = output; }
    }

    private AutoStarter() {}

    static void log(Sink sink, String msg) {
        Log.i(TAG, msg);
        if (sink != null) sink.log(msg);
    }

    static CmdResult runAdb(Context ctx, long timeoutMs, String... args) throws Exception {
        return runFile(ctx, new File(ctx.getApplicationInfo().nativeLibraryDir, "libadbexec.so"),
                true, timeoutMs, args);
    }

    static CmdResult runBinary(Context ctx, String name, long timeoutMs, String... args)
            throws Exception {
        return runFile(ctx, new File(ctx.getApplicationInfo().nativeLibraryDir, name),
                false, timeoutMs, args);
    }

    private static CmdResult runFile(Context ctx, File bin, boolean adb, long timeoutMs,
                                     String... args) throws Exception {
        if (!bin.exists()) throw new Exception("可执行文件不存在：" + bin.getAbsolutePath());
        List<String> cmd = new ArrayList<String>();
        cmd.add(bin.getAbsolutePath());
        for (String a : args) if (a != null) cmd.add(a);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        Map<String, String> env = pb.environment();
        if (adb) ensureAdbKey(ctx);
        String libs = ctx.getApplicationInfo().nativeLibraryDir;
        env.put("HOME", ctx.getFilesDir().getAbsolutePath());
        env.put("LD_LIBRARY_PATH", libs);
        env.put("ADB_MDNS", "0");
        env.put("ANDROID_ADB_SERVER_PORT", String.valueOf(ADB_SERVER_PORT));
        env.put("GLIBC_TUNABLES", "glibc.pthread.rseq=0");
        env.put("TMPDIR", ctx.getCacheDir().getAbsolutePath());
        env.put("TMP", ctx.getCacheDir().getAbsolutePath());
        env.put("TEMP", ctx.getCacheDir().getAbsolutePath());
        pb.directory(ctx.getFilesDir());
        pb.redirectErrorStream(true);
        Process p = pb.start();
        StringBuilder out = new StringBuilder();
        Thread reader = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) out.append(line).append('\n');
            } catch (Exception e) {
                out.append("[读取输出失败] ").append(e.getMessage()).append('\n');
            }
        }, "exec-output");
        reader.start();
        long deadline = System.currentTimeMillis() + timeoutMs;
        int code;
        while (true) {
            try { code = p.exitValue(); break; }
            catch (IllegalThreadStateException e) {
                if (System.currentTimeMillis() >= deadline) {
                    p.destroyForcibly();
                    reader.join(2000);
                    throw new Exception("命令超时：" + bin.getName());
                }
                try { Thread.sleep(40); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    p.destroyForcibly();
                    throw new Exception("命令取消", ie);
                }
            }
        }
        reader.join(2000);
        return new CmdResult(code, out.toString());
    }

    static void ensureAdbKey(Context ctx) throws Exception {
        File key = new File(ctx.getFilesDir(), "adbkey");
        if (key.exists() && key.length() > 0) return;
        String keyPub = readAsset(ctx, "adbkey.pub");
        String keyPriv = readAsset(ctx, "adbkey");
        if (keyPub == null || keyPriv == null) {
            throw new Exception("内置 adbkey 丢失");
        }
        try (FileOutputStream f = new FileOutputStream(key)) {
            f.write(keyPriv.getBytes("UTF-8"));
        }
        try (FileOutputStream f = new FileOutputStream(new File(ctx.getFilesDir(), "adbkey.pub"))) {
            f.write(keyPub.getBytes("UTF-8"));
        }
    }

    private static String readAsset(Context ctx, String name) throws Exception {
        InputStream in = null;
        try {
            in = ctx.getAssets().open(name);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), "UTF-8");
        } catch (java.io.FileNotFoundException e) {
            return null;
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) {}
        }
    }

    static boolean portOpen(int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static boolean ensurePortWithExploit(Context ctx, Sink sink) throws Exception {
        if (portOpen(5555)) { log(sink, "5555 已开启"); return true; }
        ExploitModules.Module mod = ExploitModules.matchKernel();
        if (mod == null) {
            log(sink, "当前内核无匹配漏洞模块，跳过注入");
            return false;
        }
        log(sink, "运行 " + mod.name + " 注入…");
        CmdResult r = runBinary(ctx, mod.binary, 300000);
        String out = r.output.trim();
        if (!out.isEmpty()) log(sink, out);
        for (int i = 0; i < 10; i++) {
            if (portOpen(5555)) { log(sink, "5555 已开启"); return true; }
            Thread.sleep(500);
        }
        return false;
    }

    static void startServer(Context ctx, String serial, long authWaitMs, Sink sink)
            throws Exception {
        long deadline = System.currentTimeMillis() + authWaitMs;
        String lastStatus = "";
        boolean promptLogged = false;
        while (System.currentTimeMillis() < deadline) {
            String status = serverStatus(ctx, serial);
            if (!status.equals(lastStatus)) {
                lastStatus = status;
                log(sink, "Shizuku 状态：" + status);
            }
            if ("device".equals(status)) {
                startShizukuServer(ctx, serial, sink);
                return;
            }
            if (status.startsWith("unauthorized")) {
                if (!promptLogged) {
                    log(sink, "等待 USB 调试授权，勾“始终允许”再点确定");
                    promptLogged = true;
                }
            } else if (status.startsWith("offline")) {
                CmdResult r = runAdb(ctx, 8000, "connect", serial);
                log(sink, "adb connect: " + r.output.trim());
            }
            Thread.sleep(1200);
        }
        throw new Exception("等 Shizuku 授权超时，请重新打开配对弹窗或检查 USB 授权");
    }

    private static String serverStatus(Context ctx, String serial) throws Exception {
        CmdResult r = runAdb(ctx, 8000, "-s", serial, "shell", "true");
        String o = r.output;
        if (o.contains("unauthorized") || o.contains("device unauthorized")) return "unauthorized";
        if (o.contains("device not found") || o.contains("offline")) return "offline";
        if (o.contains("error:") || o.contains("failed to")) return "error:" + o.trim();
        return "device";
    }

    private static void startShizukuServer(Context ctx, String serial, Sink sink)
            throws Exception {
        String shizukuApk = getApkPath(ctx, PKG);
        if (shizukuApk == null) throw new Exception("没找到 Shizuku，请先安装 " + PKG);
        if (isServerRunning(ctx, serial)) {
            log(sink, "Shizuku server 已在运行");
            return;
        }
        boolean started = false;
        if (apkHasClass(shizukuApk, "rikka.shizuku.server.ShizukuService")) {
            String libDir = shizukuLibDir(shizukuApk);
            if (libDir != null) {
                String cmd = "CLASSPATH='" + shizukuApk + "' nohup app_process "
                        + "-Djava.library.path='" + libDir + "' /system/bin "
                        + "--nice-name=shizuku_server "
                        + "rikka.shizuku.server.ShizukuService >/dev/null 2>&1 &";
                CmdResult r = runAdb(ctx, 15000, "-s", serial, "shell", cmd);
                log(sink, "新版 Shizuku 启动退出码：" + r.code);
                started = waitServer(ctx, serial, 12000);
            } else {
                log(sink, "没找到 Shizuku 的 native 库目录");
            }
        }
        if (!started && new File(START_SH).isFile()) {
            CmdResult r = runAdb(ctx, 15000, "-s", serial, "shell",
                    "sh", START_SH, ">/dev/null", "2>&1", "&");
            log(sink, "start.sh退出码：" + r.code);
            started = waitServer(ctx, serial, 15000);
        }
        if (!started) {
            CmdResult r = runAdb(ctx, 15000, "-s", serial, "shell",
                    "CLASSPATH=" + shizukuApk,
                    "exec app_process /system/bin moe.shizuku.server.ShizukuServer",
                    ">/dev/null", "2>&1", "&");
            log(sink, "旧版 Shizuku 启动退出码：" + r.code);
            started = waitServer(ctx, serial, 30000);
        }
        if (!started) throw new Exception("Shizuku server 没起来，请确认 Shizuku 版本支持");
        log(sink, "Shizuku 已启动");
    }

    private static boolean isServerRunning(Context ctx, String serial) throws Exception {
        CmdResult r = runAdb(ctx, 5000, "-s", serial, "shell", "ps -A");
        return r.output.contains("shizuku_server");
    }

    private static String shizukuLibDir(String apk) {
        File libBase = new File(new File(apk).getParentFile(), "lib");
        File[] dirs = libBase.listFiles();
        if (dirs == null) return null;
        String[] prefer = {"arm64", "arm64-v8a", "x86_64", "armeabi-v7a", "x86"};
        for (String name : prefer) {
            for (File d : dirs) {
                if (d.isDirectory() && d.getName().equals(name)
                        && new File(d, "librish.so").isFile()) {
                    return d.getAbsolutePath();
                }
            }
        }
        for (File d : dirs) {
            if (d.isDirectory() && new File(d, "librish.so").isFile()) {
                return d.getAbsolutePath();
            }
        }
        return null;
    }

    private static boolean apkHasClass(String apkPath, String className) {
        String needle = "L" + className.replace('.', '/') + ";";
        byte[] nb = needle.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        java.util.zip.ZipFile zf = null;
        try {
            zf = new java.util.zip.ZipFile(apkPath);
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry ze = en.nextElement();
                if (!ze.getName().endsWith(".dex")) continue;
                InputStream in = null;
                try {
                    in = zf.getInputStream(ze);
                    if (containsBytes(in, nb)) return true;
                } finally {
                    if (in != null) try { in.close(); } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (zf != null) try { zf.close(); } catch (Exception ignored) {}
        }
        return false;
    }

    private static boolean containsBytes(InputStream in, byte[] nb) throws Exception {
        int keep = nb.length - 1;
        byte[] tail = new byte[keep];
        int tailLen = 0;
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) {
            byte[] data = new byte[tailLen + n];
            System.arraycopy(tail, 0, data, 0, tailLen);
            System.arraycopy(buf, 0, data, tailLen, n);
            for (int i = 0; i + nb.length <= data.length; i++) {
                boolean hit = true;
                for (int j = 0; j < nb.length; j++) {
                    if (data[i + j] != nb[j]) { hit = false; break; }
                }
                if (hit) return true;
            }
            tailLen = Math.min(keep, data.length);
            System.arraycopy(data, data.length - tailLen, tail, 0, tailLen);
        }
        return false;
    }

    private static boolean waitServer(Context ctx, String serial, long ms) throws Exception {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            CmdResult r = runAdb(ctx, 5000, "-s", serial, "shell", "ps -A");
            if (r.output.contains("shizuku_server")) return true;
            Thread.sleep(500);
        }
        return false;
    }

    private static String getApkPath(Context ctx, String pkg) {
        try {
            return ctx.getPackageManager().getApplicationInfo(pkg, 0).sourceDir;
        } catch (Exception e) {
            return null;
        }
    }
}
