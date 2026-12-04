package com.dextouch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;

public class TouchPadView extends View {

    public interface GestureListener {
        void onGesture(
            float x1, float y1,
            float x2, float y2,
            long duration
        );
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GestureListener listener;

    private float startX, startY;
    private float currentX, currentY;
    private long startTime;
    private boolean touching;

    public TouchPadView(Context context, GestureListener listener) {
        super(context);
        this.listener = listener;
        setFocusable(true);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();

        paint.setColor(Color.rgb(45, 55, 70));
        canvas.drawRoundRect(0, 0, w, h, 24, 24, paint);

        paint.setColor(Color.rgb(255, 255, 255));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(22);
        canvas.drawText("DexTouch TouchPad", w / 2, h / 2 - 8, paint);

        paint.setTextSize(14);
        canvas.drawText(
            "Toca · Desliza · Mantén pulsado",
            w / 2, h / 2 + 24, paint
        );

        if (touching) {
            paint.setColor(Color.rgb(100, 200, 255));
            canvas.drawCircle(currentX, currentY, 12, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                startX = currentX = x;
                startY = currentY = y;
                startTime = System.currentTimeMillis();
                touching = true;
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                currentX = x;
                currentY = y;
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
                currentX = x;
                currentY = y;
                touching = false;
                getParent().requestDisallowInterceptTouchEvent(false);

                long duration =
                    System.currentTimeMillis() - startTime;

                if (listener != null) {
                    listener.onGesture(
                        startX / getWidth(),
                        startY / getHeight(),
                        currentX / getWidth(),
                        currentY / getHeight(),
                        duration
                    );
                }

                invalidate();
                performClick();
                return true;

            case MotionEvent.ACTION_CANCEL:
                touching = false;
                getParent().requestDisallowInterceptTouchEvent(false);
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
