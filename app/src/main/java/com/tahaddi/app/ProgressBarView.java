package com.tahaddi.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class ProgressBarView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float progress;

    public ProgressBarView(Context c) {
        super(c);
        track.setColor(0x33FFFFFF);
        bar.setColor(UI.GOLD);
    }

    public void setProgress(float p) {
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    public void setBarColor(int color) { bar.setColor(color); invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        float h = getHeight(), w = getWidth(), rad = h / 2f;
        r.set(0, 0, w, h);
        canvas.drawRoundRect(r, rad, rad, track);
        if (progress > 0) {
            // التقدم من اليمين لليسار في الواجهة العربية
            float fw = Math.max(h, w * progress);
            if (getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) r.set(w - fw, 0, w, h);
            else r.set(0, 0, fw, h);
            canvas.drawRoundRect(r, rad, rad, bar);
        }
    }
}
