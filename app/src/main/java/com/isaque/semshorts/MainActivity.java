package com.isaque.semshorts;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView status;
    private TextView stats;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#14141C"));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#14141C"));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(24);
        col.setPadding(pad, dp(40), pad, pad);
        scroll.addView(col);

        col.addView(text("📵 Sem Shorts", 30, Color.WHITE, true));
        col.addView(gap(6));
        col.addView(text("Bloqueia YouTube Shorts, Instagram Reels, TikTok e Kwai. "
                + "Cada tentativa trava o celular: 10 s na primeira, +1 s a cada vez, até 5 min.",
                15, Color.parseColor("#B8B8C8"), false));
        col.addView(gap(24));

        status = text("", 17, Color.WHITE, true);
        status.setPadding(dp(16), dp(14), dp(16), dp(14));
        col.addView(status);
        col.addView(gap(12));

        stats = text("", 16, Color.parseColor("#D8D8E8"), false);
        col.addView(stats);
        col.addView(gap(24));

        col.addView(button("1. Ativar em Acessibilidade", v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        col.addView(gap(10));
        col.addView(button("Liberar \"configurações restritas\"", v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        }));
        col.addView(gap(20));

        col.addView(text("Como ativar", 17, Color.WHITE, true));
        col.addView(gap(6));
        col.addView(text(
                "• Toque em \"Ativar em Acessibilidade\", procure \"Sem Shorts\" "
                        + "(às vezes dentro de \"Apps instalados\" ou \"Serviços baixados\") e ligue.\n\n"
                        + "• Se a opção aparecer cinza / bloqueada (Android 13+): toque em "
                        + "\"Liberar configurações restritas\", depois no menu ⋮ do canto e em "
                        + "\"Permitir configurações restritas\". Volte e ligue de novo.\n\n"
                        + "• Em alguns celulares (Xiaomi, Samsung, Motorola), desative a "
                        + "otimização de bateria do app para ele não ser fechado.",
                14, Color.parseColor("#9A9AAA"), false));

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean on = isServiceOn();
        status.setText(on ? "✅ Bloqueio ATIVO" : "⚠️ Bloqueio DESLIGADO — ative abaixo");
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(Color.parseColor(on ? "#1E5E3A" : "#6A2330"));
        status.setBackground(bg);

        SharedPreferences p = getSharedPreferences(BlockerService.PREFS, MODE_PRIVATE);
        int attempts = p.getInt(BlockerService.KEY_ATTEMPTS, 0);
        stats.setText("Tentativas até agora: " + attempts
                + "\nPróximo bloqueio: " + BlockerService.penaltyFor(attempts) + " s"
                + "  (máx. " + BlockerService.MAX_SECONDS / 60 + " min)");
    }

    private boolean isServiceOn() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        ComponentName me = new ComponentName(this, BlockerService.class);
        for (String s : enabled.split(":")) {
            ComponentName c = ComponentName.unflattenFromString(s);
            if (me.equals(c)) return true;
        }
        return false;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(Color.parseColor("#FF4D5E"));
        b.setBackground(bg);
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        b.setOnClickListener(l);
        return b;
    }

    private View gap(int dps) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dps)));
        return v;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
