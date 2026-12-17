package com.isaque.semshorts;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Detecta vídeos curtos e cobre a tela com um bloqueio.
 * Punição: 10 s na 1ª tentativa, +1 s a cada nova tentativa, no máximo 300 s (5 min).
 */
public class BlockerService extends AccessibilityService {

    public static final String PREFS = "semshorts";
    public static final String KEY_ATTEMPTS = "attempts";
    public static final String KEY_BLOCK_UNTIL = "block_until"; // System.currentTimeMillis()

    public static final int BASE_SECONDS = 10;
    public static final int MAX_SECONDS = 300;

    /** Apps que são só vídeo curto: bloqueia o app inteiro. */
    private static final Set<String> FULL_BLOCK = new HashSet<>(Arrays.asList(
            "com.zhiliaoapp.musically",      // TikTok
            "com.zhiliaoapp.musically.go",   // TikTok Lite
            "com.ss.android.ugc.trill",      // TikTok (outras regiões)
            "com.ss.android.ugc.aweme",      // Douyin
            "com.kwai.video",                // Kwai
            "com.smile.gifmaker"             // Kwai (China)
    ));

    private static final String YT = "com.google.android.youtube";
    private static final String IG = "com.instagram.android";

    /** IDs das telas de Shorts no YouTube. */
    private static final String[] YT_SHORTS_IDS = {
            YT + ":id/reel_recycler",
            YT + ":id/reel_player_page_container",
            YT + ":id/reel_watch_player",
            YT + ":id/reel_time_bar"
    };

    /** IDs da tela de Reels (tela cheia) no Instagram. */
    private static final String[] IG_REELS_IDS = {
            IG + ":id/clips_viewer_view_pager",
            IG + ":id/clips_viewer_container"
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private View overlay;
    private TextView timerText;
    private TextView infoText;
    private long lastCheck = 0;
    private long ignoreUntil = 0; // pequena folga logo após desbloquear

    public static int penaltyFor(int previousAttempts) {
        return Math.min(BASE_SECONDS + previousAttempts, MAX_SECONDS);
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        // Se o bloqueio estava rodando (ex.: reiniciou o celular), continua de onde parou.
        if (prefs().getLong(KEY_BLOCK_UNTIL, 0) > System.currentTimeMillis()) {
            showOverlay();
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (overlay != null) return;
        if (SystemClock.uptimeMillis() < ignoreUntil) return;
        if (event == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();

        long now = SystemClock.uptimeMillis();
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && now - lastCheck < 400) return;
        lastCheck = now;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        try {
            CharSequence rootPkg = root.getPackageName();
            if (rootPkg == null || !pkg.equals(rootPkg.toString())) return;

            boolean hit = false;
            if (FULL_BLOCK.contains(pkg)) {
                hit = true;
            } else if (YT.equals(pkg)) {
                hit = hasVisible(root, YT_SHORTS_IDS);
            } else if (IG.equals(pkg)) {
                hit = hasVisible(root, IG_REELS_IDS);
            }
            if (hit) punish();
        } finally {
            root.recycle();
        }
    }

    private boolean hasVisible(AccessibilityNodeInfo root, String[] ids) {
        for (String id : ids) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(id);
            if (nodes == null) continue;
            boolean found = false;
            for (AccessibilityNodeInfo n : nodes) {
                if (n != null && n.isVisibleToUser()) found = true;
                if (n != null) n.recycle();
            }
            if (found) return true;
        }
        return false;
    }

    private void punish() {
        SharedPreferences p = prefs();
        int attempts = p.getInt(KEY_ATTEMPTS, 0);
        int seconds = penaltyFor(attempts);
        p.edit()
                .putInt(KEY_ATTEMPTS, attempts + 1)
                .putLong(KEY_BLOCK_UNTIL, System.currentTimeMillis() + seconds * 1000L)
                .apply();

        // Sai do vídeo: volta (sai do Shorts/Reels) e vai pra tela inicial.
        performGlobalAction(GLOBAL_ACTION_BACK);
        handler.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_HOME), 250);

        showOverlay();
    }

    private void showOverlay() {
        if (overlay != null || wm == null) return;

        FrameLayout frame = new FrameLayout(this) {
            @Override
            public boolean dispatchKeyEvent(android.view.KeyEvent e) {
                return true; // engole o botão voltar etc.
            }
        };
        frame.setBackgroundColor(Color.parseColor("#F2101018"));
        frame.setClickable(true);
        frame.setFocusable(true);
        frame.setFocusableInTouchMode(true);
        frame.setOnTouchListener((v, e) -> true); // engole todos os toques

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        int pad = dp(32);
        col.setPadding(pad, pad, pad, pad);

        TextView icon = text("📵", 64, Color.WHITE, false);
        TextView title = text("Pausa forçada", 28, Color.WHITE, true);
        TextView sub = text("Você tentou ver vídeo curto.\nLarga o celular um pouquinho.", 16,
                Color.parseColor("#B8B8C8"), false);
        timerText = text("", 72, Color.parseColor("#FF4D5E"), true);
        timerText.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        infoText = text("", 14, Color.parseColor("#8A8A9A"), false);

        col.addView(icon);
        col.addView(title);
        col.addView(space(12));
        col.addView(sub);
        col.addView(space(28));
        col.addView(timerText);
        col.addView(space(20));
        col.addView(infoText);

        frame.addView(col, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        try {
            wm.addView(frame, lp);
            overlay = frame;
            frame.requestFocus();
            tick.run();
        } catch (Exception ignored) {
            overlay = null;
        }
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (overlay == null) return;
            long left = prefs().getLong(KEY_BLOCK_UNTIL, 0) - System.currentTimeMillis();
            if (left <= 0) {
                hideOverlay();
                return;
            }
            long secs = (left + 999) / 1000;
            timerText.setText(String.format("%d:%02d", secs / 60, secs % 60));
            int attempts = prefs().getInt(KEY_ATTEMPTS, 0);
            infoText.setText("Tentativa nº " + attempts
                    + "   ·   próxima: " + penaltyFor(attempts) + " s");
            handler.postDelayed(this, 250);
        }
    };

    private void hideOverlay() {
        handler.removeCallbacks(tick);
        if (overlay != null && wm != null) {
            try { wm.removeView(overlay); } catch (Exception ignored) { }
        }
        overlay = null;
        ignoreUntil = SystemClock.uptimeMillis() + 1500;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private View space(int dps) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dps)));
        return v;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        hideOverlay();
        super.onDestroy();
    }
}
