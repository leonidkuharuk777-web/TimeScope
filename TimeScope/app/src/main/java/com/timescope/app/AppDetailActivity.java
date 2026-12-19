package com.timescope.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class AppDetailActivity extends Activity {
    private final java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newSingleThreadExecutor();
    private LinearLayout content;
    private String packageName;
    private String appName;
    private UsageRange range = UsageRange.ALL;
    private int bg, surface, text, muted, accent, border;
    private boolean darkTheme = true;
    private AppUsage current;
    private List<AppUsage> list = new ArrayList<>();

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        packageName = getIntent().getStringExtra("package");
        appName = getIntent().getStringExtra("name");
        if (packageName == null) packageName = "";
        if (appName == null) appName = packageName;
        applyPalette();
        load();
    }

    @Override protected void onDestroy() { super.onDestroy(); executor.shutdownNow(); }

    private void applyPalette() {
        String theme = getSharedPreferences("timescope",MODE_PRIVATE).getString("theme","dark");
        boolean dark = !"light".equals(theme);
        if ("system".equals(theme)) dark = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        darkTheme = dark;
        bg = dark ? 0xFF0A0F1D : 0xFFF3F6FB;
        surface = dark ? 0xFF141C2F : Color.WHITE;
        text = dark ? 0xFFF3F7FF : 0xFF1C2538;
        muted = dark ? 0xFF9AA9C2 : 0xFF67748B;
        border = dark ? 0xFF2A3750 : 0xFFE0E6EF;
        String a = getSharedPreferences("timescope",MODE_PRIVATE).getString("accent","mint");
        switch(a) {
            case "violet": accent=0xFFA68BFF; break;
            case "blue": accent=0xFF66AEFF; break;
            case "coral": accent=0xFFFF898B; break;
            case "lime": accent=0xFFAAD66F; break;
            default: accent=0xFF59DCC4;
        }
    }

    private void load() {
        executor.execute(() -> {
            List<AppUsage> data = UsageDataRepository.load(this, range, true);
            AppUsage match = null;
            if (data != null) for (AppUsage item : data) if (item.packageName.equals(packageName)) { match=item; break; }
            AppUsage result = match;
            runOnUiThread(() -> { list = data == null ? new ArrayList<>() : data; current = result; render(); });
        });
    }

    private void render() {
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(darkTheme ? 0 : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
        LinearLayout root = col(); root.setBackgroundColor(bg); setContentView(root);
        LinearLayout toolbar = row(); toolbar.setPadding(dp(18),dp(17),dp(18),dp(12)); toolbar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = txt("‹",30,accent,true); back.setGravity(Gravity.CENTER); toolbar.addView(back,lp(42,42)); back.setOnClickListener(v->finish());
        LinearLayout titleBox=col(); titleBox.addView(txt("Приложение",19,text,true)); titleBox.addView(txt("Подробная статистика",11,muted,false));
        toolbar.addView(titleBox,new LinearLayout.LayoutParams(0,-2,1)); root.addView(toolbar);

        ScrollView scroll = new ScrollView(this); content=col(); content.setPadding(dp(18),dp(8),dp(18),dp(24)); scroll.addView(content); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout appCard=panel(); appCard.setPadding(dp(20),dp(21),dp(20),dp(21));
        LinearLayout appRow=row(); appRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon=new ImageView(this);
        if(current!=null && current.icon!=null) icon.setImageDrawable(current.icon); else icon.setImageDrawable(getDrawable(android.R.drawable.sym_def_app_icon));
        appRow.addView(icon,lp(58,58));
        LinearLayout labels=col(); labels.setPadding(dp(14),0,0,0); labels.addView(txt(current==null?appName:current.name,20,text,true)); labels.addView(txt(packageName,10,muted,false));
        appRow.addView(labels,new LinearLayout.LayoutParams(0,-2,1)); appCard.addView(appRow);
        gap(appCard,18);
        appCard.addView(txt(UsageFormat.duration(current==null?0:current.foregroundMs),32,accent,true));
        appCard.addView(txt(range==UsageRange.ALL?"за всё доступное время":"за период: "+range.label.toLowerCase(),12,muted,false));
        content.addView(appCard);

        gap(content,14);
        LinearLayout ranges=row();
        for(UsageRange r:UsageRange.values()) {
            TextView chip=txt(r==UsageRange.ALL?"Всё":r==UsageRange.QUARTER?"90д":r==UsageRange.YEAR?"Год":r==UsageRange.MONTH?"30д":r==UsageRange.WEEK?"7д":"Сегодня",11,range==r?Color.rgb(13,29,38):muted,true);
            chip.setGravity(Gravity.CENTER); chip.setBackground(round(range==r?accent:surface,40,range==r?accent:border,1));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(38),1); p.rightMargin=dp(5); ranges.addView(chip,p);
            chip.setOnClickListener(v->{range=r;load();});
        }
        content.addView(ranges);
        gap(content,14);
        LinearLayout stats=panel(); stats.setPadding(dp(16),dp(16),dp(16),dp(16));
        stats.addView(txt("Последняя активность",14,text,true)); gap(stats,5);
        stats.addView(txt(UsageFormat.dateTime(current==null?0:current.lastUsed),13,muted,false));
        gap(stats,12);
        View line=new View(this); line.setBackgroundColor(border); stats.addView(line,lp(-1,1));
        gap(stats,12);
        stats.addView(txt("Доля от общего времени",14,text,true)); gap(stats,5);
        long total=0; for(AppUsage item:list) total+=item.foregroundMs;
        stats.addView(txt(UsageFormat.percent(current==null?0:current.foregroundMs,total),24,accent,true));
        content.addView(stats);
        gap(content,14);
        LinearLayout note=panel(); note.setPadding(dp(16),dp(15),dp(16),dp(15));
        note.addView(txt("Как читать эти данные",14,text,true)); gap(note,6);
        note.addView(txt("Время берётся из системной статистики Android и учитывает активность приложения на переднем плане. Это не счётчик времени с момента установки TimeScope: отображается архив, который ещё доступен в системе.",12,muted,false));
        content.addView(note);
    }

    private LinearLayout panel(){LinearLayout l=col();l.setBackground(round(surface,22,border,1));return l;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    private TextView txt(String s,float size,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(c);t.setTypeface(android.graphics.Typeface.create("sans-serif",b?1:0));t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private GradientDrawable round(int c,int r,int stroke,int w){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));if(w>0)d.setStroke(dp(w),stroke);return d;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private void gap(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
}
