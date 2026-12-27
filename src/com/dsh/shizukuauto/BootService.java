package com.dsh.shizukuauto;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

public class BootService extends Service {
    private static final String TAG = "ShizukuAutoBoot";
    private static final String CHANNEL = "auto_start";
    private static final int NOTIF_ID = 1001;

    static void start(android.content.Context ctx) {
        Intent i = new Intent(ctx, BootService.class);
        if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
        else ctx.startService(i);
    }

    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(
                    new NotificationChannel(CHANNEL, "Shizuku 自动启动",
                            NotificationManager.IMPORTANCE_LOW));
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIF_ID, notify("正在准备自动启动…"));
        new Thread(() -> {
            AutoStarter.Sink sink = msg -> {
                Log.i(TAG, msg);
                notify(msg);
            };
            try {
                Thread.sleep(4000);
                if (!AutoStarter.portOpen(5555)
                        && !AutoStarter.ensurePortWithExploit(this, sink)) {
                    throw new Exception("5555 未开启，请打开 App 手动激活");
                }
                AutoStarter.startServer(this, "127.0.0.1:5555", 180000, sink);
                AutoStarter.runAdb(this, 8000, "-s", "127.0.0.1:5555", "shell",
                        "am", "start", "-n",
                        "moe.shizuku.privileged.api/moe.shizuku.manager.MainActivity");
                notify("Shizuku 已启动");
            } catch (Exception e) {
                Log.e(TAG, "auto start failed", e);
                notify("自动启动失败：" + e.getMessage());
            } finally {
                try { AutoStarter.runAdb(this, 5000, "kill-server"); } catch (Exception ignored) {}
                stopForeground(true);
                stopSelf();
            }
        }, "shizuku-boot").start();
        return START_NOT_STICKY;
    }

    private Notification notify(String text) {
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        Notification n = b.setSmallIcon(R.drawable.ic_bolt)
                .setContentTitle("Shizuku 自动启动")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setOngoing(true)
                .setContentIntent(pi)
                .build();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIF_ID, n);
        return n;
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
