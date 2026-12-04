# DexTouch

**Herramienta experimental para llevar la interacción táctil a Samsung DeX y otras pantallas externas Android.**

DexTouch es un proyecto Android que busca permitir el uso de juegos y aplicaciones que necesitan entradas táctiles reales desde una pantalla externa, utilizando el teléfono como superficie de control.

El objetivo es ofrecer una experiencia similar a tocar directamente la pantalla: iniciar un contacto, mantenerlo, desplazarlo y finalizarlo de forma natural.

## Estado del proyecto

**Desarrollo experimental — serie 0.7.x**

Se han implementado y probado diferentes métodos de captura y envío de gestos. Sin embargo, la continuidad de los contactos táctiles todavía necesita mejoras.

El proyecto no se considera todavía una versión estable ni está preparado para distribución general.

## Objetivos

- Enviar gestos táctiles a una pantalla externa.
- Detectar dinámicamente la pantalla externa.
- Permitir toques, pulsaciones mantenidas y desplazamientos.
- Mantener la continuidad del contacto durante el movimiento.
- Finalizar el contacto al levantar el dedo.
- Funcionar sin acceso root.
- Ser compatible con diferentes juegos y aplicaciones.
- Mantener una arquitectura sencilla y ampliable.

## Arquitectura

DexTouch está desarrollado en Java y utiliza los servicios de accesibilidad de Android.

| Archivo | Responsabilidad |
|---|---|
| `MainActivity.java` | Actividad principal e interfaz. |
| `TouchPadView.java` | Captura de las interacciones táctiles. |
| `DexTouchAccessibilityService.java` | Gestiona el envío de gestos a la pantalla externa. |

La configuración del servicio se encuentra en:

`app/src/main/res/xml/accessibility_service.xml`

## Requisitos

- Dispositivo Android compatible.
- Android 11 o posterior como referencia de compatibilidad.
- Pantalla externa compatible, por ejemplo Samsung DeX.
- Servicio de accesibilidad de DexTouch habilitado.

No requiere root para el funcionamiento basado en accesibilidad.

## Estructura

```text
DexTouch/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/dextouch/app/
│       │   ├── MainActivity.java
│       │   ├── TouchPadView.java
│       │   └── DexTouchAccessibilityService.java
│       └── res/
│           ├── values/strings.xml
│           └── xml/accessibility_service.xml
├── backups/
└── README.md
```
## Compilación manual en Termux

DexTouch puede compilarse directamente desde Android utilizando Termux, sin Gradle ni un ordenador.

### Requisitos

- OpenJDK y javac.
- Android SDK Platform 36 (`android.jar`).
- AAPT2 compatible con Termux.
- D8, zipalign y apksigner.
- Una clave propia de firma para generar APK instalables.

El directorio `tools/` contiene herramientas locales y no está incluido en el repositorio público. Cada desarrollador debe preparar su propio entorno.

### Compatibilidad de AAPT2 en Termux

AAPT2 puede presentar errores de compatibilidad con las bibliotecas de Termux. DexTouch utiliza dependencias aisladas para resolver este problema sin modificar las bibliotecas del sistema.

Versiones verificadas:

| Paquete | Versión |
|---|---|
| abseil-cpp | 20260817.0 |
| libprotobuf | 2:36.2-1 |
| fmt | 1:12.2.1 |

#### Preparar las dependencias

```bash
cd ~/DexTouch/tools
mkdir -p abseil-new
cd abseil-new
apt download abseil-cpp=20260817.0 libprotobuf=2:36.2-1 fmt=1:12.2.1
for package in ./*.deb; do dpkg-deb -x "$package" root; done
```

#### Crear el wrapper AAPT2

```bash
cd ~/DexTouch
cat > tools/aapt2 <<'EOF'
#!/data/data/com.termux/files/usr/bin/bash
ROOT="$HOME/DexTouch/tools/abseil-new/root/data/data/com.termux/files/usr/lib"
export LD_LIBRARY_PATH="$ROOT:$PREFIX/lib"
exec "$PREFIX/bin/aapt2" "$@"
EOF
chmod +x tools/aapt2
```

#### Verificar

```bash
tools/aapt2 version
```

La versión comprobada es AAPT2 2.20-android-16.0.0_r4. También se verificó la compilación y el enlace de los recursos reales del proyecto.

**Importante:** las dependencias se extraen localmente y no se instalan en Termux. El directorio `tools/` está excluido de Git mediante `.gitignore`.


### 1. Compilar recursos

```bash
cd ~/DexTouch
mkdir -p build/classes build/dex output

tools/aapt2 compile \
  --dir app/src/main/res \
  -o build/resources.zip

tools/aapt2 link \
  -o build/unsigned.apk \
  --manifest app/src/main/AndroidManifest.xml \
  -I tools/android-36/android.jar \
  --min-sdk-version 30 \
  --target-sdk-version 36 \
  build/resources.zip
javac -source 8 -target 8 \
  -classpath tools/android-36/android.jar \
  -d build/classes \
  $(find app/src/main/java -name "*.java")

d8 --lib tools/android-36/android.jar \
  --min-api 30 \
  --output build/dex \
  $(find build/classes -name "*.class")
cp build/unsigned.apk build/DexTouch-unsigned.apk

cd build/dex
zip -q ../DexTouch-unsigned.apk classes.dex
cd ~/DexTouch

zipalign -f 4 \
  build/DexTouch-unsigned.apk \
  output/DexTouch-aligned.apk

read -rsp "Contraseña del keystore: " KS_PASS
echo
read -rsp "Contraseña de la clave: " KEY_PASS
echo

apksigner sign \
  --ks dex-touch.keystore \
  --ks-key-alias dextouch \
  --ks-pass env:KS_PASS \
  --key-pass env:KEY_PASS \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out output/DexTouch.apk \
  output/DexTouch-aligned.apk

unset KS_PASS KEY_PASS

apksigner verify --verbose output/DexTouch.apk

```
