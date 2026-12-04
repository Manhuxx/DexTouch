package com.dextouch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

public class TouchPadView extends View {

    public interface GestureListener {
        void onGesture(float[] coordinates, long duration);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GestureListener listener;
    private final ArrayList<Float> points = new ArrayList<>();

    private float currentX, currentY;
    private long startTime;
    private boolean touching;

    private static final int MAX_POINTS = 500;

    public TouchPadView(Context context, GestureListener listener) {
        super(context);
        this.listener = listener;
        setFocusable(true);
    }

    private void addPoint(float x, float y, boolean force) {
        if (!force && !points.isEmpty()) {
            float lastX = points.get(points.size() - 2);
            float lastY = points.get(points.size() - 1);
            float dx = x - lastX;
            float dy = y - lastY;
            float minDistance = 2f * getResources()
                .getDisplayMetrics().density;

            if (dx * dx + dy * dy < minDistance * minDistance) {
                return;
            }
        }

        if (points.size() / 2 >= MAX_POINTS) {
            points.set(points.size() - 2, x);
            points.set(points.size() - 1, y);
        } else {
            points.add(x);
            points.add(y);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(45, 55, 70));
        canvas.drawRoundRect(0, 0, w, h, 24, 24, paint);

        paint.setColor(Color.WHITE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(22);
        canvas.drawText("DexTouch TouchPad", w / 2, h / 2 - 8, paint);

        paint.setTextSize(14);
        canvas.drawText(
            "Toca · Desliza · Mantén pulsado",
            w / 2, h / 2 + 24, paint
        );

        if (touching && points.size() >= 4) {
            Path path = new Path();
            path.moveTo(points.get(0), points.get(1));

            for (int i = 2; i < points.size(); i += 2) {
                path.lineTo(points.get(i), points.get(i + 1));
            }

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4f * getResources()
                .getDisplayMetrics().density);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(Color.rgb(100, 200, 255));
            canvas.drawPath(path, paint);

            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(currentX, currentY, 8, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }

                points.clear();
                currentX = x;
                currentY = y;
                startTime = System.currentTimeMillis();
                touching = true;
                addPoint(x, y, true);
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < event.getHistorySize(); i++) {
                    addPoint(
                        event.getHistoricalX(i),
                        event.getHistoricalY(i),
                        false
                    );
                }

                currentX = x;
                currentY = y;
                addPoint(x, y, false);
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
                currentX = x;
                currentY = y;
                addPoint(x, y, true);
                touching = false;

                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }

                long duration = System.currentTimeMillis() - startTime;

                if (listener != null && getWidth() > 0 && getHeight() > 0) {
                    float[] coordinates = new float[points.size()];

                    for (int i = 0; i < points.size(); i += 2) {
                        coordinates[i] = points.get(i) / getWidth();
                        coordinates[i + 1] = points.get(i + 1) / getHeight();
                    }

                    listener.onGesture(coordinates, duration);
                }

                points.clear();
                invalidate();
                performClick();
                return true;

            case MotionEvent.ACTION_CANCEL:
                touching = false;
                points.clear();

                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }

                invalidate();
                return true;
        }

        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }
}
