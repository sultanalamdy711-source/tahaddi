package com.tahaddi.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** مؤقت دائري يعرض الثواني المتبقية. */
public class CircleTimerView extends View {
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private long total = 30000, left = 30000;

    public CircleTimerView(Context c) {
        super(c);
        float sw = UI.dpf(c, 4);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(sw);
        ring.setColor(0x33FFFFFF);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(sw);
        arc.setStrokeCap(Paint.Cap.ROUND);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTypeface(UI.font(c, true));
        txt.setTextSize(UI.dpf(c, 14));
        txt.setColor(UI.WHITE);
    }

    public void set(long leftMs, long totalMs) {
        left = Math.max(0, leftMs);
        total = Math.max(1, totalMs);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float pad = UI.dpf(getContext(), 4);
        oval.set(pad, pad, getWidth() - pad, getHeight() - pad);
        canvas.drawOval(oval, ring);
        float frac = left / (float) total;
        arc.setColor(frac > 0.3f ? UI.GOLD : UI.CORAL);
        canvas.drawArc(oval, -90, 360f * frac, false, arc);
        String s = UI.num((left + 999) / 1000);
        float y = getHeight() / 2f - (txt.descent() + txt.ascent()) / 2f;
        canvas.drawText(s, getWidth() / 2f, y, txt);
    }
}
