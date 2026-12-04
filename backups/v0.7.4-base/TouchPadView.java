package com.dextouch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

public class TouchPadView extends View {

    public interface GestureListener {
        void onGesture(float[] coordinates, long duration);

        default void onContinuousStart(
            float startX, float startY,
            float currentX, float currentY
        ) {}

        default void onContinuousMove(float x, float y) {}

        default void onContinuousEnd(float x, float y) {}

        default void onContinuousCancel() {}
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GestureListener listener;
    private final ArrayList<Float> points = new ArrayList<>();

    private float currentX, currentY;
    private float startX, startY;
    private float pauseX, pauseY;
    private long startTime;

    private boolean touching;
    private boolean continuousStarted;
    private boolean continuousPaused;

    private static final int MAX_POINTS = 500;
    private static final float START_THRESHOLD_DP = 3f;
    private static final long INACTIVITY_TIMEOUT_MS = 300;

    private final Handler inactivityHandler =
        new Handler(Looper.getMainLooper());

    private final Runnable inactivityRunnable = new Runnable() {
        @Override
        public void run() {
            if (!touching || !continuousStarted || continuousPaused) {
                return;
            }

            continuousPaused = true;
            pauseX = currentX;
            pauseY = currentY;

            if (listener != null) {
                listener.onContinuousEnd(
                    normalizedX(currentX),
                    normalizedY(currentY)
                );
            }
        }
    };

    public TouchPadView(Context context, GestureListener listener) {
        super(context);
        this.listener = listener;
        setFocusable(true);
    }

    private void scheduleInactivityRelease() {
        inactivityHandler.removeCallbacks(inactivityRunnable);
        inactivityHandler.postDelayed(
            inactivityRunnable,
            INACTIVITY_TIMEOUT_MS
        );
    }

    private float movementThreshold() {
        return START_THRESHOLD_DP *
            getResources().getDisplayMetrics().density;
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

    private float normalizedX(float x) {
        return getWidth() > 0 ? x / getWidth() : 0;
    }

    private float normalizedY(float y) {
        return getHeight() > 0 ? y / getHeight() : 0;
    }

    private void processPoint(float x, float y) {
        addPoint(x, y, false);

        if (!continuousStarted) {
            float dx = x - startX;
            float dy = y - startY;
            float threshold = movementThreshold();

            if (dx * dx + dy * dy >= threshold * threshold) {
                continuousStarted = true;
                continuousPaused = false;

                if (listener != null) {
                    listener.onContinuousStart(
                        normalizedX(startX),
                        normalizedY(startY),
                        normalizedX(x),
                        normalizedY(y)
                    );
                }

                scheduleInactivityRelease();
            }

        } else if (continuousPaused) {
            float dx = x - pauseX;
            float dy = y - pauseY;
            float threshold = movementThreshold();

            if (dx * dx + dy * dy >= threshold * threshold) {
                continuousPaused = false;

                if (listener != null) {
                    listener.onContinuousStart(
                        normalizedX(pauseX),
                        normalizedY(pauseY),
                        normalizedX(x),
                        normalizedY(y)
                    );
                }

                scheduleInactivityRelease();
            }

        } else {
            if (listener != null) {
                listener.onContinuousMove(
                    normalizedX(x),
                    normalizedY(y)
                );
            }

            scheduleInactivityRelease();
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
                inactivityHandler.removeCallbacks(inactivityRunnable);

                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }

                points.clear();

                startX = x;
                startY = y;
                currentX = x;
                currentY = y;

                startTime = System.currentTimeMillis();
                touching = true;
                continuousStarted = false;
                continuousPaused = false;

                addPoint(x, y, true);
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < event.getHistorySize(); i++) {
                    processPoint(
                        event.getHistoricalX(i),
                        event.getHistoricalY(i)
                    );
                }

                currentX = x;
                currentY = y;

                processPoint(x, y);
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
                inactivityHandler.removeCallbacks(inactivityRunnable);

                currentX = x;
                currentY = y;

                addPoint(x, y, true);
                touching = false;

                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }

                if (listener != null && getWidth() > 0 && getHeight() > 0) {
                    if (continuousStarted && !continuousPaused) {
                        listener.onContinuousEnd(
                            normalizedX(x),
                            normalizedY(y)
                        );
                    } else if (!continuousStarted) {
                        long duration =
                            System.currentTimeMillis() - startTime;

                        float[] coordinates = new float[points.size()];

                        for (int i = 0; i < points.size(); i += 2) {
                            coordinates[i] = normalizedX(points.get(i));
                            coordinates[i + 1] = normalizedY(points.get(i + 1));
                        }

                        listener.onGesture(coordinates, duration);
                    }
                }

                points.clear();
                continuousStarted = false;
                continuousPaused = false;

                invalidate();
                performClick();
                return true;

            case MotionEvent.ACTION_CANCEL:
                inactivityHandler.removeCallbacks(inactivityRunnable);
                touching = false;

                if (continuousStarted && !continuousPaused && listener != null) {
                    listener.onContinuousCancel();
                }

                continuousStarted = false;
                continuousPaused = false;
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
