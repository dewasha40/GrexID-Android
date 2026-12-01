# Guía sencilla de código y compilación

GrexID Security Explorer para Android es una aplicación nativa de solo lectura. Está archivada y se conserva como referencia.

## Compilar para probar

### Opción A: Android Studio

1. Instala Android Studio, Android SDK 37 y JDK 25.
2. Clona el repositorio y abre su carpeta raíz (donde está `settings.gradle.kts`).
3. Espera a que termine la sincronización de Gradle. Si Android Studio pide instalar componentes del SDK o aceptar licencias, sigue sus indicaciones.
4. Conecta un teléfono Android con depuración USB o inicia un emulador.
5. Pulsa **Run** para compilar e instalar la app.

### Opción B: comando

Desde la carpeta del proyecto:

```powershell
# Windows
.\gradlew.bat assembleDebug

# macOS o Linux
./gradlew assembleDebug
```

La APK de prueba aparece en `app/build/outputs/apk/debug/app-debug.apk`. Esta variante es para pruebas, no es la descarga de publicación. Para generar una APK de publicación firmada, revisa [SIGNING.md](../SIGNING.md). Nunca subas la clave de firma ni sus contraseñas.

## Cómo se organiza el código

La mayor parte del código está en `app/src/main/java/com/grexid/securityexplorer/`:

| Carpeta | Para qué sirve |
| --- | --- |
| `app/` | Arranque, composición de dependencias, navegación y estado de la interfaz. |
| `core/model/` | Modelos y estados compartidos. |
| `core/network/` | Consultas HTTPS, paginación y comprobación de conexión. |
| `core/ui/` | Componentes comunes, colores, textos localizados y estado de conexión. |
| `data/` | Datos descargados y almacenamiento de la copia local. |
| `features/overview/` | Resumen de seguridad. |
| `features/directory/` | Usuarios, grupos, filtros y detalles. |
| `features/graph/` | Consulta y dibujo del grafo de rutas. |
| `features/alerts/` | Alertas y sus detalles. |
| `features/compliance/` | Cumplimiento y detalles de hallazgos. |
| `features/solutions/` | Soluciones y recomendaciones. |
| `features/settings/` | Preferencias y protección local de la clave API. |
| `features/testing/` | Datos sintéticos y escenarios TEST aislados. |
| `ui/theme/` | Tema visual de Jetpack Compose. |

### Recorrido de los datos

```mermaid
flowchart LR
  UI[Jetpack Compose] --> VM[AppViewModel]
  VM --> Repo[Repositorios por función]
  Repo --> API[DirectGrexApi por HTTPS]
  Repo --> Cache[Copia local]
  Settings[Ajustes] --> Keystore[Android Keystore]
  Keystore --> API
  Test[Modo TEST] -. datos ficticios aislados .-> VM
```

`AppScreen.kt` construye la interfaz y la navegación. `AppContainer.kt` conecta los servicios. `DirectGrexApi.kt` realiza solicitudes GET a la API permitida. `SnapshotRepository.kt` actualiza alertas, usuarios, grupos, soluciones, empresas y cumplimiento por separado; un error de permisos en una sección no oculta necesariamente las demás. La aplicación no envía cambios de Active Directory.

## Cómo usarla

- **Inicio:** resumen de seguridad, alertas y cumplimiento.
- **Directorio:** usuarios, grupos y detalles recibidos.
- **Grafo:** selecciona empresa, origen y destino, y consulta la ruta.
- **Soluciones:** lee las recomendaciones y sus detalles; no las ejecuta.
- **Ajustes:** idioma, tema, clave API, acceso a API y modo TEST.

El español es el idioma inicial. El inglés se puede seleccionar en Ajustes. Al activar **Modo de pruebas**, la app usa datos ficticios separados de la copia real y no consulta GrexID. El conjunto de demostración utiliza nombres `TEST`, empresa `TEST Company` y direcciones bajo `test.invalid`.

## Clave y datos

La clave API se guarda en el dispositivo cifrada mediante Android Keystore. No se incluye en el repositorio ni en la APK. Las consultas reales se hacen por HTTPS a `portal.grexid.eu`; la API y los permisos de la clave determinan qué información aparece. La app puede conservar una copia local descargada para verla sin conexión.

## Publicación

Este repositorio está discontinuado. La variante debug es únicamente para probar. Si necesitas reconstruir una publicación, sigue [SIGNING.md](../SIGNING.md) y conserva la misma clave de firma de forma segura: Android necesita esa clave para instalar actualizaciones sobre una APK ya publicada.
