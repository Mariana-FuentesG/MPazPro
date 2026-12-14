# Planificación — MPAZ PRO 2.º (EFT DSY1105)

> Propuesta de reparto. **Ajústenla a lo que realmente hizo cada una** antes de entregar: la defensa es individual
> y cada integrante debe poder explicar y modificar lo que aparece a su nombre.

Integrantes: **Mariana Fuentes (MF)** · **Paulina Muñoz (PM)**

## Etapas

| Etapa | Evaluación | Resultado |
|---|---|---|
| 1 | EP2 | Caso, diseño, Room, pantallas por rol, validaciones, recursos nativos |
| 2 | EP3 / EP4 | Microservicio `mpaz-api`, Retrofit, API externa, pruebas unitarias, APK firmado |
| 3 | **EFT** | 4.º rol (Apoderado), `ms-usuarios`, registro, login remoto, recuperación de PIN, perfil, POO explícita, más pruebas |

## Tareas del EFT

| # | Tarea | Responsable | Entregable | Prueba que la respalda |
|---|---|---|---|---|
| 1 | Crear microservicio `ms-usuarios` (Spring Boot, H2, puerto 9091) | MF | `ms-usuarios/` | `UsuarioControllerTest` |
| 2 | Registro, login, recuperación y perfil en el servicio, PIN cifrado | MF | `UsuarioService`, `Cifrador` | `UsuarioServiceTest`, `RolYCifradorTest` |
| 3 | Jerarquías POO del backend (`EntidadAuditable`, `ErrorNegocio`, `Rol` polimórfico) | MF | `comun/`, `usuario/Rol.java` | `RolYCifradorTest` |
| 4 | Jerarquía POO `PerfilUsuario` y permisos en la sesión | MF | `domain/model/PerfilUsuario.kt` | `PerfilUsuarioTest` |
| 5 | `UsuariosApi` (Retrofit), DTO y mapeos | PM | `data/remote/` | `UsuariosApiTest`, `MapeosUsuariosTest` |
| 6 | `CuentaRepository` y login remoto con respaldo local | MF | `data/repository/` | `CuentaRepositoryTest`, `AuthRemotoTest` |
| 7 | Rol Apoderado: acceso solo a su pupilo/a | MF | `InformeRepository`, `ObservacionRepository` | `ApoderadoAccesoTest` |
| 8 | Pantallas Registro, Recuperar PIN y Mi perfil (validación visual + animaciones) | PM | `ui/cuenta/` | `CuentaViewModelsTest` |
| 9 | Pantalla de inicio del Apoderado | PM | `ui/apoderado/` | `ApoderadoViewModelTest` |
| 10 | Navegación (rutas nuevas, botón Mi perfil, ingreso con 4 roles) | PM | `ui/navigation/NavGraph.kt`, `LoginScreen.kt` | Prueba manual (recorrido de la demo) |
| 11 | Validadores de cuenta | PM | `domain/validation/Validacion.kt` | `ValidacionCuentaTest` |
| 12 | Cobertura JaCoCo ≥ 80 % y capturas | MF | `entrega/captura-cobertura.png` | `jacocoTestReport` |
| 13 | APK firmado de cada integrante + capturas | MF y PM | `entrega/` | `apksigner verify` |
| 14 | README y evidencias (Trello, commits, issues) | MF y PM | `README.md` | — |

## Convenciones

- Una rama por tarea (`feat/ms-usuarios`, `feat/pantalla-registro`, …) y *pull request* revisado por la otra integrante.
- Mensajes de commit: `feat:`, `fix:`, `test:`, `docs:`, `build:`.
- Cada tarjeta de Trello enlaza su *issue* y su *pull request*.
