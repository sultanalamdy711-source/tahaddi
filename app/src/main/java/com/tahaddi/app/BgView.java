package com.tahaddi.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** خلفية: تدرج زمردي إلى أخضر مزرق، بقع ذهبية خفيفة، وزخرفة هندسية إسلامية شفافة. */
public class BgView extends View {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blobPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RadialGradient[] blobs;
    private float[][] blobPos;

    public BgView(Context c) {
        super(c);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(UI.dpf(c, 1f));
        linePaint.setColor(0x0FFFFFFF);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        fillPaint.setShader(new LinearGradient(0, 0, w * 0.5f, h,
                UI.BG_TOP, UI.BG_BOTTOM, Shader.TileMode.CLAMP));
        blobPos = new float[][]{{w * 0.88f, h * 0.10f, w * 0.65f},
                {w * 0.05f, h * 0.55f, w * 0.55f},
                {w * 0.95f, h * 0.95f, w * 0.6f}};
        blobs = new RadialGradient[blobPos.length];
        for (int i = 0; i < blobPos.length; i++) {
            blobs[i] = new RadialGradient(blobPos[i][0], blobPos[i][1], blobPos[i][2],
                    new int[]{0x33E8C468, 0x00E8C468}, null, Shader.TileMode.CLAMP);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        canvas.drawRect(0, 0, w, h, fillPaint);
        if (blobs != null) {
            for (int i = 0; i < blobs.length; i++) {
                blobPaint.setShader(blobs[i]);
                canvas.drawCircle(blobPos[i][0], blobPos[i][1], blobPos[i][2], blobPaint);
            }
        }
        // زخرفة: نجمة ثمانية (مربعان متداخلان) في كل خلية
        float tile = UI.dpf(getContext(), 120);
        float s = tile * 0.28f;
        for (float cy = tile / 2; cy < h + tile; cy += tile) {
            for (float cx = tile / 2; cx < w + tile; cx += tile) {
                canvas.drawRect(cx - s, cy - s, cx + s, cy + s, linePaint);
                canvas.save();
                canvas.rotate(45, cx, cy);
                canvas.drawRect(cx - s, cy - s, cx + s, cy + s, linePaint);
                canvas.restore();
                canvas.drawCircle(cx, cy, s * 1.45f, linePaint);
            }
        }
    }
}
