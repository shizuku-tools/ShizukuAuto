package com.dsh.shizukuauto;

import android.transition.TransitionManager;

import android.transition.AutoTransition;

import android.content.ClipData;

import android.animation.Animator;
import android.animation.ArgbEvaluator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.ClipboardManager;
import android.widget.Toast;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String TAG = "ShizukuAuto";
    private static final String PKG = "moe.shizuku.privileged.api";
    private static final String START_SH =
            "/storage/emulated/0/Android/data/moe.shizuku.privileged.api/files/start.sh";
    private static final String TYPE_PAIR = "_adb-tls-pairing._tcp";
    private static final String TYPE_CONNECT = "_adb-tls-connect._tcp";
    private static final int ADB_SERVER_PORT = 15037;

    private static final int MP = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WC = ViewGroup.LayoutParams.WRAP_CONTENT;

    // 主题色：applyTheme() 在 onCreate 里赋值，整套界面共用这一份。
    private int C_BG, C_CARD, C_INK, C_MUTED, C_SOFT, C_SEG, C_TEXT2, C_LINE;
    private int C_ACCENT, C_ON_ACCENT, C_OK, C_ERR, C_ACCENT2;
    private int C_PLATE_ON_BG, C_PLATE_ON_SUB, C_ACCENT_PRESS, C_SOFT_PRESS;
    private int C_LINK_PRESS, C_SEG_SEL_BG;
    private boolean dark;
    private int themeMode = 0;
    private FrameLayout sheetRoot;
    private LinearLayout sheetCard;
    private View sheetScrim;
    private boolean sheetOpen = false;

    private Handler ui;
    private final java.util.concurrent.ExecutorService pool =
            java.util.concurrent.Executors.newCachedThreadPool();
    private final java.util.concurrent.ScheduledExecutorService timer =
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
    private Ui view;
    private LinearLayout root;
    private final ScrollView[] tabs = new ScrollView[4];
    private BottomTabBar bottomTabBar;
    private ScrollView logScroll;
    private FrameLayout holder;
    private int currentTab = -1;
    private int tabAnimToken = 0;

    private TextView statusBadge;
    private TextView heroSub;
    private LinearLayout heroPlate;
    private GradientDrawable plateBg;
    private float plateT = -1f;
    private View statusDot;
    private TextView portLine;
    private SmoothProgressView progressBar;
    private TextView logText;
    private LinearLayout codeBlock;
    private LinearLayout manualBox;
    private LinearLayout pairPortBlock;
    private LinearLayout connectPortBlock;
    private EditText codeEt;
    private EditText pairPortEt;
    private EditText connectPortEt;
    private TextView portSummary;
    private TextView modeHint;
    private TextView activateBtn;
    private TextView exploitBtn;
    private EditText allowEt;
    private TextView silentStateView;
    private TextView silentLastView;
    private TextView pendingView;
    private TextView silentBadge;
    private SmoothProgressView silentProgress;
    private android.widget.ImageView silentIcon;
    private TextView silentInstallBtn;
    private volatile boolean silentBusy = false;
    private static final int REQ_PICK_APK = 7001;
    private static boolean pendingThemeFade = false;
    private ScrollView drawerScroller;
    private int drawerWidth = 0;
    private boolean edgeCandidate = false;
    private boolean edgeDragging = false;
    private boolean dragClosing = false;
    private float edgeStartX, edgeStartY;
    private android.view.VelocityTracker velocityTracker;
    private FrameLayout openSourceOverlay;
    private FrameLayout adaptOverlay;
    private FrameLayout devOverlay;
    private LinearLayout devList;
    private MaxHeightScrollView devScroll;
    private TextView devStatus;
    private LinearLayout devSelBar;
    private TextView devSelectAllBtn;
    private TextView devDeleteSelectedBtn;
    private TextView devTabUnread;
    private TextView devTabRead;
    private int devTab = 0;
    private int devUnreadCount = 0;
    private int devReadCount = 0;
    private boolean devSelectMode = false;
    private boolean devSelBarShown = false;
    private boolean devAnimateList = true;
    private int devSwitchDx = 0;
    private LinearLayout devCard;
    private final java.util.Set<String> devReadIds = new java.util.HashSet<>();
    private final java.util.Set<String> devDeletedIds = new java.util.HashSet<>();
    private final java.util.Set<String> devSelectedIds = new java.util.HashSet<>();
    private java.util.List<DevFeedback.Item> devAllItems = new java.util.ArrayList<>();
    private java.util.List<DevFeedback.Item> devVisibleItems = new java.util.ArrayList<>();
    private boolean devResetScroll = true;
    private static final String DEV_STATE_PREFS = "dev_feedback_state";
    private TextView adaptBtn;
    private String lastExploitOutput = "";
    private String lastExploitError = "";
    private boolean switchingTheme = false;
    private volatile boolean destroyed = false;

    private volatile boolean running = false;
    private boolean checkingStatus = false;
    private int mode = 0;          // 0 = 配对并启动, 1 = 仅启动
    private int discoverMode = 0;  // 0 = 自动, 1 = 手动

    private NsdManager nsdManager;
    private boolean discoveryRunning = false;
    private WifiManager.MulticastLock multicastLock;
    private final List<NsdManager.DiscoveryListener> discoveryListeners =
            new ArrayList<NsdManager.DiscoveryListener>();
    private final Queue<NsdServiceInfo> resolveQueue = new ConcurrentLinkedQueue<NsdServiceInfo>();
    private final AtomicBoolean resolving = new AtomicBoolean(false);
    private final AtomicInteger pairPort = new AtomicInteger(0);
    private final AtomicInteger connectPort = new AtomicInteger(0);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ui = new Handler(Looper.getMainLooper());
        applyTheme();
        setupWindow();
        view = new Ui(this, this::copy, reducedMotion());
        view.bg = C_BG; view.card = C_CARD; view.ink = C_INK; view.muted = C_MUTED;
        view.soft = C_SOFT; view.seg = C_SEG; view.text2 = C_TEXT2; view.line = C_LINE;
        view.accent = C_ACCENT; view.onAccent = C_ON_ACCENT; view.ok = C_OK; view.err = C_ERR;
        view.accentPress = C_ACCENT_PRESS; view.softPress = C_SOFT_PRESS;
        view.linkPress = C_LINK_PRESS; view.segSelBg = C_SEG_SEL_BG;

        root = view.box(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        root.setClipChildren(false);
        setContentView(root);

        buildHeader();

        holder = new FrameLayout(this);
        root.addView(holder, view.lp(MP, 0, 1f));

        tabs[0] = buildMainTab();
        holder.addView(tabs[0], new FrameLayout.LayoutParams(MP, MP));

        buildBottomNav();
        int restore = getSharedPreferences("shizukuauto", MODE_PRIVATE)
                .getInt("restore_tab", -1);
        showTab(restore >= 0 && restore < tabs.length ? restore : 0);
        getSharedPreferences("shizukuauto", MODE_PRIVATE)
                .edit().remove("restore_tab").apply();
        if (restore < 0 || restore == 0) playEntrance();

        log("已就绪");
        ui.postDelayed(this::refreshPortLine, 200);
        timer.schedule(this::autoCheckUpdate, 1200, java.util.concurrent.TimeUnit.MILLISECONDS);
        if (!isShizukuInstalled()) {
            log("没找到 Shizuku，请先安装 moe.shizuku.privileged.api");
        }
        ui.postDelayed(this::startDiscovery, 300);

        final Intent launchIntent = getIntent();
        if (launchIntent != null) {
            final boolean runSelf = launchIntent.getBooleanExtra("run_selftest", false);
            final boolean runExploit = launchIntent.getBooleanExtra("run_exploit", false);
            final boolean runBoot = launchIntent.getBooleanExtra("run_bootservice", false);
            if (runSelf || runExploit || runBoot) {
                ui.postDelayed(() -> {
                    if (runSelf) runSelftestFlow();
                    else if (runExploit) startExploitActivation();
                    else BootService.start(MainActivity.this);
                }, 700);
            }
        }
        ui.postDelayed(this::warmTabs, 1000);
        restoreDrawerAfterTheme();
    }

    /** 0 = 跟随系统，1 = 白天，2 = 夜间。 */
    private void applyTheme() {
        themeMode = getSharedPreferences("shizukuauto", MODE_PRIVATE)
                .getInt("theme_mode", 0);
        boolean night = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = themeMode == 2 || (themeMode == 0 && night);
        if (dark) {
            C_BG = 0xFF0B0E0D; C_CARD = 0xFF141917; C_INK = 0xFFEDEBE3;
            C_MUTED = 0xFF888F86; C_SOFT = 0xFF1C2320; C_SEG = 0xFF0F1412;
            C_TEXT2 = 0xFFA9ADA4; C_LINE = 0xFF252D29;
            C_ACCENT = 0xFFFF6B2C; C_ON_ACCENT = 0xFF140E0A;
            C_OK = 0xFF7BE495; C_ERR = 0xFFFF7A6B; C_ACCENT2 = 0xFFE09A20;
            C_PLATE_ON_BG = 0xFF231711; C_PLATE_ON_SUB = 0xFF9C7B58;
            C_ACCENT_PRESS = 0xFFD9531A; C_SOFT_PRESS = 0xFF2A3230;
            C_LINK_PRESS = 0xFF212826; C_SEG_SEL_BG = 0xFF2A1C12;
        } else {
            C_BG = 0xFFF5F3EC; C_CARD = 0xFFFFFFFF; C_INK = 0xFF14161A;
            C_MUTED = 0xFF6B6F66; C_SOFT = 0xFFEFEDE4; C_SEG = 0xFFE7E4D9;
            C_TEXT2 = 0xFF4B4F48; C_LINE = 0xFFDCD8CB;
            C_ACCENT = 0xFFB53D0C; C_ON_ACCENT = 0xFFFFFFFF;
            C_OK = 0xFF1B7F4B; C_ERR = 0xFFB42318; C_ACCENT2 = 0xFF9A340B;
            C_PLATE_ON_BG = 0xFFFDEDE3; C_PLATE_ON_SUB = 0xFF8A4A22;
            C_ACCENT_PRESS = 0xFF9A340B; C_SOFT_PRESS = 0xFFE2DFD4;
            C_LINK_PRESS = 0xFFE9E6DA; C_SEG_SEL_BG = 0xFFFBEAE0;
        }
    }

    private String themeLabel() {
        if (themeMode == 1) return "浅色模式";
        if (themeMode == 2) return "深色模式";
        return "跟随系统";
    }

    private void setThemeMode(int mode) {
        SharedPreferences p = getSharedPreferences("shizukuauto", MODE_PRIVATE);
        if (p.getInt("theme_mode", 0) == mode) return;
        if (switchingTheme) return;
        p.edit().putInt("theme_mode", mode).apply();
        switchingTheme = true;
        rememberDrawerForRecreate();
        pendingThemeFade = true;
        ui.postDelayed(this::recreate, 170L);
    }

    /** 主题重建前记下抽屉开合与滚动位置，重建后继续保持打开。 */
    private void rememberDrawerForRecreate() {
        SharedPreferences.Editor ed = getSharedPreferences("shizukuauto", MODE_PRIVATE)
                .edit().putInt("restore_tab", currentTab);
        if (drawerOpen) {
            ed.putBoolean("drawer_restore", true)
                    .putLong("drawer_restore_time", System.currentTimeMillis());
            if (drawerScroller != null) ed.putInt("drawer_scroll", drawerScroller.getScrollY());
        }
        ed.apply();
    }

    private void restoreDrawerAfterTheme() {
        SharedPreferences p = getSharedPreferences("shizukuauto", MODE_PRIVATE);
        boolean restore = p.getBoolean("drawer_restore", false)
                && System.currentTimeMillis() - p.getLong("drawer_restore_time", 0) < 5000L;
        int scroll = p.getInt("drawer_scroll", 0);
        p.edit().remove("drawer_restore").remove("drawer_restore_time")
                .remove("drawer_scroll").apply();
        if (restore) {
            showDrawer(true);
            ui.postDelayed(() -> {
                if (drawerScroller != null) drawerScroller.scrollTo(0, scroll);
            }, 20);
        }
        playThemeFade();
    }

    /** 新主题整页从背景色淡入，避免旧截图叠加的重影。 */
    private void playThemeFade() {
        if (!pendingThemeFade) return;
        pendingThemeFade = false;
        if (reducedMotion()) return;
        View content = findViewById(android.R.id.content);
        content.setAlpha(0f);
        content.animate().alpha(1f).setDuration(220L)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    /** 首次打开的主时刻：标题落下，卡片逐张上浮，状态板随后亮起。 */
    private void playEntrance() {
        if (reducedMotion()) return;
        View content = tabs[0].getChildAt(0);
        if (!(content instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) content;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            child.animate().cancel();
            child.setAlpha(0f);
            child.setTranslationY(view.dp(26));
            child.setScaleX(0.98f);
            child.setScaleY(0.98f);
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setStartDelay(80L + i * 70L)
                    .setDuration(460L)
                    .setInterpolator(new DecelerateInterpolator(1.8f))
                    .start();
        }
        if (heroPlate != null) {
            heroPlate.setAlpha(0f);
            heroPlate.animate()
                    .alpha(1f)
                    .setStartDelay(340L)
                    .setDuration(420L)
                    .setInterpolator(new DecelerateInterpolator(1.4f))
                    .start();
        }
        if (progressBar != null) {
            progressBar.setScaleX(0f);
            progressBar.setPivotX(0f);
            progressBar.animate()
                    .scaleX(1f)
                    .setStartDelay(380L)
                    .setDuration(520L)
                    .setInterpolator(new DecelerateInterpolator(1.6f))
                    .start();
        }
    }

    /** 左侧抽屉：版本、更新、外观、设备、快捷操作。 */
    private FrameLayout drawerRoot;
    private LinearLayout drawerPanel;
    private TextView drawerVersionView;
    private TextView drawerUpdateState;
    private TextView drawerUpdateButton;
    private SmoothProgressView drawerUpdateBar;
    private volatile long updateDownloaded = -1;
    private volatile long updateDownloadTotal = -1;
    private long lastDrawerCheckAt = 0;
    private boolean drawerOpen = false;
    private volatile boolean checkingUpdate = false;
    private final java.util.concurrent.atomic.AtomicBoolean updateBusy =
            new java.util.concurrent.atomic.AtomicBoolean(false);
    private float drawerDownX = -1f;
    private float drawerDownY = -1f;

    /** 主界面任意位置右滑开抽屉；抽屉打开后任意位置左滑跟手关闭。 */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (view != null && openSourceOverlay == null && adaptOverlay == null
                && devOverlay == null) {
            final int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                if (velocityTracker == null) velocityTracker = android.view.VelocityTracker.obtain();
                else velocityTracker.clear();
            }
            if (velocityTracker != null) velocityTracker.addMovement(ev);
            if (!drawerOpen) {
                switch (action) {
                    case MotionEvent.ACTION_DOWN:
                        edgeCandidate = true;
                        edgeDragging = false;
                        dragClosing = false;
                        edgeStartX = ev.getX();
                        edgeStartY = ev.getY();
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (edgeCandidate) {
                            float dx = ev.getX() - edgeStartX;
                            float dy = Math.abs(ev.getY() - edgeStartY);
                            if (dx > view.dp(8) && dx > dy * 1.5f) {
                                cancelChildGesture(ev);
                                edgeCandidate = false;
                                edgeDragging = true;
                                dragClosing = false;
                                showDrawer(true);
                                updateDrawerDrag(dx);
                                return true;
                            }
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        edgeCandidate = false;
                        break;
                }
            } else if (!edgeDragging) {
                switch (action) {
                    case MotionEvent.ACTION_DOWN:
                        edgeCandidate = true;
                        edgeStartX = ev.getX();
                        edgeStartY = ev.getY();
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (edgeCandidate) {
                            float dx = ev.getX() - edgeStartX;
                            float dy = Math.abs(ev.getY() - edgeStartY);
                            if (dx < -view.dp(8) && -dx > dy * 1.5f) {
                                cancelChildGesture(ev);
                                edgeCandidate = false;
                                edgeDragging = true;
                                dragClosing = true;
                                updateDrawerDragClose(dx);
                                return true;
                            }
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        edgeCandidate = false;
                        break;
                }
            }
            if (edgeDragging) {
                switch (action) {
                    case MotionEvent.ACTION_MOVE:
                        float dx = ev.getX() - edgeStartX;
                        if (dragClosing) updateDrawerDragClose(dx);
                        else updateDrawerDrag(dx);
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        finishDrawerDrag(action == MotionEvent.ACTION_UP);
                        releaseVelocityTracker();
                        return true;
                    default:
                        break;
                }
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                releaseVelocityTracker();
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    private void releaseVelocityTracker() {
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }

    private void cancelChildGesture(MotionEvent ev) {
        try {
            MotionEvent cancel = MotionEvent.obtain(ev);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
        } catch (Throwable ignored) {
        }
    }

    private void updateDrawerDrag(float dx) {
        if (drawerPanel == null || drawerRoot == null || drawerWidth <= 0) return;
        float p = Math.max(0f, Math.min(1f, dx / (float) drawerWidth));
        drawerPanel.setTranslationX(-drawerWidth + p * drawerWidth);
        View scrim = drawerRoot.getChildAt(0);
        if (scrim != null) scrim.setAlpha(p);
    }

    private void updateDrawerDragClose(float dx) {
        if (drawerPanel == null || drawerRoot == null || drawerWidth <= 0) return;
        float p = Math.max(0f, Math.min(1f, 1f + dx / (float) drawerWidth));
        drawerPanel.setTranslationX(-drawerWidth + p * drawerWidth);
        View scrim = drawerRoot.getChildAt(0);
        if (scrim != null) scrim.setAlpha(p);
    }

    private void finishDrawerDrag(boolean release) {
        boolean closing = dragClosing;
        edgeDragging = false;
        edgeCandidate = false;
        dragClosing = false;
        if (!drawerOpen || drawerPanel == null || drawerRoot == null || drawerWidth <= 0) return;
        float p = Math.max(0f, Math.min(1f,
                (drawerPanel.getTranslationX() + drawerWidth) / (float) drawerWidth));
        float vx = 0f;
        if (velocityTracker != null) {
            velocityTracker.computeCurrentVelocity(1000);
            vx = velocityTracker.getXVelocity();
        }
        float flickThreshold = view.dp(160);
        boolean flickOpen = vx > flickThreshold;
        boolean flickClose = vx < -flickThreshold;
        boolean open = closing ? (!release || (p > 0.80f && !flickClose))
                : (release && (p > 0.18f || flickOpen));
        if (!open) {
            hideDrawer();
            return;
        }
        View scrim = drawerRoot.getChildAt(0);
        if (reducedMotion()) {
            drawerPanel.setTranslationX(0f);
            if (scrim != null) scrim.setAlpha(1f);
        } else {
            drawerPanel.animate().translationX(0f).setDuration(170L)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
            if (scrim != null) {
                scrim.animate().alpha(1f).setDuration(170L).start();
            }
        }
    }

    private void showDrawer() { showDrawer(false); }

    private void showDrawer(boolean instant) {
        if (drawerOpen) return;
        drawerOpen = true;
        final boolean reduce = reducedMotion();
        final boolean still = reduce || instant;
        final FrameLayout overlay = new FrameLayout(this);
        drawerRoot = overlay;
        overlay.setClickable(true);

        final View scrim = new View(this);
        scrim.setBackgroundColor(0x99000000);
        scrim.setAlpha(still ? 1f : 0f);
        scrim.setOnClickListener(v -> hideDrawer());
        overlay.addView(scrim, new FrameLayout.LayoutParams(MP, MP));

        final LinearLayout panel = new LinearLayout(this);
        drawerPanel = panel;
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClickable(true);
        panel.setElevation(view.dp(16));
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(C_CARD);
        frame.setStroke(Math.max(1, view.dp(1)), C_LINE);
        float corner = view.dp(22);
        frame.setCornerRadii(new float[]{0, 0, corner, corner, corner, corner, 0, 0});
        panel.setBackground(frame);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels * 86 / 100,
                view.dp(346));
        drawerWidth = width;

        // 顶部统一到面板底色，标题收一点，不再是一块突兀的色带。
        LinearLayout hero = view.box(LinearLayout.VERTICAL);
        hero.setPadding(view.dp(20), view.dp(22), view.dp(20), view.dp(16));
        hero.setBackgroundColor(C_CARD);

        LinearLayout titleRow = view.hbox();
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView appName = view.text("Shizuku 激活", 20, C_INK, true);
        appName.setTypeface(Typeface.create("serif", Typeface.BOLD));
        titleRow.addView(appName, view.lp(0, WC, 1f));

        drawerVersionView = view.text(UpdateManager.currentVersionName(this)
                + " · " + UpdateManager.currentVersionCode(this), 11, C_TEXT2, true);
        drawerVersionView.setTypeface(Typeface.MONOSPACE);
        drawerVersionView.setPadding(view.dp(9), view.dp(4), view.dp(9), view.dp(4));
        GradientDrawable versionPill = view.round(C_SOFT, 20);
        view.outlined(versionPill, C_LINE, 1);
        drawerVersionView.setBackground(versionPill);
        titleRow.addView(drawerVersionView, view.lp(WC, WC));
        hero.addView(titleRow, view.lp(MP, WC));
        if (!still) {
            appName.setAlpha(0f);
            appName.setTranslationX(-view.dp(10));
            appName.animate().alpha(1f).translationX(0f)
                    .setStartDelay(120L).setDuration(300L)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        }

        LinearLayout subRow = view.hbox();
        subRow.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(this);
        dot.setBackground(view.round(C_ACCENT, 3));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(view.dp(6), view.dp(6));
        dlp.rightMargin = view.dp(8);
        subRow.addView(dot, dlp);
        subRow.addView(view.text("本机漏洞 · 无线调试 · USB 5555", 12, C_MUTED, false),
                view.lp(WC, WC));
        LinearLayout.LayoutParams slp = view.lp(MP, WC);
        slp.topMargin = view.dp(12);
        hero.addView(subRow, slp);

        panel.addView(hero, view.lp(MP, WC));
        View heroLine = new View(this);
        heroLine.setBackgroundColor(C_LINE);
        panel.addView(heroLine, view.lp(MP, Math.max(1, view.dp(1))));

        // 内容区滚动，短屏也能看到全部条目。
        LinearLayout body = view.box(LinearLayout.VERTICAL);
        body.setPadding(view.dp(16), view.dp(4), view.dp(16), view.dp(22));

        // ---- 更新 ----
        body.addView(drawerSection("更新"));
        LinearLayout updateCard = drawerCard();
        updateCard.setPadding(view.dp(14), view.dp(12), view.dp(14), view.dp(14));
        body.addView(updateCard, view.lp(MP, WC));

        LinearLayout updateHead = view.hbox();
        ImageView upIcon = new ImageView(this);
        upIcon.setImageResource(R.drawable.ic_update);
        upIcon.setColorFilter(C_ACCENT);
        LinearLayout.LayoutParams uilp = new LinearLayout.LayoutParams(view.dp(18), view.dp(18));
        uilp.rightMargin = view.dp(8);
        updateHead.addView(upIcon, uilp);
        TextView upTitle = view.text("检查更新", 15, C_INK, true);
        updateHead.addView(upTitle, view.lp(0, WC, 1f));
        updateHead.addView(view.text("点按检查", 11, C_MUTED, false), view.lp(WC, WC));
        view.press(updateHead);
        updateHead.setOnClickListener(v -> checkUpdateFromDrawer());
        updateCard.addView(updateHead, view.lp(MP, WC));

        drawerUpdateState = view.text("小更新只换补丁，大更新才重新装 APK。", 11, C_MUTED, false);
        drawerUpdateState.setLineSpacing(0, 1.3f);
        drawerUpdateState.setMinLines(2);
        view.add(updateCard, drawerUpdateState, 6);

        drawerUpdateBar = new SmoothProgressView(this);
        drawerUpdateBar.setColors(C_LINE, C_ACCENT);
        drawerUpdateBar.setVisibility(View.GONE);
        view.add(updateCard, drawerUpdateBar, 8, 10);

        drawerUpdateButton = view.primaryButton("立即检查");
        drawerUpdateButton.setTextSize(14);
        LinearLayout.LayoutParams ublp = view.lp(MP, view.dp(42));
        ublp.topMargin = view.dp(10);
        drawerUpdateButton.setOnClickListener(v -> checkUpdateFromDrawer());
        updateCard.addView(drawerUpdateButton, ublp);
        refreshDrawerUpdateState();

        // ---- 外观 ----
        body.addView(drawerSection("外观"));
        LinearLayout themeCard = drawerCard();
        themeCard.setPadding(view.dp(8), view.dp(8), view.dp(8), view.dp(8));
        Ui.Segmented modes = view.new Segmented(
                new String[]{"跟随系统", "浅色模式", "深色模式"}, idx -> setThemeMode(idx));
        modes.select(themeMode, false);
        themeCard.addView(modes, view.lp(MP, WC));
        body.addView(themeCard, view.lp(MP, WC));

        // ---- 快捷 ----
        body.addView(drawerSection("快捷"));
        LinearLayout quickGroup = drawerCard();
        quickGroup.setPadding(view.dp(2), view.dp(2), view.dp(2), view.dp(2));
        quickGroup.addView(drawerQuickRow(R.drawable.ic_bolt, "打开 Shizuku",
                "查看服务状态 / 授权", v -> {
                    hideDrawer();
                    openShizuku();
                }));
        quickGroup.addView(drawerSeparator(58));
        quickGroup.addView(drawerQuickRow(R.drawable.ic_wifi, "无线调试设置",
                "无线配对入口", v -> {
                    hideDrawer();
                    openWirelessDebugging();
                }));
        quickGroup.addView(drawerSeparator(58));
        quickGroup.addView(drawerQuickRow(R.drawable.ic_copy, "复制版本信息",
                "版本号、机型、内核", v -> {
                    copyVersionInfo();
                    toast("已复制");
                }));
        body.addView(quickGroup, view.lp(MP, WC));

        // ---- 开源 ----
        body.addView(drawerSection("开源"));
        LinearLayout openCard = drawerCard();
        openCard.setPadding(view.dp(2), view.dp(2), view.dp(2), view.dp(2));
        LinearLayout repoRow = view.hbox();
        repoRow.setGravity(Gravity.CENTER_VERTICAL);
        repoRow.setPadding(view.dp(12), view.dp(12), view.dp(12), view.dp(8));
        ImageView repoIcon = new ImageView(this);
        repoIcon.setImageResource(R.drawable.ic_source);
        repoIcon.setColorFilter(C_ACCENT);
        repoIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        repoIcon.setBackground(view.round(C_SEG, 10));
        repoIcon.setPadding(view.dp(8), view.dp(8), view.dp(8), view.dp(8));
        repoRow.addView(repoIcon, new LinearLayout.LayoutParams(view.dp(34), view.dp(34)));
        LinearLayout repoTexts = view.vbox();
        LinearLayout.LayoutParams rt = view.lp(0, WC, 1f);
        rt.leftMargin = view.dp(12);
        repoRow.addView(repoTexts, rt);
        repoTexts.addView(view.text("GitHub 仓库", 14, C_INK, true), view.lp(MP, WC));
        TextView repoUrl = view.text("github.com/shizuku-tools/ShizukuAuto", 11, C_MUTED, false);
        repoUrl.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams rulp = view.lp(MP, WC);
        rulp.topMargin = view.dp(2);
        repoTexts.addView(repoUrl, rulp);
        view.press(repoRow);
        repoRow.setOnClickListener(v -> openGithub());
        openCard.addView(repoRow, view.lp(MP, WC));

        LinearLayout openWrap = view.box(LinearLayout.VERTICAL);
        openWrap.setPadding(view.dp(10), 0, view.dp(10), view.dp(10));
        TextView openInfo = view.outlineButton("查看开源信息");
        openInfo.setTextSize(13);
        openInfo.setOnClickListener(v -> showOpenSourceInfo());
        openWrap.addView(openInfo, view.lp(MP, view.dp(40)));
        openCard.addView(openWrap, view.lp(MP, WC));
        body.addView(openCard, view.lp(MP, WC));

        // ---- 开发者（仅本机可见） ----
        if (DevFeedback.isDeveloper(this)) {
            body.addView(drawerSection("开发者"));
            LinearLayout devCard = drawerCard();
            devCard.setPadding(view.dp(2), view.dp(2), view.dp(2), view.dp(2));
            devCard.addView(drawerQuickRow(R.drawable.ic_tab_log, "用户适配反馈",
                    "其他用户提交的机型信息 · 仅本机可见", v -> {
                        hideDrawer();
                        showDeveloperFeedback();
                    }));
            body.addView(devCard, view.lp(MP, WC));
        }

        // ---- 设备 ----
        body.addView(drawerSection("设备"));
        LinearLayout infoGroup = drawerCard();
        infoGroup.setPadding(view.dp(2), view.dp(2), view.dp(2), view.dp(2));
        String[][] infos = {
                {"型号", Build.MODEL},
                {"系统", "Android " + Build.VERSION.RELEASE
                        + " (SDK " + Build.VERSION.SDK_INT + ")"},
                {"内核", System.getProperty("os.version", "未知")},
                {"架构", Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "未知"},
                {"包名", getPackageName()},
                {"补丁", PatchStore.appliedVersion(this) > 0
                        ? "v" + PatchStore.appliedVersion(this) : "无"},
                {"签名", "debug"}
        };
        for (int i = 0; i < infos.length; i++) {
            if (i > 0) infoGroup.addView(drawerSeparator(12));
            infoGroup.addView(drawerInfo(infos[i][0], infos[i][1]));
        }
        body.addView(infoGroup, view.lp(MP, WC));

        ScrollView scroller = new ScrollView(this);
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setClipToPadding(false);
        scroller.setFillViewport(false);
        scroller.addView(body, new FrameLayout.LayoutParams(MP, WC));
        drawerScroller = scroller;
        if (!still) {
            for (int i = 0; i < body.getChildCount(); i++) {
                View ch = body.getChildAt(i);
                ch.setAlpha(0f);
                ch.setTranslationY(view.dp(10));
                ch.animate().alpha(1f).translationY(0f)
                        .setStartDelay(110L + i * 36L).setDuration(280L)
                        .setInterpolator(new DecelerateInterpolator(1.6f)).start();
            }
        }
        panel.addView(scroller, view.lp(MP, 0, 1f));


        overlay.setOnTouchListener((v, e) -> {
            if (reduce) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    drawerDownX = e.getX();
                    drawerDownY = e.getY();
                    break;
                case MotionEvent.ACTION_UP:
                    float dx = e.getX() - drawerDownX;
                    float dy = Math.abs(e.getY() - drawerDownY);
                    if (dy < view.dp(48) && dx < -view.dp(60)) {
                        hideDrawer();
                        return true;
                    }
                    drawerDownX = -1f;
                    break;
            }
            return false;
        });

        overlay.addView(panel, new FrameLayout.LayoutParams(width, MP, Gravity.START));
        ViewGroup content = findViewById(android.R.id.content);
        content.addView(overlay, new FrameLayout.LayoutParams(MP, MP));
        if (still) {
            scrim.setAlpha(1f);
            panel.setTranslationX(0f);
        } else {
            panel.setTranslationX(-width);
            scrim.animate().alpha(1f).setDuration(220L).start();
            panel.animate().translationX(0f).setDuration(320L)
                    .setInterpolator(new DecelerateInterpolator(1.8f)).start();
        }
    }

    private LinearLayout drawerSection(String title) {
        LinearLayout row = view.hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = view.text(title, 12, C_TEXT2, true);
        t.setLetterSpacing(0.14f);
        row.addView(t, view.lp(WC, WC));
        View line = new View(this);
        line.setBackgroundColor(C_LINE);
        LinearLayout.LayoutParams llp = view.lp(0, Math.max(1, view.dp(1)), 1f);
        llp.leftMargin = view.dp(10);
        row.addView(line, llp);
        LinearLayout.LayoutParams rlp = view.lp(MP, WC);
        rlp.topMargin = view.dp(20);
        rlp.bottomMargin = view.dp(9);
        row.setLayoutParams(rlp);
        return row;
    }

    private LinearLayout drawerCard() {
        LinearLayout c = view.box(LinearLayout.VERTICAL);
        c.setBackground(view.outlined(view.round(C_CARD, 16), C_LINE, 1));
        return c;
    }

    private View drawerSeparator(int leftDp) {
        View v = new View(this);
        v.setBackgroundColor(C_LINE);
        LinearLayout.LayoutParams lp = view.lp(MP, Math.max(1, view.dp(1)));
        lp.leftMargin = view.dp(leftDp);
        lp.rightMargin = view.dp(12);
        v.setLayoutParams(lp);
        return v;
    }

    private LinearLayout drawerQuickRow(int iconRes, String title, String sub,
                                        View.OnClickListener click) {
        LinearLayout row = view.hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(view.dp(12), view.dp(10), view.dp(10), view.dp(10));
        GradientDrawable bg = view.round(0x00000000, 12);
        row.setBackground(bg);
        view.press(row, bg, 0x00000000, C_LINK_PRESS);

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(C_ACCENT);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setBackground(view.round(C_SEG, 10));
        icon.setPadding(view.dp(8), view.dp(8), view.dp(8), view.dp(8));
        row.addView(icon, new LinearLayout.LayoutParams(view.dp(34), view.dp(34)));

        LinearLayout texts = view.vbox();
        LinearLayout.LayoutParams tlp = view.lp(0, WC, 1f);
        tlp.leftMargin = view.dp(12);
        row.addView(texts, tlp);
        texts.addView(view.text(title, 14, C_INK, true), view.lp(MP, WC));
        TextView s = view.text(sub, 11, C_MUTED, false);
        LinearLayout.LayoutParams slp = view.lp(MP, WC);
        slp.topMargin = view.dp(2);
        texts.addView(s, slp);

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(C_MUTED);
        row.addView(chevron, view.lp(view.dp(18), view.dp(18)));

        row.setOnClickListener(click);
        return row;
    }

    private LinearLayout drawerInfo(String key, String value) {
        LinearLayout row = view.hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(view.dp(14), view.dp(9), view.dp(14), view.dp(9));
        TextView k = view.text(key, 12, C_MUTED, false);
        row.addView(k, view.lp(view.dp(50), WC));
        TextView v = view.text(value, 11, C_TEXT2, false);
        v.setTypeface(Typeface.MONOSPACE);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setGravity(Gravity.END);
        row.addView(v, view.lp(0, WC, 1f));
        return row;
    }

    private static String mb(long bytes) {
        return String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    private String updateBaseLine() {
        int patch = PatchStore.appliedVersion(this);
        String kind;
        try {
            kind = "内置 " + new java.net.URL(UpdateManager.builtinSource()).getHost();
        } catch (Exception e) {
            kind = "内置更新源";
        }
        String tail = patch > 0 ? "补丁 v" + patch : "整包更新";
        return "更新源：" + kind + " · " + tail;
    }

    private String progressLine() {
        long d = updateDownloaded, t = updateDownloadTotal;
        if (t > 0) {
            int pct = (int) Math.max(0, Math.min(100, d * 100 / t));
            return "正在下载 " + pct + "% · " + mb(d) + " / " + mb(t);
        }
        if (d >= 0) return "正在下载 " + mb(d) + "…";
        return "正在检查…";
    }

    private void applyDownloadProgress() {
        if (drawerUpdateState == null) return;
        long d = updateDownloaded, t = updateDownloadTotal;
        drawerUpdateState.setText(updateBaseLine() + "\n" + progressLine());
        if (drawerUpdateBar != null) {
            drawerUpdateBar.setVisibility(View.VISIBLE);
            if (t > 0) {
                drawerUpdateBar.setMoving(false);
                drawerUpdateBar.setProgressImmediate((float) d / (float) t);
            } else {
                drawerUpdateBar.setMoving(true);
            }
        }
    }

    private void refreshDrawerUpdateState() {
        if (drawerUpdateState == null) return;
        if (checkingUpdate) {
            if (updateDownloadTotal > 0 || updateDownloaded >= 0) {
                applyDownloadProgress();
            } else {
                drawerUpdateState.setText(updateBaseLine() + "\n正在检查…");
                if (drawerUpdateBar != null) drawerUpdateBar.setVisibility(View.GONE);
            }
            drawerUpdateButton.setEnabled(false);
            drawerUpdateButton.setAlpha(0.5f);
            return;
        }
        if (drawerUpdateBar != null) {
            drawerUpdateBar.setMoving(false);
            drawerUpdateBar.setVisibility(View.GONE);
        }
        drawerUpdateButton.setEnabled(true);
        drawerUpdateButton.setAlpha(1f);
        String base = updateBaseLine();
        SharedPreferences p = getSharedPreferences("shizukuauto", MODE_PRIVATE);
        String last = p.getString("update_last_msg", "");
        long at = p.getLong("update_last_time", 0);
        boolean lastOk = p.getBoolean("update_last_ok", false);
        if (last != null && !last.isEmpty()) {
            String when = "";
            if (at > 0) {
                java.util.Calendar c = java.util.Calendar.getInstance();
                c.setTimeInMillis(at);
                when = String.format(" · %02d:%02d", c.get(java.util.Calendar.HOUR_OF_DAY),
                        c.get(java.util.Calendar.MINUTE));
            }
            drawerUpdateState.setText(base + "\n上次检查：" + last + when);
            drawerUpdateState.setTextColor(lastOk ? C_OK : C_MUTED);
        } else {
            drawerUpdateState.setText(base + "\n尚未检查");
            drawerUpdateState.setTextColor(C_MUTED);
        }
    }

    private void checkUpdateFromDrawer() {
        if (drawerUpdateButton == null || checkingUpdate) return;
        long now = System.currentTimeMillis();
        if (now - lastDrawerCheckAt < 600L) return;
        lastDrawerCheckAt = now;
        if (!updateBusy.compareAndSet(false, true)) {
            drawerUpdateState.setText(updateBaseLine() + "\n正在检查…");
            return;
        }
        checkingUpdate = true;
        updateDownloaded = -1;
        updateDownloadTotal = -1;
        drawerUpdateState.setText(updateBaseLine() + "\n正在检查…");
        if (drawerUpdateBar != null) drawerUpdateBar.setVisibility(View.GONE);
        drawerUpdateButton.setEnabled(false);
        drawerUpdateButton.setAlpha(0.5f);
        final String source = UpdateManager.effectiveSource(this);
        new Thread(() -> {
            try { checkForUpdate(source); }
            finally { updateBusy.set(false); }
        }).start();
    }

    private void showOpenSourceInfo() {
        if (openSourceOverlay != null) return;
        final FrameLayout overlay = new FrameLayout(this);
        openSourceOverlay = overlay;
        overlay.setClickable(true);
        View scrim = new View(this);
        scrim.setBackgroundColor(0x99000000);
        scrim.setOnClickListener(v -> hideOpenSourceInfo());
        overlay.addView(scrim, new FrameLayout.LayoutParams(MP, MP));

        LinearLayout card = view.box(LinearLayout.VERTICAL);
        card.setBackground(view.outlined(view.round(C_CARD, 20), C_LINE, 1));
        card.setPadding(view.dp(18), view.dp(18), view.dp(18), view.dp(14));
        card.setClickable(true);

        card.addView(view.text("开源信息", 18, C_INK, true), view.lp(MP, WC));
        TextView sub = view.text("本应用使用的开源组件与许可证", 11, C_MUTED, false);
        LinearLayout.LayoutParams slp = view.lp(MP, WC);
        slp.topMargin = view.dp(4);
        card.addView(sub, slp);

        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout list = view.box(LinearLayout.VERTICAL);
        String[][] items = {
                {"Shizuku", "ADB / 特权 API 桥接", "Apache License 2.0"},
                {"DirtyWrap (CVE-2026-145930)", "本机漏洞激活", "GPL-2.0"},
                {"Android Open Source Project", "adb 与系统接口", "Apache License 2.0"},
                {"Abseil · Protocol Buffers · Brotli · LZ4 · Zstandard · fmt · libc++",
                        "内置原生依赖", "Apache-2.0 / BSD / MIT"}
        };
        for (int i = 0; i < items.length; i++) {
            if (i > 0) list.addView(drawerSeparator(0));
            LinearLayout row = view.box(LinearLayout.VERTICAL);
            row.setPadding(view.dp(4), view.dp(10), view.dp(4), view.dp(10));
            row.addView(view.text(items[i][0], 13, C_INK, true), view.lp(MP, WC));
            TextView desc = view.text(items[i][1], 11, C_MUTED, false);
            LinearLayout.LayoutParams dlp = view.lp(MP, WC);
            dlp.topMargin = view.dp(2);
            row.addView(desc, dlp);
            TextView lic = view.text(items[i][2], 11, C_TEXT2, false);
            lic.setTypeface(Typeface.MONOSPACE);
            LinearLayout.LayoutParams llp = view.lp(MP, WC);
            llp.topMargin = view.dp(4);
            row.addView(lic, llp);
            list.addView(row, view.lp(MP, WC));
        }
        sc.addView(list, new FrameLayout.LayoutParams(MP, WC));
        LinearLayout.LayoutParams sclp = view.lp(MP, WC);
        sclp.topMargin = view.dp(10);
        card.addView(sc, sclp);

        TextView close = view.outlineButton("关闭");
        close.setTextSize(13);
        close.setOnClickListener(v -> hideOpenSourceInfo());
        LinearLayout.LayoutParams clp = view.lp(MP, view.dp(42));
        clp.topMargin = view.dp(12);
        card.addView(close, clp);

        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(MP, WC, Gravity.CENTER);
        cl.leftMargin = view.dp(18);
        cl.rightMargin = view.dp(18);
        overlay.addView(card, cl);

        ViewGroup content = findViewById(android.R.id.content);
        content.addView(overlay, new FrameLayout.LayoutParams(MP, MP));
        if (!reducedMotion()) {
            overlay.setAlpha(0f);
            overlay.animate().alpha(1f).setDuration(180L).start();
        }
    }

    private void hideOpenSourceInfo() {
        if (openSourceOverlay == null) return;
        final FrameLayout overlay = openSourceOverlay;
        openSourceOverlay = null;
        ViewGroup content = findViewById(android.R.id.content);
        if (reducedMotion()) {
            content.removeView(overlay);
            return;
        }
        overlay.animate().alpha(0f).setDuration(140L)
                .withEndAction(() -> content.removeView(overlay)).start();
    }

    private String buildAdaptInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("【ShizukuAuto 适配反馈】\n");
        sb.append("应用版本: ").append(UpdateManager.currentVersionName(this))
                .append(" (").append(UpdateManager.currentVersionCode(this)).append(")\n");
        sb.append("机型: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        sb.append("系统: Android ").append(Build.VERSION.RELEASE)
                .append(", SDK ").append(Build.VERSION.SDK_INT).append("\n");
        sb.append("安全补丁: ").append(Build.VERSION.SECURITY_PATCH).append("\n");
        sb.append("内核: ").append(ExploitModules.kernelVersion()).append("\n");
        sb.append("架构: ").append(Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "?")
                .append("\n");
        sb.append("指纹: ").append(Build.FINGERPRINT).append("\n");
        sb.append("显示版本: ").append(Build.DISPLAY).append("\n");
        sb.append("无线调试入口: ")
                .append(ExploitModules.hasWirelessDebugging(this) ? "有" : "无").append("\n");
        ExploitModules.Module m = ExploitModules.matchKernel();
        sb.append("漏洞模块: ").append(m == null ? "未匹配" : m.name + " (" + m.kernelPrefix + ")")
                .append("\n");
        if (!lastExploitError.isEmpty()) {
            sb.append("激活错误: ").append(lastExploitError).append("\n");
        }
        if (!lastExploitOutput.isEmpty()) {
            String out = lastExploitOutput;
            if (out.length() > 800) out = out.substring(0, 800) + "…";
            sb.append("激活输出:\n").append(out).append("\n");
        }
        return sb.toString();
    }

    private void showAdaptFeedback() {
        if (adaptOverlay != null) return;
        final String info = buildAdaptInfo();
        final FrameLayout overlay = new FrameLayout(this);
        adaptOverlay = overlay;
        overlay.setClickable(true);
        View scrim = new View(this);
        scrim.setBackgroundColor(0x99000000);
        scrim.setOnClickListener(v -> hideAdaptFeedback());
        overlay.addView(scrim, new FrameLayout.LayoutParams(MP, MP));

        LinearLayout card = view.box(LinearLayout.VERTICAL);
        card.setBackground(view.outlined(view.round(C_CARD, 20), C_LINE, 1));
        card.setPadding(view.dp(18), view.dp(18), view.dp(18), view.dp(14));
        card.setClickable(true);

        card.addView(view.text("反馈适配", 18, C_INK, true), view.lp(MP, WC));
        TextView sub = view.text("把下面的机型信息直接发给开发者，用于添加对应的漏洞模块。", 11, C_MUTED, false);
        sub.setLineSpacing(0, 1.3f);
        LinearLayout.LayoutParams slp = view.lp(MP, WC);
        slp.topMargin = view.dp(4);
        card.addView(sub, slp);

        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        TextView infoView = view.text(info, 11, C_TEXT2, false);
        infoView.setTypeface(Typeface.MONOSPACE);
        infoView.setLineSpacing(0, 1.2f);
        sc.addView(infoView, new FrameLayout.LayoutParams(MP, WC));
        LinearLayout.LayoutParams sclp = view.lp(MP, WC);
        sclp.topMargin = view.dp(10);
        card.addView(sc, sclp);

        LinearLayout btns = view.hbox();
        TextView copy = view.outlineButton("复制信息");
        copy.setTextSize(13);
        copy.setOnClickListener(v -> {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("适配反馈", info));
                toast("已复制机型信息");
            } catch (Exception ignored) {
            }
        });
        LinearLayout.LayoutParams clp = view.lp(0, view.dp(42), 1f);
        btns.addView(copy, clp);

        final TextView send = view.primaryButton("直接发送");
        send.setTextSize(13);
        send.setOnClickListener(v -> {
            send.setEnabled(false);
            send.setText("正在发送…");
            submit(() -> {
                try {
                    DevFeedback.send(info);
                    ui.post(() -> {
                        toast("已发送给开发者");
                        hideAdaptFeedback();
                    });
                } catch (Exception e) {
                    ui.post(() -> {
                        send.setEnabled(true);
                        send.setText("直接发送");
                        toast("发送失败：" + e.getMessage() + "，可先复制信息");
                    });
                }
            });
        });
        LinearLayout.LayoutParams ilp = view.lp(0, view.dp(42), 1f);
        ilp.leftMargin = view.dp(8);
        btns.addView(send, ilp);
        LinearLayout.LayoutParams blp = view.lp(MP, WC);
        blp.topMargin = view.dp(12);
        card.addView(btns, blp);

        TextView close = view.outlineButton("关闭");
        close.setTextSize(13);
        close.setOnClickListener(v -> hideAdaptFeedback());
        LinearLayout.LayoutParams cl2 = view.lp(MP, view.dp(42));
        cl2.topMargin = view.dp(10);
        card.addView(close, cl2);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(MP, WC, Gravity.CENTER);
        cardLp.leftMargin = view.dp(18);
        cardLp.rightMargin = view.dp(18);
        overlay.addView(card, cardLp);

        ViewGroup content = findViewById(android.R.id.content);
        content.addView(overlay, new FrameLayout.LayoutParams(MP, MP));
        if (!reducedMotion()) {
            overlay.setAlpha(0f);
            overlay.animate().alpha(1f).setDuration(180L).start();
        }
    }

    private void hideAdaptFeedback() {
        if (adaptOverlay == null) return;
        final FrameLayout overlay = adaptOverlay;
        adaptOverlay = null;
        ViewGroup content = findViewById(android.R.id.content);
        if (reducedMotion()) {
            content.removeView(overlay);
            return;
        }
        overlay.animate().alpha(0f).setDuration(140L)
                .withEndAction(() -> content.removeView(overlay)).start();
    }

    private void loadDevState() {
        try {
            SharedPreferences sp = getSharedPreferences(DEV_STATE_PREFS, MODE_PRIVATE);
            devReadIds.clear();
            devDeletedIds.clear();
            Set<String> r = sp.getStringSet("read", null);
            Set<String> d = sp.getStringSet("deleted", null);
            if (r != null) devReadIds.addAll(r);
            if (d != null) devDeletedIds.addAll(d);
        } catch (Exception ignored) {
        }
    }

    private void saveDevState() {
        try {
            getSharedPreferences(DEV_STATE_PREFS, MODE_PRIVATE).edit()
                    .putStringSet("read", new HashSet<>(devReadIds))
                    .putStringSet("deleted", new HashSet<>(devDeletedIds))
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private void showDeveloperFeedback() {
        if (!DevFeedback.isDeveloper(this) || devOverlay != null) return;
        loadDevState();
        devSelectedIds.clear();
        devSelectMode = false;
        devSelBarShown = false;
        devAnimateList = true;
        devSwitchDx = 0;
        devTab = 0;
        devAllItems = new ArrayList<>();
        devVisibleItems = new ArrayList<>();
        devResetScroll = true;

        final FrameLayout overlay = new FrameLayout(this);
        devOverlay = overlay;
        overlay.setClickable(true);
        View scrim = new View(this);
        scrim.setBackgroundColor(0x99000000);
        scrim.setOnClickListener(v -> hideDevFeedback());
        overlay.addView(scrim, new FrameLayout.LayoutParams(MP, MP));

        LinearLayout card = view.box(LinearLayout.VERTICAL);
        devCard = card;
        card.setBackground(view.outlined(view.round(C_CARD, 20), C_LINE, 1));
        card.setPadding(view.dp(18), view.dp(18), view.dp(18), view.dp(14));
        card.setClickable(true);

        card.addView(view.text("用户适配反馈", 18, C_INK, true), view.lp(MP, WC));
        TextView sub = view.text("其他用户提交的机型信息 · 仅本机可见", 11, C_MUTED, false);
        LinearLayout.LayoutParams slp = view.lp(MP, WC);
        slp.topMargin = view.dp(4);
        card.addView(sub, slp);

        devStatus = view.text("正在获取…", 11, C_MUTED, false);
        LinearLayout.LayoutParams stlp = view.lp(MP, WC);
        stlp.topMargin = view.dp(10);
        card.addView(devStatus, stlp);

        LinearLayout tabs = view.hbox();
        devTabUnread = makeDevTab();
        devTabUnread.setOnClickListener(v -> switchDevTab(0));
        LinearLayout.LayoutParams tlp = view.lp(0, view.dp(38), 1f);
        tabs.addView(devTabUnread, tlp);
        devTabRead = makeDevTab();
        devTabRead.setOnClickListener(v -> switchDevTab(1));
        LinearLayout.LayoutParams trp = view.lp(0, view.dp(38), 1f);
        trp.leftMargin = view.dp(8);
        tabs.addView(devTabRead, trp);
        LinearLayout.LayoutParams tabsLp = view.lp(MP, WC);
        tabsLp.topMargin = view.dp(8);
        card.addView(tabs, tabsLp);

        LinearLayout selBar = view.hbox();
        devSelBar = selBar;
        devSelectAllBtn = view.outlineButton("全选");
        devSelectAllBtn.setTextSize(12);
        devSelectAllBtn.setOnClickListener(v -> toggleDevSelectAll());
        LinearLayout.LayoutParams salp = view.lp(0, view.dp(38), 1f);
        selBar.addView(devSelectAllBtn, salp);
        devDeleteSelectedBtn = view.outlineButton("删除所选");
        devDeleteSelectedBtn.setTextSize(12);
        devDeleteSelectedBtn.setOnClickListener(v -> deleteDevSelected());
        LinearLayout.LayoutParams dslp = view.lp(0, view.dp(38), 1f);
        dslp.leftMargin = view.dp(8);
        selBar.addView(devDeleteSelectedBtn, dslp);
        TextView cancelSel = view.outlineButton("取消");
        cancelSel.setTextSize(12);
        cancelSel.setOnClickListener(v -> exitDevSelectMode());
        LinearLayout.LayoutParams cslp = view.lp(0, view.dp(38), 0.8f);
        cslp.leftMargin = view.dp(8);
        selBar.addView(cancelSel, cslp);
        selBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams sblp = view.lp(MP, WC);
        sblp.topMargin = view.dp(8);
        card.addView(selBar, sblp);

        int screenH = getResources().getDisplayMetrics().heightPixels;
        int maxList = Math.min(view.dp(390), screenH - view.dp(320));
        maxList = Math.max(view.dp(160), maxList);
        MaxHeightScrollView sc = new MaxHeightScrollView(this);
        devScroll = sc;
        sc.setMaxHeight(maxList);
        sc.setVerticalScrollBarEnabled(true);
        sc.setScrollbarFadingEnabled(false);
        sc.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        devList = view.box(LinearLayout.VERTICAL);
        sc.addView(devList, new FrameLayout.LayoutParams(MP, WC));
        LinearLayout.LayoutParams sclp = view.lp(MP, WC);
        sclp.topMargin = view.dp(6);
        card.addView(sc, sclp);

        LinearLayout btns = view.hbox();
        TextView refresh = view.outlineButton("刷新");
        refresh.setTextSize(13);
        refresh.setOnClickListener(v -> loadDevFeedback());
        LinearLayout.LayoutParams rlp = view.lp(0, view.dp(42), 1f);
        btns.addView(refresh, rlp);
        TextView close = view.outlineButton("关闭");
        close.setTextSize(13);
        close.setOnClickListener(v -> hideDevFeedback());
        LinearLayout.LayoutParams clp = view.lp(0, view.dp(42), 1f);
        clp.leftMargin = view.dp(8);
        btns.addView(close, clp);
        LinearLayout.LayoutParams blp = view.lp(MP, WC);
        blp.topMargin = view.dp(10);
        card.addView(btns, blp);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(MP, WC, Gravity.CENTER);
        cardLp.leftMargin = view.dp(18);
        cardLp.rightMargin = view.dp(18);
        overlay.addView(card, cardLp);

        ViewGroup content = findViewById(android.R.id.content);
        content.addView(overlay, new FrameLayout.LayoutParams(MP, MP));
        if (!reducedMotion()) {
            overlay.setAlpha(0f);
            overlay.animate().alpha(1f).setDuration(220L).start();
            card.setTranslationY(view.dp(18));
            card.setAlpha(0.88f);
            card.animate().translationY(0f).alpha(1f)
                    .setDuration(320L)
                    .setInterpolator(new DecelerateInterpolator(1.8f))
                    .start();
        }
        updateDevSelectionUi();
        loadDevFeedback();
    }

    private void loadDevFeedback() {
        if (devStatus != null) devStatus.setText("正在获取…");
        if (devList != null) devList.removeAllViews();
        updateDevSelectionUi();
        submit(() -> {
            try {
                final java.util.List<DevFeedback.Item> items = DevFeedback.fetch();
                ui.post(() -> {
                    devAllItems = new ArrayList<>(items);
                    devSelectedIds.clear();
                    devSelectMode = false;
                    devAnimateList = true;
                    devSwitchDx = 0;
                    devResetScroll = true;
                    renderDevFeedback(devAllItems, null);
                });
            } catch (Exception e) {
                ui.post(() -> renderDevFeedback(null, e.getMessage()));
            }
        });
    }

    private TextView makeDevTab() {
        TextView t = view.text("", 12, C_TEXT2, true);
        t.setGravity(Gravity.CENTER);
        t.setClickable(true);
        t.setFocusable(true);
        view.press(t);
        return t;
    }

    private void updateDevTabUi() {
        if (devTabUnread == null || devTabRead == null) return;
        devTabUnread.setText("未读 " + devUnreadCount);
        devTabRead.setText("已读 " + devReadCount);
        devTabUnread.setBackground(view.round(devTab == 0 ? C_ACCENT : C_SOFT, 16));
        devTabRead.setBackground(view.round(devTab == 1 ? C_ACCENT : C_SOFT, 16));
        devTabUnread.setTextColor(devTab == 0 ? C_BG : C_TEXT2);
        devTabRead.setTextColor(devTab == 1 ? C_BG : C_TEXT2);
    }

    private void switchDevTab(int idx) {
        if (devTab == idx) return;
        int old = devTab;
        devTab = idx;
        devSelectMode = false;
        devSelectedIds.clear();
        devAnimateList = false;
        devSwitchDx = (idx > old ? 1 : -1) * view.dp(26);
        devResetScroll = true;
        renderDevFeedback(devAllItems, null);
    }

    private void addDevGroupHeader(String label, int count) {
        LinearLayout row = view.hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(view.dp(4), view.dp(12), view.dp(4), view.dp(4));
        row.addView(view.text(label, 12, C_TEXT2, true), view.lp(WC, WC));
        TextView c = view.text("  " + count, 12, C_ACCENT, true);
        c.setTypeface(Typeface.MONOSPACE);
        row.addView(c, view.lp(WC, WC));
        View line = new View(this);
        line.setBackgroundColor(C_LINE);
        LinearLayout.LayoutParams llp = view.lp(0, Math.max(1, view.dp(1)), 1f);
        llp.leftMargin = view.dp(10);
        row.addView(line, llp);
        devList.addView(row, view.lp(MP, WC));
    }

    private void addDevEmptyHint(String text) {
        TextView tv = view.text(text, 11, C_MUTED, false);
        tv.setPadding(view.dp(4), view.dp(10), view.dp(4), view.dp(10));
        devList.addView(tv, view.lp(MP, WC));
    }

    private void addDevItemRow(final DevFeedback.Item it, boolean isRead) {
        final LinearLayout row = view.box(LinearLayout.VERTICAL);
        row.setPadding(view.dp(4), view.dp(10), view.dp(4), view.dp(10));
        final String meta = it.state + " · " + it.created.replace("T", " ").replace("Z", "");
        final String fullText = it.title + "\n" + meta + "\n\n"
                + (it.body == null ? "" : it.body.trim());

        LinearLayout titleRow = view.hbox();
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        final boolean selected = devSelectedIds.contains(it.id);
        CheckBox cb = new CheckBox(this);
        cb.setButtonTintList(ColorStateList.valueOf(C_ACCENT));
        cb.setPadding(0, 0, 0, 0);
        cb.setMinimumWidth(0);
        cb.setMinimumHeight(0);
        cb.setChecked(selected);
        cb.setClickable(false);
        cb.setFocusable(false);
        cb.setVisibility(devSelectMode ? View.VISIBLE : View.GONE);
        titleRow.addView(cb, new LinearLayout.LayoutParams(view.dp(38), view.dp(38)));
        titleRow.addView(view.text(it.title, 13, C_INK, true), view.lp(0, WC, 1f));

        TextView copyBtn = makeDevMiniButton("复制", C_ACCENT);
        copyBtn.setOnClickListener(v -> {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("适配反馈", fullText));
                toast("已复制这条反馈");
            } catch (Exception ignored) {
            }
        });
        titleRow.addView(copyBtn);
        row.addView(titleRow, view.lp(MP, WC));

        LinearLayout metaRow = view.hbox();
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView metaView = view.text(meta, 10, C_MUTED, false);
        metaView.setTypeface(Typeface.MONOSPACE);
        metaRow.addView(metaView, view.lp(0, WC, 1f));
        TextView readBtn = makeDevMiniButton(isRead ? "标为未读" : "标为已读", C_ACCENT);
        readBtn.setOnClickListener(v -> toggleDevRead(it));
        metaRow.addView(readBtn);
        TextView delBtn = makeDevMiniButton("删除", 0xFFE06458);
        delBtn.setOnClickListener(v -> deleteDevItem(it));
        LinearLayout.LayoutParams dlp = view.lp(WC, WC);
        dlp.leftMargin = view.dp(6);
        metaRow.addView(delBtn, dlp);
        LinearLayout.LayoutParams mlp = view.lp(MP, WC);
        mlp.topMargin = view.dp(2);
        row.addView(metaRow, mlp);

        String body = it.body == null ? "" : it.body.trim();
        if (body.length() > 1500) body = body.substring(0, 1500) + "…";
        TextView bodyView = view.text(body, 11, C_TEXT2, false);
        bodyView.setTypeface(Typeface.MONOSPACE);
        bodyView.setLineSpacing(0, 1.2f);
        LinearLayout.LayoutParams blp = view.lp(MP, WC);
        blp.topMargin = view.dp(4);
        row.addView(bodyView, blp);

        if (devSelectMode && selected) {
            row.setBackground(view.round(C_SOFT, 12));
        }
        view.press(row);
        row.setOnClickListener(v -> {
            if (devSelectMode) {
                if (devSelectedIds.contains(it.id)) devSelectedIds.remove(it.id);
                else devSelectedIds.add(it.id);
                if (devSelectedIds.isEmpty()) devSelectMode = false;
                rerenderDevListKeepScroll();
                return;
            }
            if (it.url != null && !it.url.isEmpty()) {
                try {
                    Intent i2 = new Intent(Intent.ACTION_VIEW, Uri.parse(it.url));
                    i2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i2);
                } catch (Exception ignored) {
                }
            }
        });
        row.setOnLongClickListener(v -> {
            if (!devSelectMode) {
                devSelectMode = true;
                devSelectedIds.clear();
            }
            devSelectedIds.add(it.id);
            rerenderDevListKeepScroll();
            return true;
        });
        devList.addView(row, view.lp(MP, WC));
    }

    private TextView makeDevMiniButton(String label, int color) {
        TextView b = view.text(label, 11, color, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(view.outlined(view.round(C_SOFT, 14), C_LINE, 1));
        b.setPadding(view.dp(12), view.dp(6), view.dp(12), view.dp(6));
        b.setClickable(true);
        view.press(b);
        return b;
    }

    private void renderDevFeedback(java.util.List<DevFeedback.Item> items, String err) {
        if (devOverlay == null || devList == null || devStatus == null) return;
        devList.removeAllViews();
        if (err != null) {
            devStatus.setText("获取失败：" + (err == null ? "未知错误" : err));
            updateDevSelectionUi();
            return;
        }
        if (items == null) items = devAllItems;
        java.util.List<DevFeedback.Item> unread = new ArrayList<>();
        java.util.List<DevFeedback.Item> read = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            DevFeedback.Item it = items.get(i);
            if (it.id == null || it.id.isEmpty()) it.id = "x:" + it.title + i;
            if (devDeletedIds.contains(it.id)) continue;
            if (devReadIds.contains(it.id)) read.add(it);
            else unread.add(it);
        }

        int total = unread.size() + read.size();
        List<DevFeedback.Item> activeGroup = devTab == 0 ? unread : read;
        devVisibleItems = new ArrayList<>(activeGroup);
        Set<String> keep2 = new HashSet<>();
        for (DevFeedback.Item it : devVisibleItems) keep2.add(it.id);
        devSelectedIds.retainAll(keep2);
        devUnreadCount = unread.size();
        devReadCount = read.size();
        updateDevTabUi();
        if (total == 0) {
            devStatus.setText("还没有用户提交适配反馈");
            addDevEmptyHint("暂无反馈");
        } else {
            devStatus.setText("共 " + total + " 条 · 长按多选 · 上下滑动");
            String emptyText = devTab == 0 ? "没有未读反馈" : "没有已读反馈";
            if (devVisibleItems.isEmpty()) addDevEmptyHint(emptyText);
            else {
                for (int i = 0; i < devVisibleItems.size(); i++) {
                    if (i > 0) devList.addView(drawerSeparator(0));
                    addDevItemRow(devVisibleItems.get(i), devTab == 1);
                }
            }
        }
        updateDevSelectionUi();
        if (devResetScroll && devScroll != null) {
            devScroll.post(() -> devScroll.scrollTo(0, 0));
            devResetScroll = false;
        }
        if (devSwitchDx != 0) {
            final int dx = devSwitchDx;
            devSwitchDx = 0;
            if (devList != null) {
                if (reducedMotion()) {
                    devList.setAlpha(1f);
                    devList.setTranslationX(0f);
                } else {
                    devList.setAlpha(0f);
                    devList.setTranslationX(dx);
                    devList.animate().alpha(1f).translationX(0f)
                            .setDuration(280L)
                            .setInterpolator(new DecelerateInterpolator(1.8f))
                            .start();
                }
            }
        } else if (devAnimateList) {
            devAnimateList = false;
            if (!reducedMotion() && devList != null) {
                devList.post(this::animateDevListIn);
            }
        } else if (devList != null) {
            devList.setAlpha(1f);
            devList.setTranslationX(0f);
        }
    }

    private void animateDevSelBar() {
        if (devSelBar == null) return;
        boolean show = devSelectMode;
        if (show == devSelBarShown) return;
        devSelBarShown = show;
        if (reducedMotion()) {
            devSelBar.setVisibility(show ? View.VISIBLE : View.GONE);
            devSelBar.setAlpha(1f);
            devSelBar.setTranslationY(0f);
            return;
        }
        ViewGroup parent = devSelBar.getParent() instanceof ViewGroup
                ? (ViewGroup) devSelBar.getParent() : null;
        if (parent != null) {
            AutoTransition tr = new AutoTransition();
            tr.setDuration(220L);
            tr.setInterpolator(new DecelerateInterpolator(1.6f));
            TransitionManager.beginDelayedTransition(parent, tr);
        }
        devSelBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void animateDevListIn() {
        if (devList == null) return;
        int count = devList.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = devList.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(view.dp(10));
            child.animate().alpha(1f).translationY(0f)
                    .setDuration(320L)
                    .setStartDelay(Math.min(i, 8) * 20L)
                    .setInterpolator(new DecelerateInterpolator(2f))
                    .start();
        }
    }

    private void updateDevSelectionUi() {
        if (devSelectMode && devSelectedIds.isEmpty()) devSelectMode = false;
        animateDevSelBar();
        if (devDeleteSelectedBtn != null) {
            int n = devSelectedIds.size();
            devDeleteSelectedBtn.setText(n > 0 ? "删除所选 (" + n + ")" : "删除所选");
            devDeleteSelectedBtn.setEnabled(n > 0);
            devDeleteSelectedBtn.setAlpha(n > 0 ? 1f : 0.4f);
        }
        if (devSelectAllBtn != null) {
            boolean all = !devVisibleItems.isEmpty();
            for (DevFeedback.Item it : devVisibleItems) {
                if (!devSelectedIds.contains(it.id)) { all = false; break; }
            }
            devSelectAllBtn.setText(all ? "取消全选" : "全选");
            devSelectAllBtn.setEnabled(!devVisibleItems.isEmpty());
            devSelectAllBtn.setAlpha(devVisibleItems.isEmpty() ? 0.4f : 1f);
        }
    }

    private void exitDevSelectMode() {
        devSelectMode = false;
        devSelectedIds.clear();
        rerenderDevListKeepScroll();
    }

    private void rerenderDevListKeepScroll() {
        int y = devScroll == null ? 0 : devScroll.getScrollY();
        devResetScroll = false;
        renderDevFeedback(devAllItems, null);
        if (devScroll != null) devScroll.post(() -> devScroll.scrollTo(0, y));
        if (!reducedMotion() && devList != null) {
            devList.animate().cancel();
            devList.setAlpha(0.72f);
            devList.animate().alpha(1f).setDuration(210L)
                    .setInterpolator(new DecelerateInterpolator(1.8f)).start();
        }
    }

    private void toggleDevRead(DevFeedback.Item it) {
        if (devReadIds.contains(it.id)) devReadIds.remove(it.id);
        else devReadIds.add(it.id);
        saveDevState();
        rerenderDevListKeepScroll();
    }

    private void deleteDevItem(DevFeedback.Item it) {
        devDeletedIds.add(it.id);
        devSelectedIds.remove(it.id);
        if (devSelectMode && devSelectedIds.isEmpty()) devSelectMode = false;
        saveDevState();
        toast("已删除");
        rerenderDevListKeepScroll();
    }

    private void deleteDevSelected() {
        if (devSelectedIds.isEmpty()) return;
        devDeletedIds.addAll(devSelectedIds);
        devSelectedIds.clear();
        devSelectMode = false;
        saveDevState();
        toast("已删除所选");
        rerenderDevListKeepScroll();
    }

    private void toggleDevSelectAll() {
        boolean all = !devVisibleItems.isEmpty();
        for (DevFeedback.Item it : devVisibleItems) {
            if (!devSelectedIds.contains(it.id)) { all = false; break; }
        }
        if (all) devSelectedIds.clear();
        else for (DevFeedback.Item it : devVisibleItems) devSelectedIds.add(it.id);
        rerenderDevListKeepScroll();
    }

    private void hideDevFeedback() {
        if (devOverlay == null) return;
        final FrameLayout overlay = devOverlay;
        final LinearLayout card = devCard;
        devOverlay = null;
        devCard = null;
        devScroll = null;
        devSelBar = null;
        devSelectAllBtn = null;
        devDeleteSelectedBtn = null;
        devTabUnread = null;
        devTabRead = null;
        devSelectMode = false;
        devSelBarShown = false;
        devSelectedIds.clear();
        ViewGroup content = findViewById(android.R.id.content);
        if (reducedMotion()) {
            content.removeView(overlay);
            return;
        }
        if (card != null) {
            card.animate().alpha(0f).translationY(view.dp(10))
                    .setDuration(150L)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        }
        overlay.animate().alpha(0f).setDuration(160L)
                .withEndAction(() -> content.removeView(overlay)).start();
    }

    private static final String REPO_URL = "https://github.com/shizuku-tools/ShizukuAuto";

    private void openGithub() {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("GitHub", REPO_URL));
                toast("已复制 GitHub 地址");
            } catch (Exception ignored) {
            }
        }
    }

    private void copyVersionInfo() {
        String info = "ShizukuAuto " + UpdateManager.currentVersionName(this)
                + " (" + UpdateManager.currentVersionCode(this) + ")"
                + " · " + Build.MODEL
                + " · Android " + Build.VERSION.RELEASE
                + " · 内核 " + System.getProperty("os.version", "未知");
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("版本信息", info));
        } catch (Exception ignored) {
        }
    }

    private void hideDrawer() {
        if (!drawerOpen || drawerRoot == null) return;
        drawerOpen = false;
        final FrameLayout overlay = drawerRoot;
        drawerRoot = null;
        final ViewGroup content = findViewById(android.R.id.content);
        View panel = overlay.getChildAt(1);
        View scrim = overlay.getChildAt(0);
        if (reducedMotion()) {
            content.removeView(overlay);
            return;
        }
        panel.animate().translationX(-panel.getWidth()).setDuration(220L)
                .setInterpolator(new DecelerateInterpolator(1.4f)).start();
        scrim.animate().alpha(0f).setDuration(220L).start();
        overlay.animate().alpha(0f).setStartDelay(60L).setDuration(180L)
                .setListener(new AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(Animator a) {
                        content.removeView(overlay);
                    }
                }).start();
    }

    private void setupWindow() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(C_BG));
        w.setStatusBarColor(C_BG);
        w.setNavigationBarColor(C_BG);
        int flags = 0;
        if (!dark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags |= 0x10; // LIGHT_NAVIGATION_BAR
        }
        w.getDecorView().setSystemUiVisibility(flags);
    }

    private void buildHeader() {
        LinearLayout header = view.box(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(view.dp(12), view.dp(14), view.dp(18), view.dp(8));

        ImageView menu = new ImageView(this);
        menu.setImageResource(R.drawable.ic_menu);
        menu.setColorFilter(C_ACCENT);
        menu.setPadding(view.dp(6), view.dp(6), view.dp(10), view.dp(6));
        menu.setClickable(true);
        menu.setFocusable(true);
        menu.setContentDescription("打开菜单");
        view.press(menu);
        menu.setOnClickListener(v -> showDrawer());
        header.addView(menu, view.lp(WC, WC));

        TextView title = view.text("Shizuku 激活", 23, C_INK, true);
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        title.setLetterSpacing(0.01f);
        header.addView(title, view.lp(0, WC, 1f));

        root.addView(header, view.lp(MP, WC));
        header.setAlpha(0f);
        header.setTranslationY(-view.dp(8));
        header.animate().alpha(1f).translationY(0f).setDuration(300L)
                .setInterpolator(new DecelerateInterpolator(1.8f)).start();
    }

    private ScrollView buildMainTab() {
        LinearLayout col = view.vbox();
        ScrollView sv = view.wrapScroll(col);

        LinearLayout hero = view.newCard();
        hero.addView(view.label("服务状态"));

        heroPlate = view.box(LinearLayout.VERTICAL);
        heroPlate.setPadding(view.dp(16), view.dp(14), view.dp(16), view.dp(14));
        plateBg = view.round(C_SOFT, 12);
        plateBg.setStroke(Math.max(1, view.dp(1)), C_LINE);
        heroPlate.setBackground(plateBg);
        view.add(hero, heroPlate, 12);

        LinearLayout statusRow = view.box(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        statusDot = new View(this);
        statusDot.setBackground(view.oval(C_MUTED));
        LinearLayout.LayoutParams dlp = view.lp(view.dp(10), view.dp(10));
        dlp.rightMargin = view.dp(12);
        statusRow.addView(statusDot, dlp);

        statusBadge = view.text("未激活", 32, C_INK, true);
        statusBadge.setTypeface(Typeface.create("serif", Typeface.BOLD));
        statusBadge.setSingleLine(true);
        statusBadge.setOnClickListener(v -> refreshActivationStatus());
        statusRow.addView(statusBadge, view.lp(0, WC, 1f));
        heroPlate.addView(statusRow);

        heroSub = view.text("本机漏洞 / 无线调试 / USB 5555", 12, C_MUTED, false);
        view.add(heroPlate, heroSub, 4);

        portLine = view.text("", 11, C_MUTED, false);
        portLine.setTypeface(Typeface.MONOSPACE);
        view.add(heroPlate, portLine, 10);

        progressBar = new SmoothProgressView(this);
        progressBar.setColors(C_LINE, C_ACCENT);
        view.add(hero, progressBar, 16, 4);
        col.addView(hero);

        final ExploitModules.Module exploitModule = ExploitModules.matchKernel();
        final boolean wireless = ExploitModules.hasWirelessDebugging(this);
        final Ui.Section[] wifiSec = new Ui.Section[1];

        LinearLayout vulnCard = view.newCard();
        vulnCard.addView(view.panelHead("01", "激活 Shizuku"));
        String kernel = ExploitModules.kernelVersion();
        String pathLine = "漏洞模块：" + (exploitModule != null
                ? exploitModule.name + "（" + exploitModule.kernelPrefix + "）" : "未匹配")
                + " · 无线调试：" + (wireless ? "可用" : "无入口")
                + " · USB 5555：手动";
        String desc = "Android " + Build.VERSION.RELEASE + " · 内核 " + kernel + "\n" + pathLine;
        if (exploitModule != null) {
            desc += "\n" + exploitModule.name + "：" + exploitModule.desc + "。重启后失效。";
        } else if (wireless) {
            desc += "\n使用下面的无线调试配对启动。";
        } else {
            desc += "\n请用下面的 USB 5555 或手动启动 Shizuku。";
        }
        TextView vulnDesc = view.text(desc, 12, C_TEXT2, false);
        vulnDesc.setLineSpacing(0, 1.35f);
        view.add(vulnCard, vulnDesc, 10);

        exploitBtn = view.primaryButton(exploitModule != null ? "开始激活"
                : (wireless ? "去无线调试" : "反馈适配"));
        LinearLayout.LayoutParams vblp = view.lp(MP, view.dp(52));
        vblp.topMargin = view.dp(16);
        exploitBtn.setOnClickListener(v -> {
            if (exploitModule != null) {
                startExploitActivation(exploitModule);
                return;
            }
            if (wireless) {
                if (wifiSec[0] != null && !wifiSec[0].expanded) wifiSec[0].toggle();
                openWirelessDebugging();
                return;
            }
            showAdaptFeedback();
        });
        vulnCard.addView(exploitBtn, vblp);

        TextView vulnHint = view.text(exploitModule != null
                        ? "第一次会弹 USB 调试授权，勾“始终允许”。"
                        : (wireless ? "无线调试入口在系统设置里，配对码以弹窗为准。"
                        : "没有可用的激活方式。点“反馈适配”把机型信息发给开发者。"),
                11, C_MUTED, false);
        view.add(vulnCard, vulnHint, 10);

        adaptBtn = view.outlineButton("反馈适配");
        adaptBtn.setTextSize(13);
        adaptBtn.setOnClickListener(v -> showAdaptFeedback());
        LinearLayout.LayoutParams ablp = view.lp(MP, view.dp(42));
        ablp.topMargin = view.dp(10);
        adaptBtn.setVisibility(!wireless && exploitModule != null ? View.VISIBLE : View.GONE);
        vulnCard.addView(adaptBtn, ablp);
        col.addView(vulnCard);

        wifiSec[0] = new Ui.Section(view, "02", "无线 / USB 调试",
                "配对码、仅启动、USB 5555", "wifi", false, view -> wifiSec[0].toggle());
        LinearLayout card = wifiSec[0].body;
        TextView hwNote = view.text(wireless
                        ? "无线调试入口可用；没有的话用 USB 5555。"
                        : "这台设备没有无线调试入口，可用上面的漏洞或 USB 5555。",
                11, C_MUTED, false);
        hwNote.setLineSpacing(0, 1.3f);
        view.add(card, hwNote, 12);

        card.addView(view.fieldLabel("激活方式"));
        final Ui.Segmented modes = view.new Segmented(new String[]{"配对并启动", "仅启动", "USB 5555"},
                idx -> {
                        mode = idx;
                        if (discoverMode == 0 && mode == 2) {
                            stopDiscovery();
                        } else if (discoverMode == 0 && mode != 2) {
                            startDiscovery();
                        }
                        updateFieldVisibility();
                    });
        card.addView(modes, view.segLp());

        modeHint = view.text("", 12, C_MUTED, false);
        modeHint.setLineSpacing(0, 1.3f);
        view.add(card, modeHint, 10);

        card.addView(view.fieldLabel("端口发现"));
        final Ui.Segmented discovery = view.new Segmented(new String[]{"自动发现", "手动端口"},
                idx -> {
                        discoverMode = idx;
                        if (discoverMode == 0) {
                            if (mode != 2) startDiscovery();
                        } else {
                            stopDiscovery();
                        }
                        updateFieldVisibility();
                    });
        card.addView(discovery, view.segLp());

        portSummary = view.text("", 12, C_MUTED, false);
        portSummary.setTypeface(Typeface.MONOSPACE);
        portSummary.setLineSpacing(0, 1.3f);
        view.add(card, portSummary, 10);

        codeEt = view.input("6 位配对码", 6, true);
        codeEt.setTextSize(20);
        codeEt.setLetterSpacing(0.35f);
        codeEt.setTypeface(Typeface.MONOSPACE);
        codeBlock = view.fieldBlock("配对码", codeEt);
        view.add(card, codeBlock, 16);

        pairPortEt = view.input("配对弹窗里的端口", 5, true);
        connectPortEt = view.input("无线调试页里的端口", 5, true);
        manualBox = view.box(LinearLayout.VERTICAL);
        pairPortBlock = view.fieldBlock("配对端口", pairPortEt);
        connectPortBlock = view.fieldBlock("连接端口", connectPortEt);
        view.add(manualBox, pairPortBlock, 16);
        view.add(manualBox, connectPortBlock, 12);
        card.addView(manualBox, view.lp(MP, WC));

        activateBtn = view.outlineButton("开始配对并启动");
        LinearLayout.LayoutParams abl = view.lp(MP, view.dp(52));
        abl.topMargin = view.dp(20);
        activateBtn.setOnClickListener(v -> startActivation());
        card.addView(activateBtn, abl);
        col.addView(wifiSec[0].card);

        updateFieldVisibility();
        applyPlate(false);
        return sv;
    }

    private ScrollView buildSilentTab() {
        LinearLayout col = view.vbox();
        ScrollView sv = view.wrapScroll(col);

        LinearLayout stateCard = view.newCard();
        stateCard.addView(view.label("静默安装"));

        LinearLayout heroRow = view.box(LinearLayout.HORIZONTAL);
        heroRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hrlp = view.lp(MP, WC);
        hrlp.topMargin = view.dp(10);
        heroRow.setLayoutParams(hrlp);

        silentIcon = new ImageView(this);
        silentIcon.setImageResource(R.drawable.ic_tab_install);
        silentIcon.setColorFilter(C_MUTED);
        LinearLayout.LayoutParams silp0 = view.lp(view.dp(20), view.dp(20));
        silp0.rightMargin = view.dp(10);
        heroRow.addView(silentIcon, silp0);

        silentBadge = view.text("服务关闭", 30, C_INK, true);
        silentBadge.setTypeface(Typeface.create("serif", Typeface.BOLD));
        heroRow.addView(silentBadge, view.lp(0, WC, 1f));
        stateCard.addView(heroRow);

        silentProgress = new SmoothProgressView(this);
        silentProgress.setColors(C_LINE, C_ACCENT);
        view.add(stateCard, silentProgress, 14, 4);

        silentStateView = view.text("", 12, C_TEXT2, false);
        silentStateView.setLineSpacing(0, 1.45f);
        silentStateView.setTypeface(Typeface.MONOSPACE);
        view.add(stateCard, silentStateView, 14);

        silentInstallBtn = view.primaryButton("选 APK 安装");
        LinearLayout.LayoutParams silp = view.lp(MP, view.dp(52));
        silp.topMargin = view.dp(16);
        silentInstallBtn.setOnClickListener(v -> pickApk());
        stateCard.addView(silentInstallBtn, silp);

        stateCard.addView(view.fieldLabel("放行模式"));
        final Ui.Segmented modes = view.new Segmented(new String[]{"关闭", "白名单", "全部允许"},
                idx -> {
                        SilentInstallService.setMode(MainActivity.this, idx);
                        refreshSilentUi();
                    });
        modes.select(SilentInstallService.getMode(this), false);
        stateCard.addView(modes, view.segLp());
        col.addView(stateCard);

        LinearLayout allowCard = view.newCard();
        allowCard.addView(view.panelHead("02", "白名单"));
        TextView allowHint = view.text("每行一个包名。只有名单里的 App 能调用，"
                + "其他调用会记到待审里。", 12, C_MUTED, false);
        allowHint.setLineSpacing(0, 1.35f);
        view.add(allowCard, allowHint, 8);

        allowEt = view.input("包名（可多行）", 4000, false);
        allowEt.setSingleLine(false);
        allowEt.setMinLines(3);
        allowEt.setGravity(Gravity.TOP | Gravity.START);
        allowEt.setTypeface(Typeface.MONOSPACE);
        allowEt.setPadding(view.dp(14), view.dp(12), view.dp(14), view.dp(12));
        allowEt.setText(SilentInstallService.getAllowText(this));
        view.add(allowCard, allowEt, 14);

        TextView saveBtn = view.outlineButton("保存白名单");
        LinearLayout.LayoutParams sblp = view.lp(MP, view.dp(50));
        sblp.topMargin = view.dp(14);
        saveBtn.setOnClickListener((v) -> {
                SilentInstallService.setAllow(MainActivity.this,
                        allowEt.getText().toString());
                allowEt.setText(SilentInstallService.getAllowText(MainActivity.this));
                toast("已保存");
                refreshSilentUi();
            });
        allowCard.addView(saveBtn, sblp);
        col.addView(allowCard);

        Ui.Section[] pendingSec = new Ui.Section[1];
        pendingSec[0] = new Ui.Section(view, "03", "待审调用",
                "被拒绝的调用", "silent_pending", false, view -> pendingSec[0].toggle());
        LinearLayout pendingCard = pendingSec[0].body;
        pendingView = view.text("", 12, C_TEXT2, false);
        pendingView.setLineSpacing(0, 1.4f);
        pendingView.setTypeface(Typeface.MONOSPACE);
        view.add(pendingCard, pendingView, 10);

        LinearLayout clearPendingBtn = view.linkRow("清空", (v) -> {
                SilentInstallService.clearPending(MainActivity.this);
                refreshSilentUi();
            });
        pendingCard.addView(clearPendingBtn);
        col.addView(pendingSec[0].card);

        Ui.Section[] lastSec = new Ui.Section[1];
        lastSec[0] = new Ui.Section(view, "04", "最近一次结果",
                "上次安装的输出", "silent_last", false, view -> lastSec[0].toggle());
        LinearLayout lastCard = lastSec[0].body;
        silentLastView = view.text("", 12, C_TEXT2, false);
        silentLastView.setTypeface(Typeface.MONOSPACE);
        silentLastView.setLineSpacing(0, 1.4f);
        silentLastView.setTextIsSelectable(true);
        view.add(lastCard, silentLastView, 10);
        col.addView(lastSec[0].card);

        Ui.Section[] apiSec = new Ui.Section[1];
        apiSec[0] = new Ui.Section(view, "05", "接口说明",
                "action、AIDL 与返回码", "silent_api", false, view -> apiSec[0].toggle());
        LinearLayout apiCard = apiSec[0].body;
        view.addNote(apiCard, "action：com.dsh.shizukuauto.action.SILENT_INSTALL");
        view.addNote(apiCard, "AIDL：com.dsh.shizukuauto.IInstallService");
        view.addNote(apiCard, "方法：install(path, replace, requester) / installFd(fd, replace, requester) / uninstall(pkg, requester)");
        view.addNote(apiCard, "installFd 传 fd，不用给对方文件路径。");
        view.addNote(apiCard, "返回值：0 成功，1 失败，2 未就绪，3 被拒绝，4 请求不合法。");
        col.addView(apiSec[0].card);

        return sv;
    }

    private void refreshSilentUi() {
        if (silentStateView == null) return;
        int mode = SilentInstallService.getMode(this);
        boolean port = AutoStarter.portOpen(5555);
        String modeName = mode == SilentInstallService.MODE_ALL ? "全部允许"
                : mode == SilentInstallService.MODE_WHITELIST ? "白名单" : "关闭";
        silentStateView.setText("服务状态：" + (mode == 0 ? "已关闭（全部拒绝）" : "已开启")
                + "\n放行模式：" + modeName
                + "\nADB 5555：" + (port ? "已开启" : "未开启（先去激活）")
                + "\n白名单：" + SilentInstallService.getAllow(this).size() + " 个");
        if (silentBadge != null) {
            boolean ready = port && mode != 0;
            silentBadge.setText(ready ? "静默安装就绪" : "服务关闭");
            silentBadge.setTextColor(ready ? C_OK : C_MUTED);
            
        }
        if (silentProgress != null && !silentBusy) {
            silentProgress.setMoving(false);
            silentProgress.setProgressImmediate(port && mode != 0 ? 1f : 0f);
        }
        if (silentIcon != null && !reducedMotion()) {
            silentIcon.animate().cancel();
            silentIcon.setRotation(0f);
            silentIcon.animate().rotation(360f).setDuration(700L)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        }
        if (silentLastView != null) {
            String last = SilentInstallService.getLast(this);
            silentLastView.setText(last.isEmpty() ? "（暂无）" : last);
        }
        if (pendingView != null) {
            java.util.Set<String> p = SilentInstallService.getPending(this);
            if (p.isEmpty()) {
                pendingView.setText("（暂无）");
            } else {
                StringBuilder sb = new StringBuilder();
                for (String pkg : p) sb.append("· ").append(pkg).append("\n");
                pendingView.setText(sb.toString());
            }
        }
    }

    private void pickApk() {
        if (silentBusy) return;
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("application/vnd.android.package-archive");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(Intent.createChooser(i, "选择 APK"), REQ_PICK_APK);
        } catch (Exception e) {
            toast("无法打开文件选择器：" + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_APK || resultCode != RESULT_OK || data == null
                || data.getData() == null) {
            return;
        }
        final android.net.Uri uri = data.getData();
        installFromUri(uri);
    }

    private void installFromUri(final android.net.Uri uri) {
        if (silentBusy) return;
        silentBusy = true;
        setStatus("正在安装…");
        log("开始安装：" + uri);
        if (silentProgress != null) silentProgress.setMoving(true);
        if (silentBadge != null) {
            silentBadge.setText("安装中…");
            silentBadge.setTextColor(C_ACCENT);
            
        }
        submit(() -> {
                File dest = null;
                try {
                    File dir = new File(getCacheDir(), "silent");
                    if (!dir.exists()) dir.mkdirs();
                    dest = new File(dir, "picked_" + System.currentTimeMillis() + ".apk");
                    java.io.InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) throw new Exception("无法读取所选文件");
                    java.io.FileOutputStream out = new java.io.FileOutputStream(dest);
                    try {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
                        out.flush();
                    } finally {
                        try { out.close(); } catch (Exception ignored) { }
                        try { in.close(); } catch (Exception ignored) { }
                    }
                    int r = SilentInstallService.installApk(MainActivity.this, dest, true, "self");
                    log("安装结果：code=" + r + "\n" + SilentInstallService.getLast(MainActivity.this));
                    animateSilentResult(r == SilentInstallService.OK);
                    refreshSilentUi();
                } catch (Exception e) {
                    log("安装失败：" + e.getMessage());
                    animateSilentResult(false);
                } finally {
                    if (dest != null) {
                        try { dest.delete(); } catch (Exception ignored) { }
                    }
                    silentBusy = false;
                }
            });
    }

    /** 结果动效：成功绿色对勾弹入，失败轻微抖动。 */
    private void animateSilentResult(final boolean ok) {
        if (ui == null) return;
        ui.post(() -> {
                if (silentProgress != null) {
                    silentProgress.setMoving(false);
                    silentProgress.setProgressSmooth(ok ? 1f : 0f);
                }
                if (silentBadge != null) {
                    silentBadge.setText(ok ? "安装成功" : "安装失败");
                    silentBadge.setTextColor(ok ? C_OK : C_ERR);
                    silentBadge.animate().cancel();
                    if (reducedMotion()) return;
                    if (ok) {
                        silentBadge.setScaleX(0.8f);
                        silentBadge.setScaleY(0.8f);
                        silentBadge.animate().scaleX(1f).scaleY(1f)
                                .setDuration(320L)
                                .setInterpolator(new OvershootInterpolator(1.8f)).start();
                    } else {
                        final float d = view.dp(5);
                        silentBadge.animate().translationX(-d).setDuration(60L)
                                .withEndAction(() -> {
                                    silentBadge.animate().translationX(d).setDuration(60L)
                                        .withEndAction(() -> {
                                            silentBadge.animate().translationX(-d/2).setDuration(60L)
                                                .withEndAction(() -> {
                                                    silentBadge.animate().translationX(0f).setDuration(60L).start();
                                                }).start();
                                        }).start();
                                }).start();
                    }
                }
            });
    }

    private ScrollView buildHelpTab() {
        LinearLayout col = view.vbox();
        ScrollView sv = view.wrapScroll(col);

        LinearLayout steps = view.newCard();
        steps.addView(view.panelHead("01", "操作步骤"));
        view.addStep(steps, 1, "连接 Wi-Fi（无线调试需要）");
        view.addStep(steps, 2, "开发者选项 → 无线调试");
        view.addStep(steps, 3, "点“使用配对码配对设备”，记下 6 位码和端口");
        view.addStep(steps, 4, "回来填码，点开始配对");
        col.addView(steps);

        Ui.Section[] notesSec = new Ui.Section[1];
        notesSec[0] = new Ui.Section(view, "02", "注意事项",
                "使用前提与限制", "help_notes", false, view -> notesSec[0].toggle());
        LinearLayout notes = notesSec[0].body;
        view.addNote(notes, "无线模式要开无线调试；漏洞模式不用。");
        view.addNote(notes, "漏洞模块只匹配已注册的内核，重启失效。");
        view.addNote(notes, "重启没自启，就在“应用启动管理”里允许自启动。");
        view.addNote(notes, "打开 App 会检测 5555，没跑就自动拉起。");
        view.addNote(notes, "激活后会自动打开一次 Shizuku。");
        view.addNote(notes, "开机自启后会打开一次 Shizuku。");
        view.addNote(notes, "找不到端口就改成手动填。");
        view.addNote(notes, "没有 start.sh 时用 libshizuku.so 启动。");
        view.addNote(notes, "部分机型没有无线调试入口，用 USB 5555 或漏洞模式。");
        view.addNote(notes, "先装 Shizuku；旧版要打开一次生成 start.sh。");
        view.addNote(notes, "首次连接弹 USB 授权，勾“始终允许”。");
        col.addView(notesSec[0].card);

        Ui.Section[] moreSec = new Ui.Section[1];
        moreSec[0] = new Ui.Section(view, "03", "快捷入口",
                "无线调试设置、Shizuku", "help_quick", false, view -> moreSec[0].toggle());
        LinearLayout more = moreSec[0].body;
        LinearLayout moreList = view.box(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mllp = view.lp(MP, WC);
        mllp.topMargin = view.dp(4);
        moreList.addView(view.linkRow("打开无线调试设置", (v) -> {
                openWirelessDebugging();
            }));
        moreList.addView(view.linkRow("打开 Shizuku", (v) -> {
                openShizuku();
            }));
        more.addView(moreList, mllp);
        col.addView(moreSec[0].card);

        return sv;
    }

    private ScrollView buildLogTab() {
        LinearLayout col = view.vbox();
        ScrollView sv = view.wrapScroll(col);
        logScroll = sv;

        LinearLayout card = view.newCard();
        card.addView(view.panelHead("01", "运行日志"));

        logText = new TextView(this);
        logText.setTextSize(12);
        logText.setTextColor(C_TEXT2);
        logText.setTypeface(Typeface.MONOSPACE);
        logText.setLineSpacing(view.dp(3), 1.0f);
        logText.setTextIsSelectable(true);
        logText.setText("等待操作…\n");
        view.add(card, logText, 12);

        LinearLayout btnRow = view.box(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brlp = view.lp(MP, view.dp(46));
        brlp.topMargin = view.dp(18);
        btnRow.setLayoutParams(brlp);

        TextView copyBtn = view.outlineButton("复制");
        copyBtn.setTextSize(14);
        copyBtn.setOnClickListener((v) -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Shizuku 日志",
                            logText.getText().toString()));
                    toast("已复制");
                }
            });
        LinearLayout.LayoutParams cblp = view.lp(0, MP, 1f);
        btnRow.addView(copyBtn, cblp);

        TextView clearBtn = view.outlineButton("清空");
        clearBtn.setTextSize(14);
        clearBtn.setOnClickListener((v) -> {
                logText.setText("");
            });
        LinearLayout.LayoutParams clrlp = view.lp(0, MP, 1f);
        clrlp.leftMargin = view.dp(10);
        btnRow.addView(clearBtn, clrlp);

        card.addView(btnRow);
        col.addView(card);
        return sv;
    }

    private void buildBottomNav() {
        bottomTabBar = new BottomTabBar(this,
                new int[]{
                        R.drawable.ic_tab_start,
                        R.drawable.ic_tab_install,
                        R.drawable.ic_tab_help,
                        R.drawable.ic_tab_log
                },
                new String[]{"激活", "静默", "说明", "日志"},
                C_ACCENT, C_ACCENT2, C_ON_ACCENT, C_CARD, C_INK, C_MUTED,
                new BottomTabBar.OnTabSelected() {
                    @Override public void onTabSelected(int index) {
                        showTab(index);
                    }
                });
        bottomTabBar.recolor(C_ACCENT, C_MUTED, C_CARD,
                new int[]{R.drawable.ic_tab_start, R.drawable.ic_tab_install,
                        R.drawable.ic_tab_help, R.drawable.ic_tab_log});
        bottomTabBar.setLineColor(C_LINE);
        root.addView(bottomTabBar, view.lp(MP, WC));
        bottomTabBar.post(() -> {
                // 用资源里的导航栏高度，并限幅，避免个别 ROM 的 insets 异常值把底栏撑高。
                int nav = 0;
                int id = getResources().getIdentifier(
                        "navigation_bar_height", "dimen", "android");
                if (id > 0) nav = getResources().getDimensionPixelSize(id);
                if (nav <= 0) nav = view.dp(40);
                nav = Math.min(nav, view.dp(56));
                bottomTabBar.setNavInset(nav);
            });
    }

    private boolean reducedMotion() {
        return Settings.Global.getFloat(getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
    }

    private ScrollView makeTab(int i) {
        switch (i) {
            case 1: return buildSilentTab();
            case 2: return buildHelpTab();
            case 3: return buildLogTab();
            default: return buildMainTab();
        }
    }

    private void warmTabs() {
        for (int i = 1; i < tabs.length; i++) {
            if (tabs[i] == null) {
                tabs[i] = makeTab(i);
                holder.addView(tabs[i], new FrameLayout.LayoutParams(MP, MP));
                tabs[i].setVisibility(View.GONE);
            }
        }
        refreshSilentUi();
    }

    private void showTab(int idx) {
        if (idx < 0 || idx >= tabs.length) return;
        if (tabs[idx] == null) {
            tabs[idx] = makeTab(idx);
            holder.addView(tabs[idx], new FrameLayout.LayoutParams(MP, MP));
        }
        if (idx == currentTab) {
            if (bottomTabBar != null && bottomTabBar.getSelectedIndex() != idx) {
                bottomTabBar.select(idx, false);
            }
            return;
        }
        int old = currentTab;
        currentTab = idx;
        int token = ++tabAnimToken;
        for (ScrollView t : tabs) {
            if (t == null) continue;
            t.animate().cancel();
            t.setTranslationX(0f);
            t.setAlpha(1f);
        }
        ScrollView incoming = tabs[idx];
        incoming.setVisibility(View.VISIBLE);
        incoming.bringToFront();
        view.animateTabContent(incoming);
        boolean reduce = reducedMotion();
        if (old < 0 || reduce || tabs[old] == null) {
            for (int i = 0; i < tabs.length; i++) {
                if (tabs[i] != null) tabs[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            }
        } else {
            ScrollView outgoing = tabs[old];
            incoming.setAlpha(0f);
            incoming.animate().alpha(1f).setDuration(200L)
                    .setInterpolator(new DecelerateInterpolator(1.4f)).start();
            outgoing.animate().alpha(0f).setDuration(140L)
                    .setInterpolator(new DecelerateInterpolator(1.4f))
                    .setListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator a) {
                            if (token != tabAnimToken) return;
                            for (int i = 0; i < tabs.length; i++) {
                                if (tabs[i] == null) continue;
                                tabs[i].setAlpha(1f);
                                tabs[i].setVisibility(i == currentTab ? View.VISIBLE : View.GONE);
                            }
                        }
                    }).start();
        }
        if (bottomTabBar != null && bottomTabBar.getSelectedIndex() != idx) {
            bottomTabBar.select(idx, false);
        }
        if (idx == 3 && logScroll != null) {
            logScroll.postDelayed(() -> logScroll.fullScroll(View.FOCUS_DOWN), 280);
        }
    }

    private void updateFieldVisibility() {
        if (codeBlock == null) return;
        boolean manual = discoverMode == 1;
        boolean usb = mode == 2;
        boolean changed = (codeBlock.getVisibility() == View.VISIBLE) != (mode == 0)
                || (manualBox.getVisibility() == View.VISIBLE) != (manual && !usb)
                || (portSummary.getVisibility() == View.VISIBLE) != (manual || usb ? false : true);
        if (changed && !reducedMotion()) {
            AutoTransition tr = new AutoTransition();
            tr.setDuration(220L);
            TransitionManager.beginDelayedTransition((ViewGroup) codeBlock.getParent(), tr);
        }
        codeBlock.setVisibility(mode == 0 ? View.VISIBLE : View.GONE);
        manualBox.setVisibility(manual && !usb ? View.VISIBLE : View.GONE);
        pairPortBlock.setVisibility(mode == 0 ? View.VISIBLE : View.GONE);
        portSummary.setVisibility(manual || usb ? View.GONE : View.VISIBLE);
        if (usb) {
            modeHint.setText("需要先执行过 adb tcpip 5555；连接时允许 USB 调试");
        } else if (mode == 0) {
            modeHint.setText("先打开无线调试，再点“使用配对码配对设备”");
        } else {
            modeHint.setText("已配对过、无线调试开着就能用；重启要重新配对");
        }
        activateBtn.setText(usb ? "连接 5555 并启动"
                : (mode == 0 ? "开始配对并启动" : "重新连接并启动"));
        updatePortSummary();
    }

    private void updatePortSummary() {
        if (portSummary == null) return;
        int p = pairPort.get();
        int c = connectPort.get();
        if (mode == 0) {
            portSummary.setText("自动发现：配对端口 " + (p > 0 ? String.valueOf(p) : "…")
                    + " · 连接端口 " + (c > 0 ? String.valueOf(c) : "…"));
        } else {
            portSummary.setText("自动发现：连接端口 " + (c > 0 ? String.valueOf(c) : "…"));
        }
    }

    private void startActivation() {
        if (running) return;
        final int m = mode;
        final int dm = discoverMode;
        final String code = codeEt.getText().toString().trim();
        final int manualPair = (dm == 1) ? parseInt(pairPortEt.getText().toString()) : 0;
        final int manualConnect = (dm == 1) ? parseInt(connectPortEt.getText().toString()) : 0;

        if (m == 0 && !code.matches("\\d{6}")) {
            toast("请输入 6 位配对码");
            return;
        }
        if (dm == 1 && m != 2) {
            if (m == 0 && manualPair <= 0) {
                toast("请填写配对端口");
                return;
            }
            if (manualConnect <= 0) {
                toast("请填写连接端口");
                return;
            }
        }

        running = true;
        animateBusy(activateBtn, false);
        animateBusy(exploitBtn, false);
        setStatus("正在执行…");
        log("开始激活（" + (m == 0 ? "配对并启动" : "仅启动") + "）");
        startProgress();

        submit(() -> {
                try {
                    int pair = manualPair;
                    int conn = (m == 2) ? 5555 : manualConnect;
                    if (dm == 0 && m != 2) {
                        if (m == 0 && pair <= 0) {
                            log("等配对端口（配对弹窗别关）…");
                            pair = waitPort(pairPort, 15000);
                        }
                        if (conn <= 0) {
                            log("等待连接端口…");
                            conn = waitPort(connectPort, 10000);
                        }
                    }

                    if (m == 0) {
                        if (pair <= 0) {
                            throw new Exception("没找到配对端口。确认配对弹窗开着，或改成手动填。");
                        }
                        setStatus("正在配对…");
                        ExecResult pr = runAdb(12000, "pair", "127.0.0.1:" + pair, code);
                        log("adb pair:\n" + pr.output.trim());
                        if (!pr.output.toLowerCase(Locale.US).contains("successfully paired")) {
                            throw new Exception("配对失败。确认配对码没错、弹窗还开着，再试一次。");
                        }
                    }

                    if (conn <= 0) {
                        if (m != 2) {
                            throw new Exception("没找到连接端口。去无线调试页看一眼，改成手动填。");
                        }
                    }
                    String serial = "127.0.0.1:" + (m == 2 ? 5555 : conn);
                    setStatus(m == 2 ? "正在连接 5555…" : "正在连接…");
                    ExecResult cr = runAdb(12000, "connect", serial);
                    log("adb connect:\n" + cr.output.trim());
                    String lower = cr.output.toLowerCase(Locale.US);
                    if (!lower.contains("connected to") && !lower.contains("already connected")
                            && !lower.contains("failed to authenticate")
                            && !lower.contains("unauthorized")) {
                        throw new Exception(m == 2 ? "5555 没开，先执行 adb tcpip 5555。"
                                : "连不上 ADB。确认无线调试还开着，或重新打开配对弹窗。");
                    }
                    setStatus("正在启动…");
                    AutoStarter.startServer(MainActivity.this, serial,
                            m == 2 ? 90000 : 30000, this::log);
                    setStatus("已激活");
                    log("Shizuku 已启动。回 Shizuku 看一眼状态，无线调试可以关了。");
                    finishProgress(true);
                    openShizukuAfterActivation();
                } catch (Exception e) {
                    setStatus("失败");
                    log("失败：" + e.getMessage());
                    finishProgress(false);
                } finally {
                    try {
                        runAdb(5000, "kill-server");
                    } catch (Exception ignored) {
                    }
                    ui.post(this::releaseButtons);
                }
            });
    }

    private void startExploitActivation() {
        ExploitModules.Module mod = ExploitModules.matchKernel();
        if (mod == null) {
            log("当前内核未匹配漏洞模块");
            toast("当前内核没有可用漏洞模块");
            return;
        }
        startExploitActivation(mod);
    }

    private void startExploitActivation(ExploitModules.Module mod) {
        if (running) return;
        if (!mod.matchesKernel(ExploitModules.kernelVersion())) {
            log("内核 " + ExploitModules.kernelVersion() + " 不匹配 " + mod.name);
            toast("当前内核与漏洞模块不匹配");
            return;
        }
        running = true;
        busyButtons(false);
        setStatus("正在注入…");
        log("开始 " + mod.name + " 激活");
        startProgress();

        submit(() -> {
                try {
                    AutoStarter.CmdResult er = AutoStarter.runBinary(MainActivity.this,
                            mod.binary, 300000);
                    lastExploitOutput = er.output.trim();
                    lastExploitError = "";
                    log("漏洞注入输出：\n" + lastExploitOutput);
                    if (!AutoStarter.portOpen(5555)) {
                        for (int i = 0; i < 10 && !AutoStarter.portOpen(5555); i++) {
                            Thread.sleep(500);
                        }
                    }
                    if (!AutoStarter.portOpen(5555)) {
                        throw new Exception("5555 没开。日志里若有 hook already installed，"
                                + "重启手机再试。");
                    }
                    setStatus("正在启动 Shizuku…");
                    AutoStarter.startServer(MainActivity.this, "127.0.0.1:5555", 90000,
                            this::log);
                    setStatus("已激活");
                    log("Shizuku 已启动。这是临时 root，重启后由后台服务再拉起。");
                    finishProgress(true);
                    openShizukuAfterActivation();
                } catch (Exception e) {
                    setStatus("失败");
                    lastExploitError = e.getMessage() == null ? "未知错误" : e.getMessage();
                    log("失败：" + lastExploitError);
                    finishProgress(false);
                    Log.e(TAG, "exploit activation failed", e);
                    if (!ExploitModules.hasWirelessDebugging(MainActivity.this)) {
                        ui.post(() -> {
                            if (adaptBtn != null) adaptBtn.setVisibility(View.VISIBLE);
                            toast("激活失败，可点“反馈适配”发送机型信息");
                        });
                    }
                } finally {
                    try {
                        runAdb(5000, "kill-server");
                    } catch (Exception ignored) {
                    }
                    ui.post(this::releaseButtons);
                }
            });
    }

    private void runSelftestFlow() {
        if (running) return;
        running = true;
        busyButtons(false);
        setStatus("正在自检…");
        final ExploitModules.Module selfMod = ExploitModules.matchKernel();
        if (selfMod == null) {
            log("当前内核无匹配漏洞模块，跳过自检");
            running = false;
            busyButtons(true);
            return;
        }
        log("跑一次 " + selfMod.name + " 自检，不改系统文件");
        startProgress();
        submit(() -> {
                try {
                    AutoStarter.CmdResult hello = AutoStarter.runBinary(MainActivity.this,
                            selfMod.binary, 15000, "--hello");
                    String helloOut = hello.output.trim();
                    log("漏洞二进制启动测试：code=" + hello.code + " out=" + helloOut);
                    Log.i(TAG, "hello code=" + hello.code + " out=" + helloOut);

                    String path = new File(getFilesDir(), "dw_selftest.bin").getAbsolutePath();
                    AutoStarter.CmdResult r = AutoStarter.runBinary(MainActivity.this,
                            selfMod.binary, 60000, "--selftest", path);
                    String out = r.output.trim();
                    log("漏洞自检：\n" + out);
                    Log.i(TAG, "selftest code=" + r.code + " len=" + out.length()
                            + " out=" + out);
                    setStatus(r.code == 0 ? "自检通过" : "自检失败");
                    finishProgress(r.code == 0);
                } catch (Exception e) {
                    setStatus("自检失败");
                    log("自检异常：" + e.getMessage());
                    finishProgress(false);
                    Log.e(TAG, "selftest failed", e);
                } finally {
                    ui.post(this::releaseButtons);
                }
            });
    }

    private void busyButtons(boolean on) {
        animateBusy(activateBtn, on);
        animateBusy(exploitBtn, on);
    }

    private void releaseButtons() {
        running = false;
        busyButtons(true);
    }

    private void animateBusy(View v, boolean enabled) {
        if (v == null) return;
        v.setEnabled(enabled);
        v.animate().cancel();
        v.animate().alpha(enabled ? 1f : 0.45f)
                .setDuration(enabled ? 200L : 120L)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void setBusyButtons(final boolean enabled) {
        if (ui == null) return;
        ui.post(() -> {
                animateBusy(activateBtn, enabled);
                animateBusy(exploitBtn, enabled);
            });
    }

    /** 启动时静默检查一次；抽屉里手动检查走同一个入口。 */
    private void autoCheckUpdate() {
        if (!updateBusy.compareAndSet(false, true)) return;
        checkingUpdate = true;
        updateDownloaded = -1;
        updateDownloadTotal = -1;
        final String source = UpdateManager.effectiveSource(this);
        submit(() -> {
            try { checkForUpdate(source); }
            finally { updateBusy.set(false); }
        });
    }

    /** 真正检查更新：小更新换补丁，大更新才重装 APK。 */
    private void checkForUpdate(String source) {
        try {
            UpdateManager.Manifest m = UpdateManager.loadAny(MainActivity.this, source,
                    msg -> log(msg));
            UpdateManager.Sink sink = (msg) -> MainActivity.this.log(msg);
            int current = UpdateManager.currentVersionCode(MainActivity.this);
            if (m.versionCode > current && !m.versionName.isEmpty()) {
                log("更新源版本：" + m.versionName + "，当前 "
                        + UpdateManager.currentVersionName(MainActivity.this));
            }

            // 1) 小更新：补丁版本更高就只下载补丁。
            if (m.patchVersion > PatchStore.appliedVersion(MainActivity.this)
                    && !m.patchUrl.trim().isEmpty()) {
                log("发现小更新：补丁 " + m.patchVersion);
                File patch = UpdateManager.downloadPatch(MainActivity.this, m, sink);
                PatchStore.save(MainActivity.this, patch, m.patchVersion);
                log("补丁已应用，无需重新安装");
                updateResult(true, "补丁 v" + m.patchVersion + " 已应用，界面即将刷新。");
                ui.postDelayed(this::recreate, 700);
                return;
            }

            // 2) 没有新补丁，看 APK 版本。
            if (m.versionCode <= current || m.apkUrl.trim().isEmpty()) {
                log("已是最新（当前 " + UpdateManager.currentVersionName(MainActivity.this) + "）");
                updateResult(false, "已是最新 v" + UpdateManager.currentVersionName(MainActivity.this)
                        + "（" + UpdateManager.currentVersionCode(MainActivity.this) + "）");
                return;
            }

            // 3) 大更新：下载 APK，校验签名再装。
            log("发现大更新：" + m.versionName + "（"
                    + UpdateManager.displayVersionCode(m.versionCode) + "）");
            updateDownloaded = -1;
            updateDownloadTotal = -1;
            updateStatus("正在下载 v" + m.versionName + "…");
            File apk = UpdateManager.downloadApk(MainActivity.this, m, sink,
                    (done, total) -> {
                        updateDownloaded = done;
                        updateDownloadTotal = total;
                        ui.post(() -> {
                            if (checkingUpdate) applyDownloadProgress();
                        });
                    });
            UpdateManager.verifySignature(MainActivity.this, apk);
            log("签名校验通过");
            if (UpdateManager.installWithAdb(MainActivity.this, apk, sink)) {
                log("已交给 ADB 安装");
                updateResult(true, "已交给 ADB 安装，App 即将重启。");
                return;
            }
            log("ADB 装不了，改用系统安装器");
            updateStatus("已弹系统安装器，请确认安装");
            UpdateManager.installWithPackageInstaller(MainActivity.this, apk, sink);
            updateResult(false, "已弹系统安装器，请确认安装。");
        } catch (Exception e) {
            Log.e(TAG, "update failed", e);
            log("检查更新失败：" + e.getMessage());
            updateResult(false, "检查失败：" + e.getMessage());
        }
    }

    /** 把检查结果写回抽屉，并记住上次结果（重开抽屉仍显示）。 */
    private void updateResult(boolean ok, String text) {
        if (!text.startsWith("正在下载")) {
            getSharedPreferences("shizukuauto", MODE_PRIVATE).edit()
                    .putString("update_last_msg", text)
                    .putBoolean("update_last_ok", ok)
                    .putLong("update_last_time", System.currentTimeMillis())
                    .apply();
        }
        ui.post(() -> {
            if (destroyed) return;
            checkingUpdate = false;
            updateDownloaded = -1;
            updateDownloadTotal = -1;
            if (drawerUpdateBar != null) {
                drawerUpdateBar.setMoving(false);
                drawerUpdateBar.setVisibility(View.GONE);
            }
            refreshDrawerUpdateState();
            if (drawerUpdateButton != null) {
                drawerUpdateButton.setEnabled(true);
                drawerUpdateButton.setAlpha(1f);
            }
            if (ok) toast(text);
        });
    }

    /** 过程文案（正在下载/等安装器等），不结束本次检查状态。 */
    private void updateStatus(String text) {
        ui.post(() -> {
            if (drawerUpdateState != null) {
                drawerUpdateState.setText(updateBaseLine() + "\n" + text);
                drawerUpdateState.setTextColor(C_MUTED);
            }
        });
    }

    private int waitPort(AtomicInteger holder, long timeoutMs) throws InterruptedException {
        long end = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < end) {
            int v = holder.get();
            if (v > 0) return v;
            Thread.sleep(150);
        }
        return holder.get();
    }

    private static final class ExecResult {
        final int code;
        final String output;
        ExecResult(int code, String output) { this.code = code; this.output = output; }
    }

    private ExecResult runAdb(long timeoutMs, String... args) throws Exception {
        File bin = new File(getApplicationInfo().nativeLibraryDir, "libadbexec.so");
        if (!bin.exists()) {
            throw new Exception("内置 adb 可执行文件不存在");
        }
        List<String> cmd = new ArrayList<String>();
        cmd.add(bin.getAbsolutePath());
        for (int i = 0; i < args.length; i++) {
            cmd.add(args[i]);
        }
        ProcessBuilder pb = new ProcessBuilder(cmd);
        Map<String, String> env = pb.environment();
        env.put("HOME", getFilesDir().getAbsolutePath());
        env.put("ANDROID_ADB_SERVER_PORT", String.valueOf(ADB_SERVER_PORT));
        env.put("ADB_MDNS", "0");
        env.put("LD_LIBRARY_PATH", getApplicationInfo().nativeLibraryDir);
        env.put("TMPDIR", getCacheDir().getAbsolutePath());
        env.put("TMP", getCacheDir().getAbsolutePath());
        env.put("TEMP", getCacheDir().getAbsolutePath());
        pb.redirectErrorStream(true);
        final Process p = pb.start();

        final StringBuilder out = new StringBuilder();
        Thread reader = new Thread((Runnable) () -> {
                BufferedReader r = null;
                try {
                    r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    String line;
                    while ((line = r.readLine()) != null) {
                        out.append(line).append('\n');
                    }
                } catch (Exception e) {
                    out.append("[读取输出失败] ").append(e.getMessage()).append('\n');
                } finally {
                    try {
                        if (r != null) r.close();
                    } catch (Exception ignored) {
                    }
                }
            });
        reader.start();

        long deadline = System.currentTimeMillis() + timeoutMs;
        boolean finished = false;
        while (System.currentTimeMillis() < deadline) {
            try {
                p.exitValue();
                finished = true;
                break;
            } catch (IllegalThreadStateException e) {
                try {
                    Thread.sleep(40);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        int code = -1;
        if (finished) {
            try {
                code = p.exitValue();
            } catch (Exception ignored) {
            }
        } else {
            try {
                p.destroy();
            } catch (Exception ignored) {
            }
            out.append("\n[命令超时]");
        }
        try {
            reader.join(900);
        } catch (InterruptedException ignored) {
        }
        return new ExecResult(code, out.toString());
    }

    private void startDiscovery() {
        if (discoveryRunning) return;
        if (discoverMode == 1) return;
        if (nsdManager == null) {
            nsdManager = (NsdManager) getSystemService(Context.NSD_SERVICE);
        }
        if (nsdManager == null) {
            log("系统不支持自动发现");
            return;
        }
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                WifiManager wm = (WifiManager) getApplicationContext()
                        .getSystemService(Context.WIFI_SERVICE);
                if (wm != null) {
                    multicastLock = wm.createMulticastLock("shizuku-auto");
                    multicastLock.setReferenceCounted(false);
                    multicastLock.acquire();
                }
            } catch (Exception e) {
                log("MulticastLock 获取失败：" + e.getMessage());
            }
        }
        discoveryRunning = true;
        listen(TYPE_PAIR);
        listen(TYPE_CONNECT);
        log("开始发现端口…");
    }

    private void listen(final String type) {
        NsdManager.DiscoveryListener listener = new NsdManager.DiscoveryListener() {
            @Override public void onDiscoveryStarted(String regType) {
            }

            @Override public void onServiceFound(NsdServiceInfo serviceInfo) {
                if (serviceInfo == null) return;
                String st = serviceInfo.getServiceType();
                if (st == null || !st.startsWith(type)) return;
                resolveQueue.add(serviceInfo);
                drainResolveQueue();
            }

            @Override public void onServiceLost(NsdServiceInfo serviceInfo) {
            }

            @Override public void onDiscoveryStopped(String serviceType) {
            }

            @Override public void onStartDiscoveryFailed(String serviceType, int errorCode) {
                log("自动发现失败（" + serviceType + "，错误码 " + errorCode
                        + "），可以改手动填");
            }

            @Override public void onStopDiscoveryFailed(String serviceType, int errorCode) {
            }
        };
        discoveryListeners.add(listener);
        try {
            nsdManager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener);
        } catch (Exception e) {
            discoveryListeners.remove(listener);
            log("discoverServices 失败：" + e.getMessage());
        }
    }

    private void drainResolveQueue() {
        if (!resolving.compareAndSet(false, true)) return;
        final NsdServiceInfo info = resolveQueue.poll();
        if (info == null) {
            resolving.set(false);
            return;
        }
        final String reqType = info.getServiceType();
        try {
            nsdManager.resolveService(info, new NsdManager.ResolveListener() {
                @Override public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {
                    resolving.set(false);
                    drainResolveQueue();
                }

                @Override public void onServiceResolved(NsdServiceInfo serviceInfo) {
                    final boolean isPair = reqType != null && reqType.contains("pairing");
                    final int port = serviceInfo.getPort();
                    if (port > 0) {
                        if (isPair) pairPort.set(port); else connectPort.set(port);
                        log((isPair ? "发现配对端口 " : "发现连接端口 ") + port);
                        ui.post(() -> {
                                if (isPair) {
                                    if (pairPortEt != null) {
                                        pairPortEt.setText(String.valueOf(port));
                                    }
                                } else {
                                    if (connectPortEt != null) {
                                        connectPortEt.setText(String.valueOf(port));
                                    }
                                }
                                updatePortSummary();
                            });
                    }
                    resolving.set(false);
                    drainResolveQueue();
                }
            });
        } catch (Exception e) {
            log("resolveService 失败：" + e.getMessage());
            resolving.set(false);
            drainResolveQueue();
        }
    }

    private void stopDiscovery() {
        if (nsdManager != null) {
            for (int i = 0; i < discoveryListeners.size(); i++) {
                try {
                    nsdManager.stopServiceDiscovery(discoveryListeners.get(i));
                } catch (Exception ignored) {
                }
            }
        }
        discoveryListeners.clear();
        discoveryRunning = false;
        resolveQueue.clear();
        resolving.set(false);
        releaseMulticastLock();
    }

    private void releaseMulticastLock() {
        if (multicastLock != null) {
            try {
                if (multicastLock.isHeld()) multicastLock.release();
            } catch (Exception ignored) {
            }
            multicastLock = null;
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event != null && event.getAction() == KeyEvent.ACTION_DOWN && bottomTabBar != null) {
            int key = event.getKeyCode();
            if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                View focused = getCurrentFocus();
                if (!(focused instanceof EditText) && bottomTabBar.handleArrow(key)) {
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (devOverlay != null && keyCode == KeyEvent.KEYCODE_BACK) {
            if (devSelectMode) {
                exitDevSelectMode();
            } else {
                hideDevFeedback();
            }
            return true;
        }
        if (adaptOverlay != null && keyCode == KeyEvent.KEYCODE_BACK) {
            hideAdaptFeedback();
            return true;
        }
        if (openSourceOverlay != null && keyCode == KeyEvent.KEYCODE_BACK) {
            hideOpenSourceInfo();
            return true;
        }
        if (drawerOpen && keyCode == KeyEvent.KEYCODE_BACK) {
            hideDrawer();
            return true;
        }
        if (bottomTabBar != null
                && (keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)
                && !(getCurrentFocus() instanceof EditText)
                && bottomTabBar.handleArrow(keyCode)) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onStop() {
        super.onStop();
        releaseMulticastLock();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        stopDiscovery();
        if (ui != null) ui.removeCallbacksAndMessages(null);
        pool.shutdownNow();
        timer.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (themeMode != 0) return;
        boolean night = (newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (night != dark) {
            switchingTheme = true;
            rememberDrawerForRecreate();
            pendingThemeFade = true;
            ui.postDelayed(this::recreate, 60L);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ui != null) {
            ui.postDelayed(() -> {
                    refreshActivationStatus();
                    refreshSilentUi();
                    refreshPortLine();
                }, 350);
        }
    }

    private void applyPlate(boolean active) {
        if (heroPlate == null || plateBg == null) return;
        final float target = active ? 1f : 0f;
        if (plateT == target) return;
        final float from = plateT < 0f ? target : plateT;
        plateT = target;
        final android.animation.ArgbEvaluator ev = new android.animation.ArgbEvaluator();
        android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(from, target);
        va.setDuration(reducedMotion() ? 0L : 320L);
        va.setInterpolator(new DecelerateInterpolator(1.6f));
        va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(android.animation.ValueAnimator a) {
                float f = (Float) a.getAnimatedValue();
                plateBg.setColor((Integer) ev.evaluate(f, C_SOFT, C_PLATE_ON_BG));
                plateBg.setStroke(Math.max(1, view.dp(1)),
                        (Integer) ev.evaluate(f, C_LINE, C_ACCENT));
                int on = (Integer) ev.evaluate(f, C_INK, C_ACCENT);
                int sub = (Integer) ev.evaluate(f, C_MUTED, C_PLATE_ON_SUB);
                statusBadge.setTextColor(on);
                heroSub.setTextColor(sub);
                portLine.setTextColor(sub);
            }
        });
        va.start();
    }

    private void submit(Runnable r) {
        if (destroyed || pool == null || pool.isShutdown()) return;
        try {
            pool.execute(r);
        } catch (java.util.concurrent.RejectedExecutionException ignored) {
        }
    }

    private void refreshPortLine() {
        if (portLine == null || destroyed) return;
        submit(() -> {
                if (destroyed) return;
                final boolean port = AutoStarter.portOpen(5555);
                if (ui == null) return;
                ui.post(() -> {
                        if (portLine == null) return;
                        portLine.setText("ADB 5555  " + (port ? "LISTEN" : "CLOSED")
                                + "    设备  " + Build.MODEL);
                    });
            });
    }

    private void refreshActivationStatus() {
        if (running || checkingStatus || ui == null) return;
        checkingStatus = true;
        Log.i(TAG, "refreshActivationStatus: start");
        setStatus("检测中…");
        submit(() -> {
                try {
                    if (!AutoStarter.portOpen(5555)) {
                        Log.i(TAG, "refreshActivationStatus: port 5555 closed");
                        setStatus("未激活");
                        return;
                    }
                    AutoStarter.runAdb(MainActivity.this, 8000, "connect", "127.0.0.1:5555");
                    AutoStarter.CmdResult st = AutoStarter.runAdb(MainActivity.this, 8000,
                            "-s", "127.0.0.1:5555", "get-state");
                    String state = st.output.trim();
                    Log.i(TAG, "refreshActivationStatus: state=" + state);
                    if (!"device".equals(state)) {
                        if (state.toLowerCase(Locale.US).contains("unauthorized")) {
                            setStatus("待授权");
                        } else {
                            setStatus("未激活");
                        }
                        return;
                    }
                    AutoStarter.CmdResult ps = AutoStarter.runAdb(MainActivity.this, 8000,
                            "-s", "127.0.0.1:5555", "shell",
                            "ps -A | grep -i shizuku_server");
                    if (ps.output.contains("shizuku_server")) {
                        setStatus("已激活");
                    } else {
                        if (running) return;
                        running = true;
                        setBusyButtons(false);
                        setStatus("正在启动 Shizuku…");
                        log("5555 开着但 Shizuku 没跑，自动拉起…");
                        startProgress();
                        try {
                            AutoStarter.startServer(MainActivity.this, "127.0.0.1:5555",
                                    45000, (msg) -> {
                                            MainActivity.this.log(msg);
                                        });
                            setStatus("已激活");
                            finishProgress(true);
                            openShizukuAfterActivation();
                        } catch (Exception e) {
                            setStatus("未激活");
                            log("自动拉起失败：" + e.getMessage());
                            finishProgress(false);
                        } finally {
                            running = false;
                            setBusyButtons(true);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "status check failed", e);
                    setStatus("未激活");
                } finally {
                    checkingStatus = false;
                }
            });
    }

    private void openWirelessDebugging() {
        String[][] candidates = {
                {"com.android.settings", "com.android.settings.Settings$WirelessDebuggingActivity"},
                {"com.android.settings", "com.android.settings.development.WirelessDebuggingActivity"},
                {"com.android.settings", "com.android.settings.Settings$DevelopmentSettingsDashboardActivity"}
        };
        for (int i = 0; i < candidates.length; i++) {
            try {
                Intent in = new Intent();
                in.setClassName(candidates[i][0], candidates[i][1]);
                in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(in);
                return;
            } catch (Exception ignored) {
            }
        }
        try {
            Intent in = new Intent("android.settings.WIRELESS_DEBUGGING");
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(in);
            return;
        } catch (Exception ignored) {
        }
        try {
            Intent in = new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(in);
            return;
        } catch (Exception ignored) {
        }
        toast("去 设置 → 开发者选项 → 无线调试");
    }

    private void openShizuku() {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(PKG);
            if (i == null) {
                toast("没装 Shizuku");
                return;
            }
            startActivity(i);
        } catch (Exception e) {
            toast("打不开 Shizuku");
        }
    }

    private void openShizukuAfterActivation() {
        if (ui == null) return;
        ui.postDelayed(() -> {
                try {
                    Intent i = getPackageManager().getLaunchIntentForPackage(PKG);
                    if (i == null) {
                        log("找不到 Shizuku 的入口");
                        return;
                    }
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(i);
                    Log.i(TAG, "auto opened Shizuku");
                } catch (Exception e) {
                    log("自动打开 Shizuku 失败：" + e.getMessage());
                }
            }, 500);
    }

    private boolean isShizukuInstalled() {
        try {
            getPackageManager().getPackageInfo(PKG, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void setStatus(final String s) {
        if (ui == null || destroyed) return;
        ui.post(() -> {
                if (destroyed || statusBadge == null) return;
                if (s.contentEquals(statusBadge.getText())) return;
                int dot = C_MUTED;
                if (s.contains("已激活") || s.contains("通过") || s.contains("最新")) dot = C_OK;
                else if (s.contains("失败")) dot = C_ERR;
                else if (s.contains("正在") || s.contains("检测")) dot = C_ACCENT;
                boolean active = s.contains("已激活");
                applyPlate(active);
                if (statusDot != null) statusDot.setBackground(view.oval(active ? C_ACCENT : dot));
                refreshPortLine();
                statusBadge.animate().cancel();
                statusBadge.setAlpha(0f);
                statusBadge.setTranslationY(view.dp(6));
                statusBadge.setText(s);
                statusBadge.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(220L)
                        .setInterpolator(new DecelerateInterpolator(1.6f))
                        .start();
            });
    }

    private void startProgress() {
        if (ui == null || progressBar == null) return;
        ui.post(() -> {
                progressBar.setMoving(true);
            });
    }

    private void finishProgress(final boolean success) {
        if (ui == null || progressBar == null) return;
        ui.post(() -> {
                progressBar.setMoving(false);
                progressBar.setProgressSmooth(success ? 1f : 0f);
            });
    }

    private void log(final String s) {
        final String line = new SimpleDateFormat("HH:mm:ss", Locale.US)
                .format(new Date()) + "  " + s;
        if (ui == null || destroyed) return;
        ui.post(() -> {
                if (logText != null) {
                    logText.append(line + "\n");
                    if (logScroll != null) {
                        logScroll.post(() -> {
                                logScroll.smoothScrollTo(0, logScroll.getChildAt(0) == null
                                        ? 0 : logScroll.getChildAt(0).getHeight());
                        });
                    }
                }
            });
    }

    private void toast(final String s) {
        if (ui != null) {
            ui.post(() -> {
                    Toast.makeText(MainActivity.this, s, Toast.LENGTH_SHORT).show();
                });
        }
    }

    private int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /** 文案可被小更新补丁覆盖：按原文做 key，找不到就用原文。 */
    private String copy(String key, String fallback) {
        return PatchStore.get(this, key, fallback);
    }


    /** 开发者反馈列表的限高滚动容器：内容少时自适应，超出就裁剪并可下滑。 */
    private static class MaxHeightScrollView extends ScrollView {
        private int maxHeight = 0;

        MaxHeightScrollView(Context c) {
            super(c);
        }

        void setMaxHeight(int h) {
            maxHeight = h;
            requestLayout();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            if (maxHeight > 0) {
                int mode = MeasureSpec.getMode(heightMeasureSpec);
                int size = MeasureSpec.getSize(heightMeasureSpec);
                if (mode == MeasureSpec.UNSPECIFIED || size > maxHeight) {
                    heightMeasureSpec = MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST);
                }
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

}
