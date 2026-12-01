# GrexID Security Explorer para Android (archivada)

**Estado: discontinuada.** Se conserva como referencia; ya no recibe mejoras ni correcciones.

Aplicación Android nativa de consulta para GrexID, creada con Kotlin y Jetpack Compose. Solo lectura: no modifica Active Directory ni ejecuta remediaciones.

## Descargar e instalar

Descarga la APK publicada desde [Versiones](https://github.com/dewasha40/GrexID-Android/releases/tag/android-v1.0) y ábrela en tu dispositivo Android. Puede que Android te pida permitir la instalación desde esa fuente.

## Compilar una APK de prueba

Necesitas Android Studio, Android SDK 37 y JDK 25. Abre la carpeta del proyecto en Android Studio y deja que termine la sincronización. En Windows, abre PowerShell en esa carpeta y ejecuta:

```powershell
.\gradlew.bat assembleDebug
```

La APK se crea en `app/build/outputs/apk/debug/app-debug.apk`. Para probarla, pulsa **Run** en Android Studio con un dispositivo conectado o un emulador abierto.

En macOS o Linux, ejecuta `./gradlew assembleDebug` desde la carpeta del proyecto.

## Primer uso

1. Abre **Ajustes** y selecciona **Español** o **English** (el valor inicial es español).
2. Para explorar sin conectar con GrexID, activa **Modo de pruebas**. Los datos TEST son ficticios y están separados de los reales.
3. Para datos reales, configura tu clave API personal en **Ajustes**. Se guarda cifrada en el dispositivo con Android Keystore.
4. Vuelve a **Inicio** y pulsa **Actualizar datos**.

No compartas tu clave API ni la guardes en el repositorio. La aplicación consulta GrexID por HTTPS; los datos disponibles dependen de los permisos de esa clave. Parte de la información descargada puede quedar en una copia local para consultas posteriores.

## Qué incluye

- **Inicio:** resumen, alertas y cumplimiento.
- **Directorio:** búsqueda de usuarios y grupos, indicadores y detalles disponibles.
- **Grafo:** consulta de rutas entre dos objetos.
- **Soluciones:** recomendaciones recibidas desde GrexID; revisa su detalle antes de decidir cambios.
- **Ajustes:** clave API, idioma, tema, colores y modo de pruebas.

## Código fuente

La guía bilingüe de estructura y compilación está en [español](docs/ESTRUCTURA-Y-COMPILACION.md) y [English](docs/SOURCE-AND-BUILD.en.md). La guía de firma de publicación está en [SIGNING.md](SIGNING.md).

## Manuales de usuario

- [Manual ilustrado en español (PDF)](docs/manual-usuario-es.pdf)
- [Illustrated user guide in English (PDF)](docs/user-guide-en.pdf)

## Licencia

Este repositorio no incluye una licencia de código abierto. La publicación del código no concede permiso para reutilizar, modificar o redistribuir la aplicación. Los nombres, logotipos y marcas de GrexID pertenecen a sus titulares.
