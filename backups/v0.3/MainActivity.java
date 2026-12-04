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
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;

import android.graphics.Point;
import android.graphics.Insets;
import android.view.WindowInsets;

public class MainActivity extends Activity {

    private LinearLayout layout;
    private TextView status;
    private TextView displays;
    private TextView testResult;
    private DisplayManager displayManager;
    private int themeMode;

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
        test.setText("PRUEBA: TOCAR CENTRO DE LG");
        test.setOnClickListener(v -> testLG());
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

    private Display findLGDisplay() {
        for (Display display : displayManager.getDisplays()) {
            if (display.getName().contains("LG")) {
                return display;
            }
        }
        return null;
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
            info.append("Resolución: ")
                .append(size.x).append(" x ")
                .append(size.y).append("\n");
            info.append("Flags: ")
                .append(display.getFlags()).append("\n\n");
        }

        displays.setText(info.toString());
    }

    private void testLG() {
        Display display = findLGDisplay();

        if (!DexTouchAccessibilityService.isConnected()) {
            testResult.setText("Error: servicio desconectado.");
            return;
        }

        if (display == null) {
            testResult.setText("No se encontró la pantalla LG.");
            return;
        }

        boolean accepted = DexTouchAccessibilityService.tap(
            display.getDisplayId(), 960, 540
        );

        testResult.setText(accepted
            ? "Toque enviado. Comprueba el televisor."
            : "Android rechazó el toque.");
    }

    private void testHold() {
        Display display = findLGDisplay();

        if (!DexTouchAccessibilityService.isConnected()
            || display == null) {
            testResult.setText("Servicio desconectado o LG no detectada.");
            return;
        }

        boolean accepted = DexTouchAccessibilityService.hold(
            display.getDisplayId(), 1500, 800, 1000
        );

        testResult.setText(accepted
            ? "Pulsación larga enviada. Comprueba el televisor."
            : "Android rechazó la pulsación.");
    }

    private void testSwipe() {
        Display display = findLGDisplay();

        if (!DexTouchAccessibilityService.isConnected()
            || display == null) {
            testResult.setText("Servicio desconectado o LG no detectada.");
            return;
        }

        boolean accepted = DexTouchAccessibilityService.swipe(
            display.getDisplayId(),
            500, 700, 1400, 700, 600
        );

        testResult.setText(accepted
            ? "Deslizamiento enviado. Comprueba el televisor."
            : "Android rechazó el deslizamiento.");
    }
}
