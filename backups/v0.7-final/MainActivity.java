package com.dextouch.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.provider.Settings;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.view.View;
import android.view.WindowInsets;
import android.graphics.Point;
import android.graphics.Insets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;

public class MainActivity extends Activity {

    private LinearLayout layout;
    private TextView status;
    private TextView displays;
    private TextView testResult;
    private DisplayManager displayManager;
    private int themeMode;

    private int activeTouchDisplayId = -1;
    private int activeTouchWidth;
    private int activeTouchHeight;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences prefs =
            getSharedPreferences("settings", MODE_PRIVATE);

        themeMode = prefs.getInt("theme", 0);
        setTheme(resolveTheme(themeMode));
        super.onCreate(savedInstanceState);

        displayManager = (DisplayManager)
            getSystemService(Context.DISPLAY_SERVICE);

        ScrollView scroll = new ScrollView(this);
        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 32, 32, 32);
        scroll.addView(layout);

        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(
                WindowInsets.Type.systemBars()
            );
            v.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });

        TextView title = new TextView(this);
        title.setText("DexTouch");
        title.setTextSize(28);
        layout.addView(title);

        TextView themeLabel = new TextView(this);
        themeLabel.setText("\nAPARIENCIA");
        themeLabel.setTextSize(18);
        layout.addView(themeLabel);

        Spinner themes = new Spinner(this);
        String[] options = {"Sistema", "Claro", "Oscuro"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this,
            android.R.layout.simple_spinner_item,
            options
        );
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        );
        themes.setAdapter(adapter);
        themes.setSelection(themeMode);
        layout.addView(themes);

        themes.setOnItemSelectedListener(
            new android.widget.AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(
                    android.widget.AdapterView<?> parent,
                    View view, int position, long id
                ) {
                    if (position != themeMode) {
                        themeMode = position;
                        getSharedPreferences("settings", MODE_PRIVATE)
                            .edit().putInt("theme", themeMode).apply();
                        recreate();
                    }
                }

                @Override
                public void onNothingSelected(
                    android.widget.AdapterView<?> parent
                ) {}
            }
        );

        status = new TextView(this);
        status.setTextSize(16);
        layout.addView(status);

        TextView padTitle = new TextView(this);
        padTitle.setText("\nTOUCHPAD");
        padTitle.setTextSize(20);
        layout.addView(padTitle);

        TextView padInfo = new TextView(this);
        padInfo.setText(
            "Usa esta superficie para controlar la pantalla externa."
        );
        padInfo.setTextSize(14);
        layout.addView(padInfo);

        TouchPadView touchPad = new TouchPadView(
            this, new TouchPadView.GestureListener() {

                @Override
                public void onGesture(float[] coordinates, long duration) {
                    sendTouchPadGesture(coordinates, duration);
                }

                @Override
                public void onContinuousStart(
                    float startX, float startY,
                    float currentX, float currentY
                ) {
                    beginTouchPadContinuous(
                        startX, startY, currentX, currentY
                    );
                }

                @Override
                public void onContinuousMove(float x, float y) {
                    moveTouchPadContinuous(x, y);
                }

                @Override
                public void onContinuousEnd(float x, float y) {
                    endTouchPadContinuous(x, y);
                }

                @Override
                public void onContinuousCancel() {
                    cancelTouchPadContinuous();
                }
            }
        );

        int padHeight = (int) (260 * getResources()
            .getDisplayMetrics().density);

        LinearLayout.LayoutParams padParams =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                padHeight
            );

        padParams.setMargins(0, 16, 0, 16);
        layout.addView(touchPad, padParams);

        Button accessibility = new Button(this);
        accessibility.setText("Configurar accesibilidad");
        accessibility.setOnClickListener(v ->
            startActivity(new Intent(
                Settings.ACTION_ACCESSIBILITY_SETTINGS
            ))
        );
        layout.addView(accessibility);

        Button refresh = new Button(this);
        refresh.setText("Actualizar pantallas");
        refresh.setOnClickListener(v -> refreshDisplays());
        layout.addView(refresh);

        Button test = new Button(this);
        test.setText("PRUEBA: TOCAR CENTRO DE PANTALLA");
        test.setOnClickListener(v -> testExternal());
        layout.addView(test);

        Button hold = new Button(this);
        hold.setText("PRUEBA: MANTENER 1 SEGUNDO");
        hold.setOnClickListener(v -> testHold());
        layout.addView(hold);

        Button swipe = new Button(this);
        swipe.setText("PRUEBA: DESLIZAR");
        swipe.setOnClickListener(v -> testSwipe());
        layout.addView(swipe);

        testResult = new TextView(this);
        testResult.setTextSize(15);
        layout.addView(testResult);

        displays = new TextView(this);
        displays.setTextSize(16);
        layout.addView(displays);

        setContentView(scroll);
        scroll.requestApplyInsets();
        refreshDisplays();
    }

    private int resolveTheme(int mode) {
        if (mode == 1) {
            return android.R.style.Theme_Material_Light_NoActionBar;
        }

        if (mode == 2) {
            return android.R.style.Theme_Material_NoActionBar;
        }

        int nightMode = getResources().getConfiguration().uiMode
            & Configuration.UI_MODE_NIGHT_MASK;

        return nightMode == Configuration.UI_MODE_NIGHT_YES
            ? android.R.style.Theme_Material_NoActionBar
            : android.R.style.Theme_Material_Light_NoActionBar;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (status != null) {
            refreshDisplays();
        }
    }

    private Display findExternalDisplay() {
        Display fallback = null;
        for (Display display : displayManager.getDisplays()) {
            if (display.getDisplayId() == Display.DEFAULT_DISPLAY
                || !display.isValid()
                || display.getState() != Display.STATE_ON) {
                continue;
            }
            if ((display.getFlags() & Display.FLAG_PRESENTATION) != 0) {
                return display;
            }
            if (fallback == null) fallback = display;
        }
        return fallback;
    }

    private void refreshDisplays() {
        status.setText(
            "\nServicio de accesibilidad: " +
            (DexTouchAccessibilityService.isConnected()
                ? "CONECTADO" : "DESCONECTADO")
        );

        StringBuilder info = new StringBuilder();
        Display[] all = displayManager.getDisplays();

        info.append("\nPantallas detectadas: ")
            .append(all.length).append("\n\n");

        for (Display display : all) {
            Point size = new Point();
            display.getRealSize(size);

            info.append("Nombre: ")
                .append(display.getName()).append("\n");
            info.append("Display ID: ")
                .append(display.getDisplayId()).append("\n");
            info.append("Estado: ")
                .append(display.getState()).append("\n");
            info.append("Resolución: ")
                .append(size.x).append(" x ")
                .append(size.y).append("\n");
            info.append("Flags: ")
                .append(display.getFlags()).append("\n\n");
        }

        displays.setText(info.toString());
    }

    private void beginTouchPadContinuous(
        float startX, float startY,
        float currentX, float currentY
    ) {
        Display display = findExternalDisplay();

        if (!DexTouchAccessibilityService.isConnected()
            || display == null) {
            testResult.setText(
                "TouchPad: servicio desconectado o pantalla externa no detectada."
            );
            activeTouchDisplayId = -1;
            return;
        }

        Point size = new Point();
        display.getRealSize(size);

        if (size.x <= 0 || size.y <= 0) {
            activeTouchDisplayId = -1;
            return;
        }

        activeTouchDisplayId = display.getDisplayId();
        activeTouchWidth = size.x;
        activeTouchHeight = size.y;

        boolean accepted =
            DexTouchAccessibilityService.beginContinuous(
                activeTouchDisplayId,
                clamp(startX) * activeTouchWidth,
                clamp(startY) * activeTouchHeight,
                clamp(currentX) * activeTouchWidth,
                clamp(currentY) * activeTouchHeight
            );

        if (!accepted) {
            activeTouchDisplayId = -1;
            testResult.setText(
                "TouchPad: Android no pudo iniciar el gesto continuo."
            );
        } else {
            testResult.setText("TouchPad: arrastre continuo activo.");
        }
    }

    private void moveTouchPadContinuous(float x, float y) {
        if (activeTouchDisplayId < 0) {
            return;
        }

        DexTouchAccessibilityService.moveContinuous(
            clamp(x) * activeTouchWidth,
            clamp(y) * activeTouchHeight
        );
    }

    private void endTouchPadContinuous(float x, float y) {
        if (activeTouchDisplayId < 0) {
            return;
        }

        DexTouchAccessibilityService.endContinuous(
            clamp(x) * activeTouchWidth,
            clamp(y) * activeTouchHeight
        );

        activeTouchDisplayId = -1;
        testResult.setText("TouchPad: finalizando arrastre continuo.");
    }

    private void cancelTouchPadContinuous() {
        if (activeTouchDisplayId < 0) {
            return;
        }

        DexTouchAccessibilityService.cancelContinuous();
        activeTouchDisplayId = -1;
        testResult.setText("TouchPad: contacto cancelado.");
    }

    private void sendTouchPadGesture(
        float[] coordinates, long duration
    ) {
        Display display = findExternalDisplay();

        if (!DexTouchAccessibilityService.isConnected()
            || display == null) {
            testResult.setText(
                "TouchPad: servicio desconectado o pantalla externa no detectada."
            );
            return;
        }

        if (coordinates == null
            || coordinates.length < 4
            || coordinates.length % 2 != 0) {
            testResult.setText("TouchPad: trayectoria no válida.");
            return;
        }

        Point size = new Point();
        display.getRealSize(size);

        float[] screenPoints = new float[coordinates.length];

        for (int i = 0; i < coordinates.length; i += 2) {
            screenPoints[i] = clamp(coordinates[i]) * size.x;
            screenPoints[i + 1] = clamp(coordinates[i + 1]) * size.y;
        }

        float totalDistance = 0f;

        for (int i = 2; i < screenPoints.length; i += 2) {
            float dx = screenPoints[i] - screenPoints[i - 2];
            float dy = screenPoints[i + 1] - screenPoints[i - 1];
            totalDistance += (float) Math.sqrt(dx * dx + dy * dy);
        }

        float threshold = 24 * getResources()
            .getDisplayMetrics().density;

        boolean accepted;
        String gesture;

        if (totalDistance < threshold && duration >= 500) {
            accepted = DexTouchAccessibilityService.hold(
                display.getDisplayId(),
                screenPoints[0],
                screenPoints[1],
                Math.max(500, Math.min(duration, 60000))
            );
            gesture = "Pulsación larga";
        } else if (totalDistance < threshold) {
            accepted = DexTouchAccessibilityService.tap(
                display.getDisplayId(),
                screenPoints[0],
                screenPoints[1]
            );
            gesture = "Toque";
        } else {
            accepted = DexTouchAccessibilityService.trajectory(
                display.getDisplayId(),
                screenPoints,
                Math.max(100, Math.min(duration, 60000))
            );
            gesture = "Trayectoria (" +
                (screenPoints.length / 2) + " puntos)";
        }

        testResult.setText(
            "TouchPad — " + gesture +
            (accepted ? " enviada." : ": Android rechazó el gesto.")
        );
    }

    private float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private void testExternal() {
        Display display = findExternalDisplay();

        if (!DexTouchAccessibilityService.isConnected()) {
            testResult.setText("Error: servicio desconectado.");
            return;
        }

        if (display == null) {
            testResult.setText("No se encontró ninguna pantalla externa.");
            return;
        }

        Point size = new Point();
        display.getRealSize(size);

        boolean accepted = DexTouchAccessibilityService.tap(
            display.getDisplayId(), size.x / 2f, size.y / 2f
        );

        testResult.setText(accepted
            ? "Toque enviado. Comprueba el televisor."
            : "Android rechazó el toque.");
    }

    private void testHold() {
        Display display = findExternalDisplay();

        if (!DexTouchAccessibilityService.isConnected()
            || display == null) {
            testResult.setText(
                "Servicio desconectado o pantalla externa no detectada."
            );
            return;
        }

        Point size = new Point();
        display.getRealSize(size);

        boolean accepted = DexTouchAccessibilityService.hold(
            display.getDisplayId(),
            size.x * 0.75f, size.y * 0.74f, 1000
        );

        testResult.setText(accepted
            ? "Pulsación larga enviada. Comprueba el televisor."
            : "Android rechazó la pulsación.");
    }

    private void testSwipe() {
        Display display = findExternalDisplay();

        if (!DexTouchAccessibilityService.isConnected()
            || display == null) {
            testResult.setText(
                "Servicio desconectado o pantalla externa no detectada."
            );
            return;
        }

        Point size = new Point();
        display.getRealSize(size);

        boolean accepted = DexTouchAccessibilityService.swipe(
            display.getDisplayId(),
            size.x * 0.26f, size.y * 0.65f,
            size.x * 0.73f, size.y * 0.65f, 600
        );

        testResult.setText(accepted
            ? "Deslizamiento enviado. Comprueba el televisor."
            : "Android rechazó el deslizamiento.");
    }
}
