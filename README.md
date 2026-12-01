# GrexID Security Explorer para Android (archivada)

> **Estado: discontinuada.** Esta aplicación Android se conserva aquí como referencia y ya no recibe mejoras ni correcciones.

Cliente Android nativo de consulta para GrexID, desarrollado con Kotlin y Jetpack Compose. Consulta directamente la API oficial por HTTPS y muestra los recursos disponibles para la clave API configurada.

## Funciones

- Resumen de seguridad, alertas, directorio, rutas de ataque, soluciones y cumplimiento.
- Interfaz en español e inglés, tema claro y oscuro, y escenarios de demostración en modo TEST.
- Caché local para consultar información previamente descargada sin conexión.
- Clave API protegida con Android Keystore; no está incluida en el código ni en la aplicación.
- Consultas de solo lectura: la aplicación no modifica Active Directory ni ejecuta remediaciones.

## Requisitos

- Android Studio compatible con Android Gradle Plugin 9.4.1.
- Android SDK 37 y JDK 25 (el wrapper de Gradle configura la versión del daemon del proyecto).
- Acceso a GrexID y una clave API personal activa para consultar datos reales.

## Compilar

1. Clona este repositorio y ábrelo en Android Studio.
2. Instala los componentes del SDK que solicite el IDE y espera a que termine la sincronización de Gradle.
3. Para generar una APK de depuración, ejecuta `gradlew.bat assembleDebug` en Windows o `./gradlew assembleDebug` en macOS/Linux.
4. La APK de depuración se genera en `app/build/outputs/apk/debug/`.
5. Instala la APK en un dispositivo de pruebas y configura tu clave API desde **Ajustes**.

Para generar una APK de publicación firmada, prepara una clave de distribución local y sigue [la guía de firma](SIGNING.md). Después ejecuta `gradlew.bat assembleRelease` en Windows o `./gradlew assembleRelease` en macOS/Linux. La APK se genera en `app/build/outputs/apk/release/`.

La APK de depuración sirve para pruebas y no debe tratarse como una versión de producción. No subas el almacén de claves ni `keystore.properties` a GitHub.

## Datos y privacidad

La clave API debe introducirla cada persona usuaria en su propio dispositivo. No la guardes en el repositorio, capturas, incidencias ni archivos compartidos. La aplicación realiza consultas HTTPS a `portal.grexid.eu`; los permisos efectivos dependen de GrexID.

## Licencia

Este repositorio no incluye una licencia de código abierto. La publicación del código no concede permiso para reutilizar, modificar o redistribuir la aplicación. Los nombres, logotipos y marcas de GrexID pertenecen a sus titulares.
