# Firma de versiones Android

La clave de publicación identifica todas las versiones firmadas de la aplicación. Android solo permite actualizar una instalación existente si las versiones nuevas se firman con la misma clave.

## Preparación

1. Crea un almacén JKS de publicación con `keytool` y guarda una copia de seguridad cifrada fuera del repositorio.
2. Crea `keystore.properties` en la raíz del proyecto con estos valores:

```properties
storeFile=C:/ruta/segura/grexid-android-release.jks
storePassword=...
keyAlias=grexid-release
keyPassword=...
```

3. Conserva el almacén y sus contraseñas en un lugar seguro y con copia de seguridad. No compartas esos archivos ni los añadas a Git.
4. Genera la versión con `gradlew.bat assembleRelease` (Windows) o `./gradlew assembleRelease` (macOS/Linux).

El archivo `keystore.properties`, los formatos JKS/PKCS12 y `local.properties` están excluidos por `.gitignore`. Sin `keystore.properties`, Gradle puede compilar la variante de publicación, pero la APK resultante no estará firmada.

La clave usada por una distribución pública debe conservarse durante toda la vida de la aplicación. Si se pierde, no se podrá firmar una actualización compatible con la instalación existente.
