package com.idlvpn.premium.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.net.TrafficStats;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;

public class SpeedGraphView extends View {
    private static final int MAX_POINTS = 36;
    private final float[] speedsKbps = new float[MAX_POINTS];
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath = new Path();
    private final Path fillPath = new Path();

    private long lastTotalBytes = -1;
    private long lastSampleTimeMs = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            sampleTraffic();
            invalidate();
            handler.postDelayed(this, 1000);
        }
    };

    public SpeedGraphView(Context context) {
        super(context);
        init(context);
    }

    public SpeedGraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public SpeedGraphView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float density = context.getResources().getDisplayMetrics().density;

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.0f * density);
        linePaint.setColor(Color.parseColor("#00E5FF"));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(0.8f * density);
        gridPaint.setColor(Color.parseColor("#2200E5FF"));

        labelPaint.setColor(Color.parseColor("#90CAF9"));
        labelPaint.setTextSize(9.5f * density);
    }

    private void sampleTraffic() {
        long rx = TrafficStats.getTotalRxBytes();
        long tx = TrafficStats.getTotalTxBytes();
        long now = System.currentTimeMillis();

        if (rx == TrafficStats.UNSUPPORTED || tx == TrafficStats.UNSUPPORTED) {
            pushSpeed(0f);
            return;
        }

        long total = rx + tx;
        float kbps = 0f;
        if (lastTotalBytes >= 0 && now > lastSampleTimeMs) {
            long deltaBytes = Math.max(0L, total - lastTotalBytes);
            double deltaSec = (now - lastSampleTimeMs) / 1000.0;
            kbps = (float) ((deltaBytes / 1024.0) / deltaSec);
        }
        lastTotalBytes = total;
        lastSampleTimeMs = now;
        pushSpeed(Math.min(kbps, 1200f));
    }

    private void pushSpeed(float val) {
        System.arraycopy(speedsKbps, 1, speedsKbps, 0, MAX_POINTS - 1);
        speedsKbps[MAX_POINTS - 1] = val;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        running = true;
        lastTotalBytes = -1;
        handler.post(ticker);
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        handler.removeCallbacks(ticker);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        float leftMargin = 54f * density;
        float rightMargin = 10f * density;
        float topMargin = 10f * density;
        float bottomMargin = 12f * density;

        float chartW = Math.max(1f, w - leftMargin - rightMargin);
        float chartH = Math.max(1f, h - topMargin - bottomMargin);
        float baselineY = topMargin + chartH;

        String[] labels = {"1,2 MB/s", "1000 KB/s", "800 KB/s", "600 KB/s", "400 KB/s", "200 KB/s", "0 KB/s"};
        for (int i = 0; i < labels.length; i++) {
            float y = topMargin + (chartH * i / (labels.length - 1));
            canvas.drawText(labels[i], 4f * density, y + 3f * density, labelPaint);
            canvas.drawLine(leftMargin, y, w - rightMargin, y, gridPaint);
        }

        wavePath.reset();
        fillPath.reset();
        float stepX = chartW / (MAX_POINTS - 1);

        for (int i = 0; i < MAX_POINTS; i++) {
            float x = leftMargin + (i * stepX);
            float ratio = speedsKbps[i] / 1200f;
            float y = baselineY - (ratio * chartH);

            if (i == 0) {
                wavePath.moveTo(x, y);
                fillPath.moveTo(x, baselineY);
                fillPath.lineTo(x, y);
            } else {
                float prevX = leftMargin + ((i - 1) * stepX);
                float prevRatio = speedsKbps[i - 1] / 1200f;
                float prevY = baselineY - (prevRatio * chartH);
                float midX = (prevX + x) * 0.5f;
                wavePath.cubicTo(midX, prevY, midX, y, x, y);
                fillPath.cubicTo(midX, prevY, midX, y, x, y);
            }
        }

        fillPath.lineTo(leftMargin + chartW, baselineY);
        fillPath.close();

        fillPaint.setShader(new LinearGradient(
                0, topMargin, 0, baselineY,
                Color.parseColor("#5500E5FF"),
                Color.parseColor("#0500E5FF"),
                Shader.TileMode.CLAMP
        ));

        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(wavePath, linePaint);
    }
}
