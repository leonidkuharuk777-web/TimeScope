package com.timescope.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.List;

public final class DistributionChartView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private List<AppUsage> data;
    private final int[] palette;
    private final int centerText;
    private final int subText;
    private final float density;

    public DistributionChartView(Context context, List<AppUsage> data, int accent, int text, int secondary) {
        super(context);
        this.data = data;
        this.density = getResources().getDisplayMetrics().density;
        this.centerText = text;
        this.subText = secondary;
        this.palette = new int[]{accent, 0xFFA58BFF, 0xFF68B5FF, 0xFFFFA56B, 0xFFAAD66F, 0xFFFF8EAA};
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(getWidth() * .28f, getHeight() * .36f);
        float stroke = 15f * density;
        RectF bounds = new RectF(cx-radius, cy-radius, cx+radius, cy+radius);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0x223F526B);
        canvas.drawArc(bounds, 0, 360, false, paint);
        long total = 0;
        if (data != null) for (int i=0;i<Math.min(5,data.size());i++) total += data.get(i).foregroundMs;
        if (total > 0) {
            float angle = -90f;
            for (int i=0;i<Math.min(5,data.size());i++) {
                float sweep = 360f * data.get(i).foregroundMs / total;
                paint.setColor(palette[i % palette.length]);
                canvas.drawArc(bounds, angle + 1.8f, Math.max(0f,sweep - 3.6f), false, paint);
                angle += sweep;
            }
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        paint.setTextSize(12f*density);
        paint.setColor(centerText);
        canvas.drawText("ТОП", cx, cy - 1f*density, paint);
        paint.setTextSize(9f*density);
        paint.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL));
        paint.setColor(subText);
        canvas.drawText("приложений", cx, cy + 15f*density, paint);
    }
}
