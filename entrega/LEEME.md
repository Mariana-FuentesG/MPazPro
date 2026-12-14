# Entrega EFT — lista de verificación

Archivos que deben quedar en esta carpeta antes de entregar:

| Archivo | Cómo se obtiene |
|---|---|
| `MPazPro2-release-mariana.apk` | `.\gradlew clean assembleRelease -Pfirmante=mariana` y copiar ([guía](../docs/GUIA_APK_FIRMADO.md)) |
| `MPazPro2-release-paulina.apk` | `.\gradlew clean assembleRelease -Pfirmante=paulina` y copiar |
| `captura-apk-mariana.png` / `captura-apk-paulina.png` | APK en el explorador + salida de `apksigner verify` de ese APK |
| `captura-jks-mariana.png` / `captura-jks-paulina.png` | Asistente *Generate Signed APK* con la ruta del `.jks` y el alias (contraseña oculta) |
| `captura-cobertura.png` | `.\gradlew jacocoTestReport` → abrir `app/build/reports/jacoco/jacocoTestReport/html/index.html` (total ≥ 80 %) |
| `captura-commits.png` | GitHub → *Insights → Contributors* (commits de ambas integrantes) |

Antes de entregar:

- [ ] Gradle JDK en **17 o 21** (no Java 25)
- [ ] `backend`: `.\gradlew test` (20 pruebas en verde) y `.\gradlew bootRun` en el puerto **9090**
- [ ] `ms-usuarios`: `.\gradlew test` (30 pruebas en verde) y `.\gradlew bootRun` en el puerto **9091**
- [ ] App: `.\gradlew testDebugUnitTest` (176 pruebas en verde) y reporte JaCoCo ≥ 80 %
- [ ] Desinstalar la versión anterior de la app en el emulador (la base local pasó a la versión 3)
- [ ] Recorrido completo de la demo del README (registro, recuperar PIN, 4 roles, perfil)
- [ ] Los dos APK verificados con `apksigner` y probados en el emulador
- [ ] README: enlace público de Trello y captura de commits
- [ ] Repositorio GitHub público, con acceso al docente y commits de ambas
- [ ] Tablero Trello con tarjetas asignadas por integrante (importar `docs/trello_tareas_eft.csv`)
- [ ] Subida grupal en AVA + formulario individual de **cada** integrante
