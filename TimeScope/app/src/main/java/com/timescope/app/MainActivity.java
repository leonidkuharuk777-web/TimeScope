package com.timescope.app;

import android.app.Activity;
import android.app.AppOpsManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQUEST_EXPORT = 42;
    private final android.os.Handler handler = new android.os.Handler();
    private final java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newSingleThreadExecutor();
    private LinearLayout root;
    private LinearLayout pageContent;
    private LinearLayout appRows;
    private EditText searchField;
    private List<AppUsage> usages = new ArrayList<>();
    private UsageRange selectedRange = UsageRange.ALL;
    private String page = "home";
    private String sortMode = "time";
    private boolean showSystem;
    private String themeMode = "dark";
    private String accentName = "mint";
    private int accent;
    private int bg;
    private int surface;
    private int surfaceAlt;
    private int textPrimary;
    private int textSecondary;
    private int border;
    private boolean darkTheme = true;
    private boolean loading;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        android.content.SharedPreferences prefs = getSharedPreferences("timescope", MODE_PRIVATE);
        themeMode = prefs.getString("theme", "dark");
        accentName = prefs.getString("accent", "mint");
        showSystem = prefs.getBoolean("show_system", false);
        applyPalette();
        if (android.os.Build.VERSION.SDK_INT >= 29) getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        if (UsageDataRepository.hasUsageAccess(this)) loadData();
        else if (root != null) render();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void applyPalette() {
        boolean dark;
        if ("light".equals(themeMode)) dark = false;
        else if ("system".equals(themeMode)) dark = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        else dark = true;
        darkTheme = dark;
        bg = dark ? Color.rgb(10, 15, 29) : Color.rgb(243, 246, 251);
        surface = dark ? Color.rgb(20, 28, 47) : Color.WHITE;
        surfaceAlt = dark ? Color.rgb(28, 39, 62) : Color.rgb(232, 237, 246);
        textPrimary = dark ? Color.rgb(243, 247, 255) : Color.rgb(28, 37, 56);
        textSecondary = dark ? Color.rgb(154, 169, 194) : Color.rgb(103, 116, 139);
        border = dark ? Color.rgb(42, 55, 80) : Color.rgb(224, 230, 239);
        switch (accentName) {
            case "violet": accent = Color.rgb(166, 139, 255); break;
            case "blue": accent = Color.rgb(102, 174, 255); break;
            case "coral": accent = Color.rgb(255, 137, 139); break;
            case "lime": accent = Color.rgb(170, 218, 111); break;
            default: accent = Color.rgb(89, 220, 196); break;
        }
    }

    private void render() {
        applyPalette();
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(darkTheme ? 0 : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        setContentView(root);

        LinearLayout toolbar = row();
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(22), dp(18), dp(20), dp(13));
        TextView brandMark = text("◷", 27, accent, true);
        toolbar.addView(brandMark, lp(34, 40));
        LinearLayout brand = column();
        brand.addView(text("TimeScope", 20, textPrimary, true));
        brand.addView(text("ТВОЁ ВРЕМЯ. БЕЗ ДОГАДОК.", 9, textSecondary, true));
        toolbar.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView refresh = pill("↻", surfaceAlt, textPrimary);
        refresh.setTextSize(22);
        toolbar.addView(refresh, lp(44, 42));
        refresh.setOnClickListener(v -> loadData());
        root.addView(toolbar);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        pageContent = column();
        pageContent.setPadding(dp(18), dp(6), dp(18), dp(24));
        scroll.addView(pageContent);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        if (!UsageDataRepository.hasUsageAccess(this)) buildPermissionPage();
        else if ("apps".equals(page)) buildAppsPage();
        else if ("settings".equals(page)) buildSettingsPage();
        else buildHomePage();
        root.addView(buildBottomNav());
    }

    private void buildPermissionPage() {
        addSpace(pageContent, 25);
        LinearLayout hero = panel();
        hero.setPadding(dp(22), dp(26), dp(22), dp(24));
        hero.setBackground(gradient(new int[]{Color.rgb(25, 62, 72), Color.rgb(32, 39, 73)}, 26));
        hero.addView(text("◷", 46, accent, true));
        addSpace(hero, 10);
        hero.addView(text("Узнай, куда уходит время", 27, Color.WHITE, true));
        addSpace(hero, 8);
        hero.addView(text("TimeScope собирает статистику экранного времени прямо с твоего устройства: приложения, часы, дни и вся доступная история.", 14, Color.rgb(213, 225, 239), false));
        addSpace(hero, 18);
        TextView enable = actionButton("Включить доступ к статистике", accent, Color.rgb(12, 25, 37));
        hero.addView(enable);
        enable.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); }
            catch (Exception e) { Toast.makeText(this, "Открой настройки Android → Специальный доступ → Доступ к данным об использовании", Toast.LENGTH_LONG).show(); }
        });
        pageContent.addView(hero);
        addSpace(pageContent, 14);
        LinearLayout note = panel();
        note.setPadding(dp(16), dp(16), dp(16), dp(16));
        note.addView(text("Почему нужен доступ?", 15, textPrimary, true));
        addSpace(note, 6);
        note.addView(text("Android не разрешает обычным приложениям читать статистику использования без твоего согласия. TimeScope не запрашивает контакты, сообщения, местоположение или доступ в интернет. Данные остаются на телефоне.", 13, textSecondary, false));
        pageContent.addView(note);
    }

    private void buildHomePage() {
        pageContent.addView(text("Обзор", 28, textPrimary, true));
        pageContent.addView(text("Вся картина использования телефона", 13, textSecondary, false));
        addSpace(pageContent, 16);

        long total = totalUsage(usages);
        AppUsage top = usages.isEmpty() ? null : usages.get(0);
        LinearLayout hero = panel();
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));
        hero.setBackground(gradient(new int[]{blend(accent, Color.rgb(20, 37, 56), .62f), surface}, 25));
        LinearLayout topLine = row();
        topLine.setGravity(Gravity.CENTER_VERTICAL);
        topLine.addView(text(selectedRange == UsageRange.ALL ? "ЗА ВСЁ ДОСТУПНОЕ ВРЕМЯ" : selectedRange.label.toUpperCase(new Locale("ru")), 10, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView live = pill(loading ? "Обновление…" : "● ДАННЫЕ", Color.argb(45,255,255,255), Color.WHITE);
        live.setTextSize(9);
        topLine.addView(live);
        hero.addView(topLine);
        addSpace(hero, 12);
        hero.addView(text(UsageFormat.duration(total), 34, Color.WHITE, true));
        hero.addView(text("суммарное время в приложениях", 12, Color.rgb(222, 232, 244), false));
        addSpace(hero, 18);
        LinearLayout metrics = row();
        metrics.addView(metric("ПРИЛОЖЕНИЯ", String.valueOf(usages.size()), Color.WHITE), new LinearLayout.LayoutParams(0, -2, 1));
        View sep = new View(this); sep.setBackgroundColor(Color.argb(60,255,255,255)); metrics.addView(sep, lp(1, 35));
        metrics.addView(metric("ЛИДЕР", top == null ? "—" : top.name, Color.WHITE), new LinearLayout.LayoutParams(0, -2, 1));
        hero.addView(metrics);
        pageContent.addView(hero);

        addSpace(pageContent, 14);
        HorizontalScrollView ranges = new HorizontalScrollView(this);
        ranges.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = row();
        for (UsageRange r : UsageRange.values()) {
            TextView chip = pill(r.label, selectedRange == r ? accent : surface, selectedRange == r ? Color.rgb(13, 29, 38) : textSecondary);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, dp(38));
            cp.rightMargin = dp(7);
            chips.addView(chip, cp);
            chip.setOnClickListener(v -> { selectedRange = r; loadData(); });
        }
        ranges.addView(chips);
        pageContent.addView(ranges);

        addSpace(pageContent, 17);
        LinearLayout chartCard = panel();
        chartCard.setPadding(dp(15), dp(13), dp(15), dp(10));
        chartCard.addView(text("Распределение времени", 15, textPrimary, true));
        addSpace(chartCard, 2);
        chartCard.addView(text("Пять самых используемых приложений", 11, textSecondary, false));
        DistributionChartView distribution = new DistributionChartView(this, usages, accent, textPrimary, textSecondary);
        chartCard.addView(distribution, new LinearLayout.LayoutParams(-1, dp(154)));
        pageContent.addView(chartCard);

        addSpace(pageContent, 19);
        LinearLayout info = panel();
        info.setPadding(dp(13), dp(12), dp(13), dp(12));
        info.addView(text("ⓘ  «Всё время» — вся история, которую Android ещё хранит. Глубина архива зависит от прошивки. TimeScope не может восстановить уже удалённые системные записи.", 12, textSecondary, false));
        pageContent.addView(info);

        addSpace(pageContent, 22);
        LinearLayout heading = row(); heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(text("Самые активные", 19, textPrimary, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView seeAll = text("Все приложения  ›", 12, accent, true); heading.addView(seeAll);
        seeAll.setOnClickListener(v -> { page = "apps"; render(); });
        pageContent.addView(heading);
        addSpace(pageContent, 9);
        if (usages.isEmpty()) {
            pageContent.addView(emptyCard("Пока нет записей", "Проверь доступ к статистике и нажми обновить."));
        } else {
            int count = Math.min(6, usages.size());
            for (int i = 0; i < count; i++) pageContent.addView(appRow(usages.get(i), total, true));
        }
    }

    private void buildAppsPage() {
        pageContent.addView(text("Приложения", 28, textPrimary, true));
        pageContent.addView(text("Ищи, сравнивай и открывай подробности", 13, textSecondary, false));
        addSpace(pageContent, 15);
        searchField = new EditText(this);
        searchField.setSingleLine(true);
        searchField.setTextSize(14);
        searchField.setHint("⌕  Поиск приложения");
        searchField.setHintTextColor(textSecondary);
        searchField.setTextColor(textPrimary);
        searchField.setPadding(dp(15), 0, dp(15), 0);
        searchField.setBackground(roundDrawable(surface, 15, border, 1));
        pageContent.addView(searchField, lp(-1, 49));
        addSpace(pageContent, 10);
        LinearLayout controls = row(); controls.setGravity(Gravity.CENTER_VERTICAL);
        TextView range = pill(selectedRange.label, surfaceAlt, textPrimary);
        controls.addView(range, new LinearLayout.LayoutParams(0, dp(38), 1));
        range.setOnClickListener(v -> cycleRange());
        TextView sorting = pill(sortLabel(), surfaceAlt, textPrimary);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(38), 1); sp.leftMargin = dp(8);
        controls.addView(sorting, sp);
        sorting.setOnClickListener(v -> { cycleSort(); sorting.setText(sortLabel()); populateAppRows(); });
        pageContent.addView(controls);
        addSpace(pageContent, 13);
        TextView count = text(usages.size() + " приложений с активностью", 12, textSecondary, false);
        pageContent.addView(count);
        addSpace(pageContent, 7);
        appRows = column(); pageContent.addView(appRows);
        populateAppRows();
        searchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { populateAppRows(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void populateAppRows() {
        if (appRows == null) return;
        appRows.removeAllViews();
        List<AppUsage> filtered = new ArrayList<>(usages);
        String q = searchField == null ? "" : searchField.getText().toString().trim().toLowerCase(new Locale("ru"));
        if (!q.isEmpty()) filtered.removeIf(a -> !a.name.toLowerCase(new Locale("ru")).contains(q) && !a.packageName.toLowerCase(Locale.ROOT).contains(q));
        if ("name".equals(sortMode)) filtered.sort(Comparator.comparing(a -> a.name.toLowerCase(new Locale("ru"))));
        else if ("recent".equals(sortMode)) filtered.sort((a,b) -> Long.compare(b.lastUsed, a.lastUsed));
        else filtered.sort((a,b) -> Long.compare(b.foregroundMs, a.foregroundMs));
        long total = totalUsage(usages);
        for (AppUsage app : filtered) appRows.addView(appRow(app, total, false));
        if (filtered.isEmpty()) appRows.addView(emptyCard("Ничего не найдено", "Попробуй изменить поисковый запрос."));
    }

    private void buildSettingsPage() {
        pageContent.addView(text("Настройки", 28, textPrimary, true));
        pageContent.addView(text("Настрой TimeScope под себя", 13, textSecondary, false));
        addSpace(pageContent, 17);

        LinearLayout appearance = panel(); appearance.setPadding(dp(16), dp(16), dp(16), dp(16));
        appearance.addView(text("Оформление", 17, textPrimary, true));
        addSpace(appearance, 5);
        appearance.addView(text("Выбери светлый или тёмный вид", 12, textSecondary, false));
        addSpace(appearance, 12);
        LinearLayout themes = row();
        for (String mode : new String[]{"dark", "light", "system"}) {
            String label = "dark".equals(mode) ? "Тёмная" : "light".equals(mode) ? "Светлая" : "Системная";
            TextView item = pill(label, themeMode.equals(mode) ? accent : surfaceAlt, themeMode.equals(mode) ? Color.rgb(13,29,38) : textPrimary);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(40), 1); p.rightMargin = dp(5); themes.addView(item,p);
            item.setOnClickListener(v -> { themeMode = mode; savePrefs(); render(); });
        }
        appearance.addView(themes);
        addSpace(pageContent, 11);
        pageContent.addView(appearance);

        LinearLayout colors = panel(); colors.setPadding(dp(16), dp(16), dp(16), dp(16));
        colors.addView(text("Цвет акцента", 17, textPrimary, true));
        addSpace(colors, 12);
        LinearLayout swatches = row();
        String[] names = {"mint", "violet", "blue", "coral", "lime"};
        int[] swatchColors = {Color.rgb(89,220,196), Color.rgb(166,139,255), Color.rgb(102,174,255), Color.rgb(255,137,139), Color.rgb(170,218,111)};
        for (int i=0;i<names.length;i++) {
            final String chosen = names[i];
            TextView dot = text(accentName.equals(chosen) ? "✓" : "●", 19, swatchColors[i], true);
            dot.setGravity(Gravity.CENTER);
            dot.setBackground(roundDrawable(surfaceAlt, 50, accentName.equals(chosen) ? swatchColors[i] : surfaceAlt, 2));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(44), 1); p.rightMargin = dp(7); swatches.addView(dot,p);
            dot.setOnClickListener(v -> { accentName = chosen; savePrefs(); render(); });
        }
        colors.addView(swatches);
        addSpace(pageContent, 11); pageContent.addView(colors);

        LinearLayout options = panel(); options.setPadding(dp(16), dp(15), dp(16), dp(15));
        options.addView(text("Системные приложения", 16, textPrimary, true));
        addSpace(options, 4);
        options.addView(text("Включать системные компоненты в общий список", 12, textSecondary, false));
        addSpace(options, 10);
        TextView toggle = actionButton(showSystem ? "Включено  ✓" : "Выключено", showSystem ? accent : surfaceAlt, showSystem ? Color.rgb(13,29,38) : textPrimary);
        options.addView(toggle);
        toggle.setOnClickListener(v -> { showSystem = !showSystem; savePrefs(); loadData(); });
        addSpace(pageContent, 11); pageContent.addView(options);

        LinearLayout export = panel(); export.setPadding(dp(16), dp(16), dp(16), dp(16));
        export.addView(text("Экспорт данных", 16, textPrimary, true));
        addSpace(export, 5);
        export.addView(text("Сохрани список приложений и время использования в CSV — его можно открыть в таблицах.", 12, textSecondary, false));
        addSpace(export, 12);
        TextView exportButton = actionButton("Экспортировать CSV", accent, Color.rgb(13,29,38)); export.addView(exportButton);
        exportButton.setOnClickListener(v -> beginExport());
        addSpace(pageContent, 11); pageContent.addView(export);

        LinearLayout privacy = panel(); privacy.setPadding(dp(16),dp(15),dp(16),dp(15));
        privacy.addView(text("Приватность", 16, textPrimary, true)); addSpace(privacy,5);
        privacy.addView(text("Статистика читается через Android UsageStatsManager. Приложение не отправляет её в интернет и не содержит рекламных или аналитических SDK. Разрешение можно отозвать в настройках Android.", 12, textSecondary, false));
        addSpace(pageContent,11); pageContent.addView(privacy);
        addSpace(pageContent, 15);
        pageContent.addView(text("TimeScope 1.0.0  •  Локальная статистика  •  Android 8+", 11, textSecondary, false));
    }

    private LinearLayout buildBottomNav() {
        LinearLayout nav = row();
        nav.setPadding(dp(14), dp(8), dp(14), dp(10));
        nav.setBackgroundColor(surface);
        String[] ids = {"home", "apps", "settings"};
        String[] labels = {"Обзор", "Приложения", "Настройки"};
        String[] symbols = {"◫", "▦", "⚙"};
        for (int i=0;i<ids.length;i++) {
            final String destination = ids[i];
            boolean selected = page.equals(destination);
            LinearLayout item = column(); item.setGravity(Gravity.CENTER);
            TextView symbol = text(symbols[i], 20, selected ? accent : textSecondary, true); symbol.setGravity(Gravity.CENTER);
            TextView label = text(labels[i], 10, selected ? accent : textSecondary, selected);
            item.addView(symbol); item.addView(label);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1); nav.addView(item,p);
            item.setOnClickListener(v -> { page = destination; render(); });
        }
        return nav;
    }

    private View appRow(AppUsage app, long total, boolean compact) {
        LinearLayout card = panel();
        card.setPadding(dp(13), dp(compact ? 12 : 14), dp(13), dp(compact ? 12 : 14));
        LinearLayout line = row(); line.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        if (app.icon != null) icon.setImageDrawable(app.icon);
        else icon.setImageDrawable(getDrawable(android.R.drawable.sym_def_app_icon));
        line.addView(icon, lp(43, 43));
        LinearLayout details = column(); details.setPadding(dp(11),0,dp(4),0);
        details.addView(text(app.name, 14, textPrimary, true));
        details.addView(text(compact ? "Нажми для подробностей" : app.packageName, 10, textSecondary, false));
        line.addView(details, new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout right = column(); right.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        right.addView(text(UsageFormat.duration(app.foregroundMs), 13, textPrimary, true));
        right.addView(text(UsageFormat.percent(app.foregroundMs, total), 10, accent, true));
        line.addView(right);
        card.addView(line);
        if (total > 0) {
            FrameLayout barFrame = new FrameLayout(this);
            LinearLayout.LayoutParams frameP = new LinearLayout.LayoutParams(-1, dp(5));
            frameP.topMargin = dp(10);
            View track = new View(this);
            track.setBackground(roundDrawable(surfaceAlt, 30, surfaceAlt, 0));
            barFrame.addView(track, new FrameLayout.LayoutParams(-1, -1));
            View fill = new View(this);
            fill.setBackground(roundDrawable(accent, 30, accent, 0));
            FrameLayout.LayoutParams fillParams = new FrameLayout.LayoutParams(dp(8), -1, Gravity.LEFT | Gravity.CENTER_VERTICAL);
            barFrame.addView(fill, fillParams);
            float weight = Math.max(.025f, Math.min(1f, (float) app.foregroundMs / (float) total));
            barFrame.post(() -> {
                FrameLayout.LayoutParams actual = (FrameLayout.LayoutParams) fill.getLayoutParams();
                actual.width = Math.max(dp(6), (int) (barFrame.getWidth() * weight));
                fill.setLayoutParams(actual);
            });
            card.addView(barFrame, frameP);
        }
        card.setOnClickListener(v -> openDetail(app));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin = dp(8);
        card.setLayoutParams(cp);
        return card;
    }

    private void openDetail(AppUsage app) {
        Intent intent = new Intent(this, AppDetailActivity.class);
        intent.putExtra("package", app.packageName);
        intent.putExtra("name", app.name);
        startActivity(intent);
    }

    private View emptyCard(String title, String message) {
        LinearLayout card = panel(); card.setPadding(dp(18),dp(20),dp(18),dp(20));
        card.addView(text(title, 16, textPrimary, true)); addSpace(card,5);
        card.addView(text(message, 12, textSecondary, false)); return card;
    }

    private LinearLayout metric(String label, String value, int color) {
        LinearLayout box = column(); box.setPadding(dp(10),0,dp(8),0);
        box.addView(text(label, 9, Color.rgb(210,225,238), true));
        TextView val = text(value, 15, color, true); val.setMaxLines(1); val.setEllipsize(android.text.TextUtils.TruncateAt.END); box.addView(val);
        return box;
    }

    private void loadData() {
        if (loading) return;
        if (!UsageDataRepository.hasUsageAccess(this)) { render(); return; }
        loading = true;
        if (root != null && "home".equals(page)) render();
        executor.execute(() -> {
            List<AppUsage> result = UsageDataRepository.load(this, selectedRange, showSystem);
            runOnUiThread(() -> {
                usages = result == null ? new ArrayList<>() : result;
                loading = false;
                render();
            });
        });
    }

    private void beginExport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, "timescope_usage.csv");
        try { startActivityForResult(intent, REQUEST_EXPORT); }
        catch (Exception e) { Toast.makeText(this, "Не удалось открыть выбор файла", Toast.LENGTH_LONG).show(); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_EXPORT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                if (out == null) throw new IllegalStateException("Output stream is null");
                StringBuilder csv = new StringBuilder("app,package,time_ms,time_text,last_used\n");
                for (AppUsage app : usages) {
                    csv.append(csv(app.name)).append(',').append(csv(app.packageName)).append(',')
                            .append(app.foregroundMs).append(',').append(csv(UsageFormat.duration(app.foregroundMs))).append(',')
                            .append(csv(UsageFormat.dateTime(app.lastUsed))).append('\n');
                }
                out.write(csv.toString().getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this, "CSV сохранён", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Ошибка экспорта: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private String csv(String value) { return "\"" + (value == null ? "" : value.replace("\"", "\"\"")) + "\""; }
    private long totalUsage(List<AppUsage> list) { long total=0; for (AppUsage a:list) total += a.foregroundMs; return total; }
    private void savePrefs() {
        getSharedPreferences("timescope", MODE_PRIVATE).edit().putString("theme",themeMode).putString("accent",accentName).putBoolean("show_system",showSystem).apply();
    }
    private String sortLabel() { return "name".equals(sortMode) ? "По названию" : "recent".equals(sortMode) ? "Недавние" : "По времени"; }
    private void cycleSort() { sortMode = "time".equals(sortMode) ? "name" : "name".equals(sortMode) ? "recent" : "time"; }
    private void cycleRange() { int next=(selectedRange.ordinal()+1)%UsageRange.values().length; selectedRange=UsageRange.values()[next]; loadData(); }

    private LinearLayout panel() { LinearLayout p = column(); p.setBackground(roundDrawable(surface, 22, border, 1)); return p; }
    private LinearLayout column() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }
    private TextView text(String value, float size, int color, boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD)); else t.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        return t;
    }
    private TextView pill(String value, int color, int foreground) {
        TextView t=text(value,12,foreground,true); t.setGravity(Gravity.CENTER); t.setPadding(dp(13),0,dp(13),0); t.setBackground(roundDrawable(color,50,Color.TRANSPARENT,0)); return t;
    }
    private TextView actionButton(String value, int color, int foreground) {
        TextView t=pill(value,color,foreground); t.setTextSize(13); t.setHeight(dp(47)); return t;
    }
    private GradientDrawable roundDrawable(int color, int radius, int strokeColor, int strokeWidth) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); if(strokeWidth>0)d.setStroke(dp(strokeWidth),strokeColor); return d;
    }
    private GradientDrawable gradient(int[] colors, int radius) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors); d.setCornerRadius(dp(radius)); return d;
    }
    private int blend(int foreground, int background, float ratio) {
        return Color.rgb((int)(Color.red(foreground)*ratio+Color.red(background)*(1-ratio)),(int)(Color.green(foreground)*ratio+Color.green(background)*(1-ratio)),(int)(Color.blue(foreground)*ratio+Color.blue(background)*(1-ratio)));
    }
    private void addSpace(LinearLayout parent, int height) { View spacer=new View(this); parent.addView(spacer,new LinearLayout.LayoutParams(1,dp(height))); }
    private LinearLayout.LayoutParams lp(int width,int height) { return new LinearLayout.LayoutParams(width<0?width:dp(width),height<0?height:dp(height)); }
    private int dp(float value) { return (int)(value*getResources().getDisplayMetrics().density+0.5f); }
}
