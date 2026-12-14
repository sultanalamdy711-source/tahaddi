package com.tahaddi.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** خريطة المراحل: مسار متعرج يُرسم بـ Canvas مع عقد مرقمة ونجوم وأقفال. */
public class MapView extends View {
    public interface Listener { void onLevel(int level, boolean unlocked); }

    private final int n;
    private final int[] stars;
    private final int current; // أول مرحلة بلا نجوم (المفتوحة حاليًا)، أو -1
    private final Listener listener;

    private final Paint pathPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private float[] xs, ys;
    private final float radius, spacing, pad;
    private float pulse;
    private ValueAnimator anim;
    private float downX, downY;

    public MapView(Context c, int levelCount, int[] stars, Listener l) {
        super(c);
        this.n = levelCount;
        this.stars = stars;
        this.listener = l;
        int cur = -1;
        for (int i = 0; i < n; i++) if (stars[i] == 0) { cur = i + 1; break; }
        current = cur;
        radius = UI.dpf(c, 30);
        spacing = UI.dpf(c, 112);
        pad = UI.dpf(c, 80);

        pathPaint.setStyle(Paint.Style.STROKE);
        pathPaint.setStrokeWidth(UI.dpf(c, 12));
        pathPaint.setStrokeCap(Paint.Cap.ROUND);
        pathPaint.setColor(0x26FFFFFF);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(UI.dpf(c, 2));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(UI.font(c, true));
        textPaint.setTextSize(UI.dpf(c, 20));
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(UI.dpf(c, 3));
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = (int) (pad * 2 + Math.max(0, n - 1) * spacing + UI.dpf(getContext(), 20));
        setMeasuredDimension(w, h);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        xs = new float[n];
        ys = new float[n];
        for (int i = 0; i < n; i++) {
            ys[i] = h - pad - i * spacing;
            xs[i] = w / 2f + (float) Math.sin(i * 0.9) * w * 0.27f;
        }
        path.reset();
        for (int i = 0; i < n; i++) {
            if (i == 0) path.moveTo(xs[0], ys[0]);
            else {
                float my = (ys[i - 1] + ys[i]) / 2f;
                path.cubicTo(xs[i - 1], my, xs[i], my, xs[i], ys[i]);
            }
        }
    }

    public float nodeY(int level) {
        if (ys == null || level < 1 || level > n) return 0;
        return ys[level - 1];
    }

    public int currentLevel() { return current > 0 ? current : n; }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(1400);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> { pulse = (float) a.getAnimatedValue(); invalidate(); });
        anim.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (xs == null) return;
        canvas.drawPath(path, pathPaint);
        for (int i = 0; i < n; i++) drawNode(canvas, i);
    }

    private void drawNode(Canvas canvas, int i) {
        int level = i + 1;
        float x = xs[i], y = ys[i];
        boolean done = stars[i] > 0;
        boolean isCurrent = level == current;
        boolean locked = !done && !isCurrent;

        if (isCurrent) {
            ringPaint.setColor(UI.withAlpha(UI.GOLD, (int) (200 * (1 - pulse))));
            canvas.drawCircle(x, y, radius + UI.dpf(getContext(), 18) * pulse, ringPaint);
        }
        if (locked) {
            nodePaint.setColor(0x33FFFFFF);
            strokePaint.setColor(0x66FFFFFF);
        } else if (isCurrent) {
            nodePaint.setColor(UI.GOLD);
            strokePaint.setColor(0xFFFFF3C4);
        } else {
            nodePaint.setColor(0xFF14907F);
            strokePaint.setColor(UI.GOLD);
        }
        canvas.drawCircle(x, y, radius, nodePaint);
        canvas.drawCircle(x, y, radius, strokePaint);

        if (locked) {
            drawLock(canvas, x, y);
        } else {
            textPaint.setColor(isCurrent ? UI.DARK : UI.WHITE);
            float ty = y - (textPaint.descent() + textPaint.ascent()) / 2f;
            canvas.drawText(UI.num(level), x, ty, textPaint);
        }
        if (done) {
            float sr = UI.dpf(getContext(), 8);
            float gap = sr * 2.3f;
            for (int k = 0; k < 3; k++) {
                float sx = x + (k - 1) * gap;
                float sy = y + radius + sr + UI.dpf(getContext(), 4);
                starPaint.setStyle(Paint.Style.FILL);
                starPaint.setColor(k < stars[i] ? UI.GOLD : 0x40FFFFFF);
                canvas.drawPath(UI.starPath(sx, sy, sr), starPaint);
            }
        }
    }

    private void drawLock(Canvas canvas, float x, float y) {
        float u = UI.dpf(getContext(), 1);
        nodePaint.setColor(0xCCFFFFFF);
        rect.set(x - 9 * u, y - 2 * u, x + 9 * u, y + 11 * u);
        canvas.drawRoundRect(rect, 3 * u, 3 * u, nodePaint);
        strokePaint.setColor(0xCCFFFFFF);
        float old = strokePaint.getStrokeWidth();
        strokePaint.setStrokeWidth(2.5f * u);
        rect.set(x - 6 * u, y - 12 * u, x + 6 * u, y + 2 * u);
        canvas.drawArc(rect, 180, 180, false, strokePaint);
        canvas.drawLine(x - 6 * u, y - 5 * u, x - 6 * u, y - 2 * u, strokePaint);
        canvas.drawLine(x + 6 * u, y - 5 * u, x + 6 * u, y - 2 * u, strokePaint);
        strokePaint.setStrokeWidth(old);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX(); downY = e.getY();
                return true;
            case MotionEvent.ACTION_UP:
                if (xs == null) return true;
                float slop = UI.dpf(getContext(), 12);
                if (Math.abs(e.getX() - downX) > slop || Math.abs(e.getY() - downY) > slop) return true;
                for (int i = 0; i < n; i++) {
                    float dx = e.getX() - xs[i], dy = e.getY() - ys[i];
                    float hit = radius + UI.dpf(getContext(), 10);
                    if (dx * dx + dy * dy <= hit * hit) {
                        int level = i + 1;
                        boolean unlocked = stars[i] > 0 || level == current;
                        if (listener != null) listener.onLevel(level, unlocked);
                        performClick();
                        return true;
                    }
                }
                return true;
            default:
                return true;
        }
    }

    @Override public boolean performClick() { return super.performClick(); }
}
