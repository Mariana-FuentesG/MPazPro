# Guía: generar los APK firmados (release) — MPAZ PRO 2.º

Cada integrante tiene **su propia llave** y firma **su propio APK**. Las llaves y su configuración ya están en la raíz del proyecto:

| Integrante | Llave (.jks) | Datos de la llave | Alias | APK que genera |
|---|---|---|---|---|
| Mariana Fuentes | `mpaz-mariana.jks` | `keystore-mariana.properties` | `mariana` | `entrega/MPazPro2-release-mariana.apk` |
| Paulina Muñoz | `mpaz-paulina.jks` | `keystore-paulina.properties` | `paulina` | `entrega/MPazPro2-release-paulina.apk` |

- Ambas llaves son RSA 2048, válidas por 10 000 días, y el certificado lleva el nombre de la integrante (`CN=Mariana Fuentes` / `CN=Paulina Muñoz`).
- En cada llave, la contraseña del almacén y la del alias son la misma. Está en el `keystore-<nombre>.properties` correspondiente.
- `app/build.gradle.kts` elige la llave con el parámetro `-Pfirmante=<nombre>`. Si no se indica, usa `mariana`.

> Lo ideal es que **cada una genere su APK en su propio computador** y lo suba con un commit desde su cuenta. Eso deja evidencia de trabajo de ambas (IE 3.3.2).

---

## Paso 1 — Abrir el proyecto

1. Abrir la carpeta raíz `MPazPro2` en **Android Studio**.
2. Esperar a que termine *Gradle Sync* (barra inferior).
3. Revisar que estén en la raíz, junto a `settings.gradle.kts`: `mpaz-mariana.jks`, `mpaz-paulina.jks`, `keystore-mariana.properties` y `keystore-paulina.properties`.

## Paso 2 — Generar el APK firmado

Elijan **una** de las dos formas. La opción B deja la mejor captura de la llave para el README.

### Opción A — Por consola (la más rápida)

En la pestaña **Terminal** de Android Studio:

**Mariana:**
```powershell
.\gradlew clean assembleRelease -Pfirmante=mariana
Copy-Item app\build\outputs\apk\release\app-release.apk entrega\MPazPro2-release-mariana.apk
```

**Paulina:**
```powershell
.\gradlew clean assembleRelease -Pfirmante=paulina
Copy-Item app\build\outputs\apk\release\app-release.apk entrega\MPazPro2-release-paulina.apk
```

> ⚠️ Las dos generan el **mismo** archivo `app-release.apk`. Cópienlo a `entrega\` con su nombre **antes** de compilar el de la otra; si no, se sobrescribe.

Si dice que no encuentra Java:

```powershell
$env:JAVA_HOME = "C:\Users\<usuario>\.jdks\<jdk-17-o-21>"   # no usar el jbr si es Java 25
```

> Si el archivo se llama **`app-release-unsigned.apk`**, Gradle no encontró `keystore-<nombre>.properties`. Revisen el nombre del parámetro y el paso 1.3.

### Opción B — Con el asistente de Android Studio

Cada integrante lo hace con su llave:

1. Menú **Build → Generate Signed App Bundle / APK…**
2. Marcar **APK** → *Next*.
3. **Key store path:** *Choose existing…* → `mpaz-mariana.jks` (o `mpaz-paulina.jks`).
4. **Key store password:** la de su `keystore-<nombre>.properties`.
5. **Key alias:** `mariana` (o `paulina`) · **Key password:** la misma contraseña.
6. *Next* → **Build Variants:** `release` → *Create*.
7. Cuando aparezca *"APK(s) generated successfully"*, hacer clic en **locate** y copiar el resultado:

```powershell
Copy-Item app\release\app-release.apk entrega\MPazPro2-release-mariana.apk   # o ...-paulina.apk
```

📸 **Captura `captura-jks-<nombre>.png`:** la ventana de los pasos 3 a 5 con la ruta del `.jks` y el alias visibles. **Oculten la contraseña** (déjenla con puntos).

## Paso 3 — Verificar la firma de cada APK

```powershell
$apksigner = "$env:LOCALAPPDATA\Android\Sdk\build-tools\35.0.0\apksigner.bat"
& $apksigner verify --verbose --print-certs entrega\MPazPro2-release-mariana.apk
& $apksigner verify --verbose --print-certs entrega\MPazPro2-release-paulina.apk
```

(Si no tienen la versión `35.0.0`, usen la carpeta que aparezca dentro de `build-tools`.)

Cada uno debe mostrar `Verified using v2 scheme (APK Signature Scheme v2): true` y el nombre de su dueña:

| APK | `Signer #1 certificate DN` | SHA-256 del certificado (empieza con) |
|---|---|---|
| `...-mariana.apk` | `CN=Mariana Fuentes, OU=DSY1105 MPAZ PRO 2, O=Duoc UC, ...` | `B9:CF:C5:36:2C:1E` |
| `...-paulina.apk` | `CN=Paulina Muñoz, OU=DSY1105 MPAZ PRO 2, O=Duoc UC, ...` | `11:BE:28:CF:B2:5E` |

📸 **Captura `captura-apk-<nombre>.png`:** el explorador mostrando el APK en `entrega\` + la salida de `apksigner verify` de ese APK.

Para ver los datos de una llave:

```powershell
keytool -list -v -keystore mpaz-mariana.jks -alias mariana
keytool -list -v -keystore mpaz-paulina.jks -alias paulina
```

## Paso 4 — Instalar y probar el APK release

El build release usa **R8** (minificación), así que hay que probarlo de verdad y no basta con el build debug.

1. Encender el microservicio: `cd backend` → `.\gradlew bootRun` (puerto **9090**).
2. Desinstalar la versión anterior. Si no se hace, aparece `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, porque los dos APK y el debug tienen firmas distintas y Android no los deja reemplazarse entre sí:
   ```powershell
   adb uninstall cl.duoc.mpazpro
   adb install entrega\MPazPro2-release-mariana.apk
   ```
   Para probar el de Paulina: `adb uninstall cl.duoc.mpazpro` y luego `adb install` del otro APK. **No se pueden tener los dos instalados al mismo tiempo**, porque comparten el `applicationId`.
3. Recorrer la demo completa: login UTP → crear, editar, cambiar estado y eliminar unidad → Docente con CRUD de observaciones → Estudiante con el diccionario.
4. Si algo se cierra solo en release, revisen **Logcat**. Casi siempre es una regla faltante en `app/proguard-rules.pro`.

## Paso 5 — Subir al repositorio (cada una desde su cuenta)

**Mariana:**
```powershell
git add mpaz-mariana.jks keystore-mariana.properties entrega/MPazPro2-release-mariana.apk entrega/captura-*-mariana.png
git commit -m "build: agrega APK release firmado con la llave de Mariana"
git push
```

**Paulina:**
```powershell
git add mpaz-paulina.jks keystore-paulina.properties entrega/MPazPro2-release-paulina.apk entrega/captura-*-paulina.png
git commit -m "build: agrega APK release firmado con la llave de Paulina"
git push
```

---

## Problemas frecuentes

| Síntoma | Causa | Solución |
|---|---|---|
| Sale `app-release-unsigned.apk` | No existe `keystore-<nombre>.properties` o el `-Pfirmante` está mal escrito | Usar exactamente `mariana` o `paulina`, en minúsculas |
| `Keystore was tampered with, or password was incorrect` | La contraseña no coincide | Copiarla exacta desde su `keystore-<nombre>.properties` |
| Los dos APK muestran la misma firma | Se sobrescribió `app-release.apk` antes de copiarlo | Repetir con `clean` y copiar justo después de compilar |
| `JAVA_HOME is not set` o "Incompatible Gradle JVM" | Windows no encuentra un JDK compatible | Usar un JDK 17 o 21 (paso 2, opción A); el JBR de Android Studio nuevo es Java 25 y no sirve con Gradle 8.9 |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Hay otra versión instalada con otra firma | `adb uninstall cl.duoc.mpazpro` |
| La app no carga datos del servidor | El backend está apagado o en otro puerto | `bootRun` en el puerto 9090; en teléfono físico, la IP del PC en `gradle.properties` y en `network_security_config.xml` |
