# MPAZ PRO 2.º

Aplicación móvil Android de apoyo didáctico para **Segundo Básico** de la Escuela Escritora Marcela Paz (San Bernardo),
con **dos microservicios propios en Spring Boot** (currículo y usuarios) y una **API externa** de diccionario ilustrado.
Proyecto de **DSY1105 · Desarrollo de Aplicaciones Móviles** (Duoc UC) — **Evaluación Final Transversal (EFT)**.

> ⚠️ Todos los datos son **100 % ficticios**: no hay nombres, RUT ni credenciales reales.
> Textos, cuentos, preguntas, sonidos e ícono son de **autoría propia** del equipo.

## Contexto del proyecto

**Problemática.** En Segundo Básico, la Jefatura UTP define y aprueba el currículo (unidades y Objetivos de Aprendizaje),
cada docente asigna esos OA a su curso y luego necesita saber qué logró cada estudiante. Hoy ese ciclo se lleva en papel,
planillas sueltas y mensajes: no queda registro de qué contenido está aprobado, los estudiantes de 7–8 años practican
sin apoyo de lectura y el docente arma los informes a mano.

**Solución.** MPAZ PRO 2.º reúne el ciclo completo en una sola app con **cuatro perfiles** con privilegios diferenciados:

| Perfil | Necesidad | Lo que resuelve la app |
|---|---|---|
| Jefatura UTP | Controlar qué contenido se usa en aula | Currículo central en el microservicio con flujo de aprobación (Borrador → En revisión → Autorizado → Publicado) e historial |
| Docente | Asignar, seguir y retroalimentar | Asigna OA autorizados con fechas e intentos, ve el rendimiento por OA, exporta informes PDF y registra observaciones en el servidor |
| Estudiante (7–8 años) | Aprender con autonomía aunque aún lea con dificultad | Aprender, practicar y rendir con voz, sonido y vibración; diccionario ilustrado (API externa) para palabras nuevas |
| Apoderado/a | Acompañar el aprendizaje desde la casa | Ve el avance de **su** pupilo/a por objetivo y las observaciones del docente. Solo lectura |

Todas las personas tienen **inicio de sesión, registro de usuarios, recuperación de PIN y modificación de perfil**, servidos por el microservicio `ms-usuarios`.

**Alcance y restricciones.** Datos ficticios, sin integración con sistemas institucionales; funciona sin conexión con la
última copia sincronizada (Room); el estudiante no escribe búsquedas libres por seguridad.

## 1. Nombre del proyecto

**MPAZ PRO 2.º** — app (`app/`) + microservicio de currículo `mpaz-api` (`backend/`) + microservicio de usuarios `ms-usuarios` (`ms-usuarios/`).

## 2. Integrantes

| Integrante | Rol en el proyecto |
|---|---|
| Mariana Fuentes | Microservicio Spring Boot, repositorios, sincronización, pruebas unitarias, firma de su APK |
| Paulina Muñoz | Interfaz Compose, integración Retrofit, API externa, firma de su APK |

Tablero Trello: **_pegar aquí el enlace público_** · Planificación: [`docs/PLANIFICACION.md`](docs/PLANIFICACION.md) · Tareas para importar a Trello: [`docs/trello_tareas_eft.csv`](docs/trello_tareas_eft.csv)

---

## 3. Funcionalidades

**Cuentas (todos los roles)** — contra el microservicio `ms-usuarios`
- **Inicio de sesión** con perfil + PIN (`POST /api/auth/login`). Si el servidor no responde, se valida con la copia local de Room (modo sin conexión).
- **Registro de usuarios** para Docentes y Apoderados (`POST /api/usuarios`), con formulario validado: nombre, correo, rol, curso (docente) o pupilo/a (apoderado), avatar, PIN con confirmación y pregunta de seguridad. Las cuentas de UTP y estudiantes las crea el colegio.
- **Recuperación de PIN** en 2 pasos: correo → pregunta de seguridad + nuevo PIN (`POST /api/auth/recuperar/pregunta` y `/recuperar`).
- **Mi perfil**: modificar nombre, avatar, correo y PIN (exige el PIN actual) (`PUT /api/usuarios/{id}`); eliminar la cuenta propia (`DELETE`).
- Errores del servidor se muestran bajo cada campo; ícono de error/correcto y animaciones en todos los formularios.

**Apoderado/a (4.º rol)**
- Avance global y por objetivo de su pupilo/a (nivel de logro, mejor prueba, práctica), fortalezas y áreas para reforzar en casa.
- Observaciones del docente leídas desde el microservicio de currículo. No puede crear, editar ni borrar nada; no puede ver a otros estudiantes (bloqueo en navegación, ViewModel y repositorios).

```
UTP gestiona el currículo  ──►  Docente asigna OA al curso  ──►  Estudiante aprende, practica y rinde
     (microservicio)                    (Room)                          (Room + diccionario externo)
                                           │
                    Docente revisa el informe y gestiona observaciones (microservicio)
```

**Jefatura UTP** — CRUD del currículo contra el microservicio
- Lista de unidades (sincronizada con el servidor) con aviso cuando no hay conexión y botón para reintentar.
- Crear (**POST**) y editar (**PUT**) unidad + OA con formulario validado en la app y en el servidor.
- Flujo de aprobación (**PUT /estado**): Borrador → En revisión → Autorizado → Publicado / Deshabilitado.
- Eliminar (**DELETE**) unidades en borrador o deshabilitadas.
- Historial de cambios.

**Docente**
- Asigna OA autorizados al curso (fechas e intentos), con notificación.
- Rendimiento del curso por OA e informe por estudiante (PDF descargable o compartible).
- Observaciones pedagógicas con CRUD completo contra el microservicio: listar (**GET**), crear (**POST**), editar (**PUT**) y eliminar (**DELETE**).
- Diccionario ilustrado con búsqueda libre.

**Estudiante**
- Aprender, practicar y rendir la prueba final (con límite de intentos), con voz, sonido y vibración.
- **Diccionario ilustrado** (API externa): toca una palabra del vocabulario del curso y ve su definición con imagen; puede escucharla en voz alta. Por seguridad, el estudiante no escribe búsquedas libres.

**Funciona sin conexión:** Room guarda una copia del currículo. Si el microservicio está apagado, docentes y estudiantes siguen trabajando con lo último sincronizado.

## 4. Endpoints utilizados

### Microservicio propio `mpaz-api` (Spring Boot 3.3 · JPA · H2 en archivo)

Base: `http://10.0.2.2:9090/` desde el emulador (`http://localhost:9090/` desde el PC).

| Método | Endpoint | Uso en la app | Respuesta |
|---|---|---|---|
| GET | `/api/unidades` | Sincronizar el currículo (UTP y al abrir la app) | 200 + lista |
| GET | `/api/unidades/{id}` | Detalle de una unidad | 200 / 404 |
| POST | `/api/unidades` | Crear unidad + OA (queda en BORRADOR) | 201 / 400 / 409 |
| PUT | `/api/unidades/{id}` | Editar unidad (si estaba aprobada, vuelve a EN_REVISION) | 200 / 400 / 404 / 409 |
| PUT | `/api/unidades/{id}/estado` | Cambiar estado (flujo de aprobación) | 200 / 409 |
| DELETE | `/api/unidades/{id}` | Eliminar (solo BORRADOR o DESHABILITADO) | 204 / 409 |
| GET | `/api/observaciones?estudianteId=301` | Observaciones del informe | 200 + lista |
| GET | `/api/observaciones/{id}` | Detalle | 200 / 404 |
| POST | `/api/observaciones` | Registrar observación | 201 / 400 |
| PUT | `/api/observaciones/{id}` | Editar (solo el docente autor) | 200 / 409 |
| DELETE | `/api/observaciones/{id}` | Eliminar | 204 / 404 |

Ejemplo de cuerpo (POST/PUT unidad):

```json
{ "asignaturaId": 4, "titulo": "Trabajos de mi barrio", "textoReferencia": "",
  "codigoOa": "HI02 OA 12", "descripcionOa": "Identificar trabajos del barrio y su aporte",
  "eje": "Formación ciudadana", "origen": "Propio (equipo docente)" }
```

Errores: `{ "mensaje": "Revisa los datos enviados", "errores": { "codigoOa": "Formato esperado: MA02 OA 09" } }`. La app muestra cada error bajo su campo.

### Microservicio propio `ms-usuarios` (Spring Boot 3.3 · JPA · H2 en archivo) — EFT

Base: `http://10.0.2.2:9091/` desde el emulador (`http://localhost:9091/` desde el PC). PIN y respuestas se guardan cifrados (SHA-256 + sal); ninguna respuesta incluye el PIN.

| Método | Endpoint | Uso en la app | Respuesta |
|---|---|---|---|
| POST | `/api/auth/login` | Inicio de sesión `{usuarioId, pin}` | 200 / 401 |
| POST | `/api/auth/recuperar/pregunta` | Recuperar PIN, paso 1 `{correo}` | 200 `{usuarioId, pregunta}` / 404 |
| POST | `/api/auth/recuperar` | Recuperar PIN, paso 2 `{correo, respuesta, nuevoPin}` | 200 / 401 |
| GET | `/api/usuarios?rol=ESTUDIANTE` | Sincronizar cuentas (al abrir la app) | 200 + lista |
| GET | `/api/usuarios/{id}` | Detalle de una cuenta | 200 / 404 |
| POST | `/api/usuarios` | Registro de usuario (solo DOCENTE o APODERADO) | 201 / 400 / 409 |
| PUT | `/api/usuarios/{id}` | Modificar perfil (cambiar PIN exige el actual) | 200 / 400 / 401 / 409 |
| DELETE | `/api/usuarios/{id}` | Eliminar la cuenta propia (las de demostración están protegidas) | 204 / 409 |

Ejemplo de cuerpo (registro):
```json
{ "nombre": "Profe Nueva", "rol": "DOCENTE", "correo": "profe@mpaz.cl", "pin": "5678", "curso": "2°C",
  "avatar": "📚", "preguntaSeguridad": "¿Cómo se llamaba tu primera mascota?", "respuestaSeguridad": "luna" }
```

### API externa (consumida con Retrofit)

| Método | Endpoint | Uso |
|---|---|---|
| GET | `https://es.wikipedia.org/api/rest_v1/page/summary/{titulo}` | Definición breve + imagen para el diccionario ilustrado |

API pública de Wikimedia, sin clave. Solo se lee: no escribe en Room ni en el microservicio. Contenido con licencia CC BY-SA (se cita en pantalla).

## 5. Pasos para ejecutar

### 5.1 Microservicios (primero, cada uno en su propia terminal)

Requieren **JDK 17 o 21**. ⚠️ Gradle 8.9 **no** funciona con Java 25 (el JBR de las versiones nuevas de Android Studio): si aparece *"Incompatible Gradle JVM version"*, usar un JDK 17/21 (Android Studio → *Settings → Build Tools → Gradle → Gradle JDK → Download JDK… → 21*).

```powershell
# Terminal 1 — currículo (puerto 9090)
cd backend
$env:JAVA_HOME = "C:\Users\<usuario>\.jdks\<jdk-21>"   # solo si Windows no encuentra un Java 17/21
.\gradlew bootRun

# Terminal 2 — usuarios (puerto 9091)
cd ms-usuarios
.\gradlew bootRun
```

`ms-usuarios` queda en `http://localhost:9091` (prueba: `http://localhost:9091/api/usuarios`, consola H2 en `/h2-console` con `jdbc:h2:file:./data/usuariosdb`). La primera vez carga las 11 cuentas ficticias de la tabla de abajo.

Queda en `http://localhost:9090`. Pruebas rápidas:
- Navegador: `http://localhost:9090/api/unidades`
- Consola de la base: `http://localhost:9090/h2-console` (JDBC URL `jdbc:h2:file:./data/mpazdb`, usuario `sa`, sin clave)
- Opcional MySQL (XAMPP): `.\gradlew bootRun --args="--spring.profiles.active=mysql"`

La primera vez carga 5 unidades ficticias (mismos códigos de OA que la app) y una observación de ejemplo.

### 5.2 App Android

1. Abrir la carpeta raíz en **Android Studio** y esperar la sincronización de Gradle.
2. Con el microservicio encendido, ejecutar en un **emulador** (`Run ▶ app`).
3. **Teléfono físico:** en `gradle.properties` cambiar `mpaz.api.url=http://IP-DEL-PC:9090/` y `mpaz.usuarios.url=http://IP-DEL-PC:9091/`, y agregar esa IP en `app/src/main/res/xml/network_security_config.xml`. El teléfono y el PC deben estar en la misma red.

| Perfil | Rol | PIN | Correo (recuperar PIN) |
|---|---|---|---|
| UTP Demo | Jefatura UTP | `1000` | `utp@mpaz.cl` |
| Docente Demo 2°A / 2°B | Docente | `2000` / `2001` | `docente.a@mpaz.cl` / `docente.b@mpaz.cl` |
| Apoderado Demo (de Búho Verde) | Apoderado | `4000` | `apoderado@mpaz.cl` |
| Estudiantes (Zorro Azul, Búho Verde, …) | Estudiante | `1234` | — (lo recupera su docente) |

Respuesta de seguridad de todas las cuentas demo: **`luna`**.

**Recorrido para la demo:**
1. **Registro:** *Crear cuenta* → Apoderado → elegir a Zorro Azul → PIN y pregunta → la cuenta aparece en la pestaña *Apoderado* del ingreso.
2. **Recuperar PIN:** *¿Olvidaste tu PIN?* → `docente.b@mpaz.cl` → respuesta `luna` → nuevo PIN.
3. **UTP:** crea una unidad (POST) → la envía a revisión y la autoriza (PUT /estado) → elimina otra en borrador (DELETE).
4. **Docente:** asigna el OA y abre el informe de Búho Verde → crea, edita y elimina una observación → **Mi perfil**: cambia avatar y PIN.
5. **Apoderado Demo:** ve el avance de Búho Verde y la observación recién creada (solo lectura).
6. **Estudiante:** aprende, practica, rinde y abre el diccionario (API externa) con voz.

### 5.3 Pruebas unitarias y cobertura

**Prueba de interfaz en emulador (IE 3.1.1):** `app/src/androidTest/.../FlujosEftTest.kt` recorre registro, recuperación de PIN, perfil, los 4 roles y el diccionario (API externa de Wikipedia, en vivo) con los dos microservicios encendidos (workflow *Prueba de interfaz (emulador)*). Las 17 capturas quedan en la rama [`evidencia-ui`](../../tree/evidencia-ui/capturas).

**Sin Android Studio:** al subir el proyecto a GitHub, la pestaña **Actions** ejecuta `.github/workflows/ci.yml`, que compila la app, corre las pruebas de la app y de los dos microservicios y deja para descargar la cobertura JaCoCo y los APK.


```powershell
.\gradlew testDebugUnitTest        # 176 pruebas de la app (JUnit + MockK + coroutines-test + MockWebServer)
.\gradlew jacocoTestReport         # reporte de cobertura de la lógica (≥ 80 %)
cd backend; .\gradlew test         # 20 pruebas de mpaz-api (JUnit 5 + Mockito + MockMvc)
cd ms-usuarios; .\gradlew test     # 30 pruebas de ms-usuarios (JUnit 5 + Mockito + MockMvc)
```

Reporte: `app/build/reports/jacoco/jacocoTestReport/html/index.html`. Cubre dominio, repositorios, capa remota y **todos los ViewModels**. Se excluyen pantallas Compose, tema, navegación, recursos nativos de Android y código generado por Room.

| Módulo | Qué se prueba |
|---|---|
| `domain/` | Validadores (incluye registro, recuperación y perfil), jerarquía POO `PerfilUsuario`, intentos, niveles de logro, sincronización |
| `data/repository/` | Login remoto con respaldo local, cuentas (CRUD contra ms-usuarios), CRUD de currículo y observaciones, bloqueo por rol (apoderado solo ve a su pupilo/a), informes |
| `data/remote/` | Rutas y métodos HTTP reales de ambos microservicios (MockWebServer), traducción de errores, mapeos JSON |
| `ui/**/ViewModel` | Formularios (registro, recuperación, perfil, unidad, asignación, observación), estados de carga y error, práctica y prueba, apoderado, diccionario |

## 6. APK firmado y llave (.jks)

| Archivo | Ubicación |
|---|---|
| Llave de Mariana Fuentes | `mpaz-mariana.jks` + `keystore-mariana.properties` (raíz, alias `mariana`) |
| Llave de Paulina Muñoz | `mpaz-paulina.jks` + `keystore-paulina.properties` (raíz, alias `paulina`) |
| Configuración de firma | `app/build.gradle.kts` → `signingConfigs.release` (elige la llave con `-Pfirmante`) |
| APK firmados | `entrega/MPazPro2-release-mariana.apk` y `entrega/MPazPro2-release-paulina.apk` |

Ambas llaves son RSA 2048 con validez de 10 000 días, y cada certificado lleva el nombre de su integrante.

```powershell
.\gradlew clean assembleRelease -Pfirmante=mariana   # → copiar a entrega/MPazPro2-release-mariana.apk
.\gradlew clean assembleRelease -Pfirmante=paulina   # → copiar a entrega/MPazPro2-release-paulina.apk
```

Paso a paso completo (Android Studio o consola) y verificación de la firma: [`docs/GUIA_APK_FIRMADO.md`](docs/GUIA_APK_FIRMADO.md).

> La pauta pide subir el `.jks` y el APK al repositorio. En un proyecto real la llave **nunca** se publica.

## 7. Evidencia de trabajo colaborativo

- **Commits por integrante:** [Insights → Contributors](https://github.com/Mariana-FuentesG/MPazPro/graphs/contributors) e [historial de commits](https://github.com/Mariana-FuentesG/MPazPro/commits/Prueba-FullStack) (en consola: `git shortlog -sn`).
- **Trello:** tarjetas con responsable, checklist y fecha por cada tarea de [`docs/PLANIFICACION.md`](docs/PLANIFICACION.md).
- **Issues:** cada funcionalidad del EFT se registró como [issue en GitHub](https://github.com/Mariana-FuentesG/MPazPro/issues?q=is%3Aissue) y se cerró indicando el commit y las pruebas que la respaldan.

## Programación orientada a objetos (POO)

| Concepto | Dónde |
|---|---|
| **Clase abstracta + herencia** | `domain/model/PerfilUsuario.kt`: `sealed class PerfilUsuario` con subclases `Utp`, `Docente`, `Estudiante`, `Apoderado`, que heredan `permisos`, `puede()` y `saludo()` |
| **Polimorfismo** | Cada subclase sobrescribe `rol`, `permisosPropios` y `descripcion()`; `Estudiante` y `Apoderado` sobrescriben `saludo()`. La pantalla *Mi perfil* y el inicio del apoderado los usan sin preguntar el tipo |
| **Encapsulamiento** | `permisosPropios` es `protected`; desde afuera solo se consulta `puede(permiso)` (`SesionRepository.exigirPermiso`) |
| **Fábrica** | `data/repository/PerfilMapeo.kt`: `UsuarioEntity.aPerfil()` crea la subclase según el rol |
| **Backend** | `EntidadAuditable` (clase abstracta `@MappedSuperclass`) → `Usuario extends EntidadAuditable`; `Excepciones.ErrorNegocio` (abstracta) → `SolicitudInvalida`, `NoAutorizado`, `NoEncontrado`, `Conflicto`, cada una con su `codigoHttp()`; `enum Rol` con métodos sobrescritos por constante (`permiteAutoRegistro()`, `validarRegistro()`) |
| **Excepciones** | `ErrorRemoto` (app) traduce fallas de red/HTTP; `SecurityException` para accesos por rol; `ManejadorErrores` (backend) responde 400/401/404/409 con el mismo JSON |

## Almacenamiento local vs. externo

| | Local (Room, `mpaz_pro.db`) | Externo (microservicios) |
|---|---|---|
| Qué guarda | Copia del currículo y de las cuentas, asignaciones, progreso, intentos y respuestas del estudiante | Currículo oficial y observaciones (`mpaz-api`, H2 `mpazdb`); cuentas, PIN cifrados y preguntas de seguridad (`ms-usuarios`, H2 `usuariosdb`) |
| Por qué | La sala de clases puede quedarse sin internet: el estudiante sigue practicando y rindiendo | Lo que deben compartir varias personas y dispositivos (UTP ↔ docentes ↔ apoderados) y los datos sensibles, que no deben vivir solo en un teléfono |

## Arquitectura

```
app/src/main/java/cl/duoc/mpazpro/
├── domain/        reglas puras (validación, intentos, sincronización, modelos, puertos)
├── data/
│   ├── local/     Room (copia local / modo sin conexión)
│   ├── remote/    Retrofit: MPazApi + UsuariosApi (microservicios) + DiccionarioApi (externa), DTO, errores
│   ├── repository/ un repositorio por área, con control de rol
│   └── seed/      datos ficticios iniciales
├── platform/      voz, sonido, vibración, notificaciones, PDF
├── di/            AppContainer (inyección manual)
└── ui/            pantallas y ViewModels por rol (utp, docente, estudiante, apoderado) + cuenta + diccionario
backend/src/main/java/cl/duoc/mpazpro/api/          ← microservicio de currículo (9090)
├── unidad/        entidad, repositorio JPA, servicio, controlador, DTO
├── observacion/   ídem
├── comun/         manejo global de errores
└── config/        reloj y datos iniciales
ms-usuarios/src/main/java/cl/duoc/mpazpro/usuarios/ ← microservicio de usuarios (9091)
├── usuario/       Rol (polimórfico), Usuario, repositorio, servicio, Cifrador, controladores Usuario y Auth
├── comun/         EntidadAuditable (clase base), jerarquía de errores, manejador global
└── config/        reloj, generador aleatorio y cuentas ficticias iniciales
```

**Stack app:** Kotlin 2.0 · Jetpack Compose · Material 3 · Navigation · Room 2.6 (KSP) · Retrofit 2.11 + Gson · OkHttp 4.12 · Coil · Coroutines/Flow.
**Stack backend:** Java 17 · Spring Boot 3.3 (Web, Data JPA, Validation) · H2 (o MySQL).


## Derechos de autor y datos

- Contenidos pedagógicos propios; los códigos de OA son referenciales.
- Definiciones e imágenes del diccionario: Wikipedia en español (CC BY-SA), citada en pantalla.
- Sin integración con el Libro de Clases ni bases institucionales.
