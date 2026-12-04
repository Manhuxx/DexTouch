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
