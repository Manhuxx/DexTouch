package com.dextouch.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

public class DexTouchAccessibilityService extends AccessibilityService {

    private static DexTouchAccessibilityService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        if (instance == this) {
            instance = null;
        }
        super.onDestroy();
    }

    public static boolean isConnected() {
        return instance != null;
    }

    public static boolean tap(int displayId, float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        return dispatch(displayId, path, 100);
    }

    public static boolean hold(int displayId, float x, float y, long duration) {
        Path path = new Path();
        path.moveTo(x, y);
        return dispatch(displayId, path, duration);
    }

    public static boolean swipe(
        int displayId,
        float x1, float y1,
        float x2, float y2,
        long duration
    ) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        return dispatch(displayId, path, duration);
    }

    private static boolean dispatch(
        int displayId, Path path, long duration
    ) {
        if (instance == null || duration < 1 || duration > 60000) {
            return false;
        }

        GestureDescription gesture =
            new GestureDescription.Builder()
                .setDisplayId(displayId)
                .addStroke(
                    new GestureDescription.StrokeDescription(
                        path, 0, duration
                    )
                )
                .build();

        return instance.dispatchGesture(gesture, null, null);
    }
}
