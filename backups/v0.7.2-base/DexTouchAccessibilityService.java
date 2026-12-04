package com.dextouch.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.PointF;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;

import java.util.ArrayList;

public class DexTouchAccessibilityService extends AccessibilityService {

    private static DexTouchAccessibilityService instance;

    private static final long SEGMENT_DURATION = 50;
    private static final long FINAL_DURATION = 20;
    private static final int MAX_PENDING_POINTS = 300;
    private static final int MAX_POINTS_PER_SEGMENT = 100;

    private boolean continuousActive = false;
    private boolean continuousInFlight = false;
    private boolean continuousFinishing = false;

    private int continuousDisplayId;
    private float lastX;
    private float lastY;
    private float flightEndX;
    private float flightEndY;

    private GestureDescription.StrokeDescription currentStroke;
    private final ArrayList<PointF> pendingPoints = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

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
        resetContinuous();
    }

    @Override
    public void onDestroy() {
        resetContinuous();

        if (instance == this) {
            instance = null;
        }

        super.onDestroy();
    }

    public static boolean isConnected() {
        return instance != null;
    }

    // V0.6: gestos individuales conservados.

    public static boolean tap(int displayId, float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        return dispatch(displayId, path, 100);
    }

    public static boolean hold(
        int displayId, float x, float y, long duration
    ) {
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

    public static boolean trajectory(
        int displayId, float[] coordinates, long duration
    ) {
        if (coordinates == null
            || coordinates.length < 4
            || coordinates.length % 2 != 0
            || coordinates.length > 1000
            || duration < 1
            || duration > 60000) {
            return false;
        }

        Path path = new Path();
        path.moveTo(coordinates[0], coordinates[1]);

        for (int i = 0; i < coordinates.length; i += 2) {
            if (!valid(coordinates[i])
                || !valid(coordinates[i + 1])) {
                return false;
            }

            if (i > 0) {
                path.lineTo(coordinates[i], coordinates[i + 1]);
            }
        }

        return dispatch(displayId, path, duration);
    }

    // V0.7: inicio de un contacto continuo.
    // El primer segmento incluye el punto inicial y el primer movimiento.

    public static boolean beginContinuous(
        int displayId,
        float startX, float startY,
        float currentX, float currentY
    ) {
        DexTouchAccessibilityService service = instance;

        if (service == null
            || service.continuousActive
            || !valid(startX) || !valid(startY)
            || !valid(currentX) || !valid(currentY)) {
            return false;
        }

        service.continuousActive = true;
        service.continuousInFlight = true;
        service.continuousFinishing = false;
        service.continuousDisplayId = displayId;

        service.lastX = startX;
        service.lastY = startY;
        service.flightEndX = currentX;
        service.flightEndY = currentY;

        Path path = new Path();
        path.moveTo(startX, startY);
        path.lineTo(currentX, currentY);

        GestureDescription.StrokeDescription stroke =
            new GestureDescription.StrokeDescription(
                path, 0, SEGMENT_DURATION, true
            );

        service.currentStroke = stroke;

        GestureDescription gesture =
            new GestureDescription.Builder()
                .setDisplayId(displayId)
                .addStroke(stroke)
                .build();

        boolean accepted = service.dispatchContinuous(gesture);

        if (!accepted) {
            service.resetContinuous();
        }

        return accepted;
    }

    // Añade puntos mientras el contacto permanece activo.

    public static void moveContinuous(float x, float y) {
        DexTouchAccessibilityService service = instance;

        if (service == null
            || !service.continuousActive
            || service.continuousFinishing
            || !valid(x) || !valid(y)) {
            return;
        }

        if (service.pendingPoints.size() >= MAX_PENDING_POINTS) {
            service.pendingPoints.remove(1);
        }

        service.pendingPoints.add(new PointF(x, y));
        service.pumpContinuous();
    }

    // Solicita el levantamiento del dedo después de procesar la cola.

    public static void endContinuous(float x, float y) {
        DexTouchAccessibilityService service = instance;

        if (service == null || !service.continuousActive) {
            return;
        }

        if (valid(x) && valid(y)) {
            service.pendingPoints.add(new PointF(x, y));
        }

        service.continuousFinishing = true;
        service.pumpContinuous();
    }

    // En ACTION_CANCEL cerramos el contacto de forma controlada.

    public static void cancelContinuous() {
        DexTouchAccessibilityService service = instance;

        if (service == null || !service.continuousActive) {
            return;
        }

        // Garantiza un segmento final si no quedan puntos pendientes.
        if (service.pendingPoints.isEmpty()) {
            float endX = service.continuousInFlight
                ? service.flightEndX : service.lastX;
            float endY = service.continuousInFlight
                ? service.flightEndY : service.lastY;

            service.pendingPoints.add(new PointF(endX, endY));
        }

        service.continuousFinishing = true;
        service.pumpContinuous();
    }

    private void pumpContinuous() {
        if (!continuousActive || continuousInFlight) {
            return;
        }

        boolean hasPoints = !pendingPoints.isEmpty();

        if (!hasPoints && !continuousFinishing) {
            return;
        }

        Path path = new Path();
        path.moveTo(lastX, lastY);

        float endX = lastX;
        float endY = lastY;

        int count = 0;

        while (!pendingPoints.isEmpty()
            && count < MAX_POINTS_PER_SEGMENT) {

            PointF point = pendingPoints.remove(0);

            path.lineTo(point.x, point.y);

            endX = point.x;
            endY = point.y;
            count++;
        }

        boolean finalSegment =
            continuousFinishing && pendingPoints.isEmpty();

        long duration = finalSegment
            ? FINAL_DURATION
            : SEGMENT_DURATION;

        try {
            GestureDescription.StrokeDescription nextStroke =
                currentStroke.continueStroke(
                    path, 0, duration, !finalSegment
                );

            GestureDescription gesture =
                new GestureDescription.Builder()
                    .setDisplayId(continuousDisplayId)
                    .addStroke(nextStroke)
                    .build();

            currentStroke = nextStroke;
            continuousInFlight = true;
            flightEndX = endX;
            flightEndY = endY;

            if (!dispatchContinuous(gesture)) {
                resetContinuous();
            }

        } catch (IllegalStateException | IllegalArgumentException e) {
            resetContinuous();
        }
    }

    private boolean dispatchContinuous(
        GestureDescription gesture
    ) {
        return dispatchGesture(
            gesture,
            new GestureResultCallback() {

                @Override
                public void onCompleted(GestureDescription completed) {
                    if (!continuousActive) {
                        return;
                    }

                    continuousInFlight = false;
                    lastX = flightEndX;
                    lastY = flightEndY;

                    if (continuousFinishing
                        && pendingPoints.isEmpty()
                        && currentStroke != null
                        && !currentStroke.willContinue()) {
                        resetContinuous();
                        return;
                    }

                    pumpContinuous();
                }

                @Override
                public void onCancelled(GestureDescription cancelled) {
                    resetContinuous();
                }
            },
            mainHandler
        );
    }

    private void resetContinuous() {
        continuousActive = false;
        continuousInFlight = false;
        continuousFinishing = false;

        currentStroke = null;
        pendingPoints.clear();

        lastX = 0;
        lastY = 0;
        flightEndX = 0;
        flightEndY = 0;
    }

    private static boolean valid(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    // Motor original V0.6.

    private static boolean dispatch(
        int displayId, Path path, long duration
    ) {
        if (instance == null
            || duration < 1
            || duration > 60000) {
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
