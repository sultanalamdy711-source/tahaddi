package com.tahaddi.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

public class StarView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean earned;

    public StarView(Context c, boolean earned) {
        super(c);
        this.earned = earned;
    }

    public void setEarned(boolean e) { earned = e; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        float r = Math.min(getWidth(), getHeight()) / 2f;
        Path p = UI.starPath(getWidth() / 2f, getHeight() / 2f + r * 0.06f, r * 0.95f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(earned ? UI.GOLD : 0x33FFFFFF);
        canvas.drawPath(p, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(UI.dpf(getContext(), 1.5f));
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(earned ? 0xFFFFF3C4 : 0x55FFFFFF);
        canvas.drawPath(p, paint);
    }
}
