# Dónde quedamos

## 2026-12-19

**Integrado y publicado.** `integracion` avanzó a `e3d762a` (notificaciones silenciosas, nombre y foto del iPhone) y está en `origin`.

**Fusión con Galaxios 1.6.0.** Worktree `..\galaxios-worktrees\fusion-1.6.0`, rama `merge/upstream-1.6.0`, base `e3d762a`, upstream `ecc3b4b`. Sin integrar en `integracion`.

- Conflictos resueltos en 7 archivos. Las notificaciones silenciosas usan la versión de upstream (`setSilent(!alert)`), y No molestar conserva la confirmación del fork (`docs/CASOS.md`, §1).
- «Shortcuts» y «Measure» usan el mismo estilo de fila que el resto del inicio del reloj.
- Los textos de permisos de iOS en español e inglés se actualizaron: la 1.6.0 sí lee estatura, peso, sexo y edad de Salud.
- Evidencia: 63 pruebas del reloj en verde y APK release 1.6.0 compilado en esta PC. No se instaló en el Watch8. iOS **solo escrito**, falta CI.
- Falta traducir al español los textos nuevos de iOS (unos 70).
- Pendiente del propietario: habilitar los workflows en la pestaña Actions del fork. GitHub todavía lista cero.
- Siguiente acción: instalar el APK en el Watch8 y probarlo con el iPhone. Después, `/code-review` y `/security-review` antes de integrar.

**Spotify.** Worktree `..\galaxios-worktrees\spotify`, rama `feat/spotify`, base `dbbbd0a` de `merge/upstream-1.6.0`. Sin integrar.

- El inicio del reloj tiene una fila «Spotify» que abre la app oficial del reloj, solo si está instalada. El propietario usa Spotify de las dos formas: música en el iPhone y música en el reloj.
- Evidencia: pruebas del reloj en verde e instalado en el Watch8 (2026-12-20). Falta ver la fila en pantalla, porque el reloj estaba bloqueado.
- Siguiente acción: con Spotify sonando en el iPhone, leer qué comandos anuncia por AMS y, según eso, agregar Me gusta, aleatorio y repetir. No se hará un cliente propio con la Web API.

## 2026-12-18

**Notificaciones silenciosas sin vibración.** Worktree `..\galaxios-worktrees\silenciosas`, rama `feat/silenciosas-sin-vibrar`, base `c953921` de `integracion`. Sin integrar ni publicar.

- Con «Show Silent Ones» encendido, las notificaciones silenciosas del iPhone aparecen en el reloj sin vibrar (`docs/CASOS.md`, §2). Con el ajuste apagado, como viene de fábrica, siguen sin aparecer.
- Se agregó Robolectric, solo para pruebas.
- Evidencia: 56 pruebas del reloj en verde y APK release compilado en esta PC. No se instaló en el Watch8.
- Siguiente acción: con el iPhone emparejado, encender «Show Silent Ones» y comprobar en qué casos iOS manda la señal silenciosa: app sin sonido, chat silenciado, entrega en resumen y modo silencio del iPhone.
- OneDrive puede convertir archivos del worktree en archivos de la nube, y Gradle falla con `not a regular file`. Se resolvió compilando una copia del worktree en `%LOCALAPPDATA%\galaxios-build\silenciosas-src`.

**Nombre y foto del iPhone en el inicio del reloj.** Worktree `..\galaxios-worktrees\nombre-foto`, rama `feat/nombre-y-foto`, base `7dbcb66` de `feat/silenciosas-sin-vibrar` (incluye el cambio anterior). Sin integrar ni publicar.

- La cabecera muestra el nombre del iPhone en lugar de «iPhone», con la misma regla que ya usaba el tile: el nombre en el Bluetooth del reloj, después el que da el propio teléfono y, si no hay ninguno, «iPhone» (`BondManager.phoneName`).
- El icono de la cabecera es ahora una foto de un iPhone 17 negro (`drawable-nodpi/iphone_17_black.png`), recortada de una foto CC0 de Wikimedia Commons. Es fija: no cambia con el modelo conectado. Es un cambio personal del fork, no va a upstream. Al usar un Android se mantiene el icono genérico.
- El tile y la complicación conservan su icono.
- Evidencia: 59 pruebas del reloj en verde, APK release compilado en esta PC y cabecera revisada en imágenes generadas con Robolectric. No se instaló en el Watch8.
- Siguiente acción: instalar el APK en el Watch8 y comprobar, con el iPhone emparejado, qué nombre entrega iOS.

## 2026-12-15

**Integrado en `integracion` (local, sin publicar).**

- `fix/revision-ios` (`900e706`): corrige los 5 hallazgos de /code-review del widget y de No molestar. Evidencia: **solo escrito**, falta CI.
- `feat/reloj-es` (`f77642f`, `e4af448`, `3fcebcb`): mejoras del inicio del reloj (pasos con el registro apagado, filas sin datos, número formateado, música); logs sin títulos de notificaciones ni quién llama; fondo negro al estar conectado y filas con un solo estilo; regla del estilo Apple Watch. Evidencia: 52 pruebas del reloj en verde e **instalado en el Watch8** (capturas revisadas, solo la pantalla de inicio).
- La auditoría de la interfaz del reloj que hizo Codex está en `docs/AUDITORIA_RELOJ.md`.

**En curso.** Codex, sin sandbox, en `..\galaxios-worktrees\auditoria` (rama `docs/auditoria`, base `cfb58e1`), trabaja en dos documentos: `docs/AUDITORIA_APP.md` (toda la app) y `docs/INSTALAR_IPHONE.md` (plan para instalar y renovar la app del iPhone desde Windows). El encargo está en el scratchpad de la sesión (`codex-auditoria.md`). Al terminar, revisar el diff e integrar.

**Compilar el reloj.** OneDrive bloquea `app\build` y rompe `mergeDebugResources`. Compila con un init script que manda la salida a `%LOCALAPPDATA%\galaxios-build`:

```groovy
allprojects { layout.buildDirectory = new File(System.getenv('LOCALAPPDATA'), 'galaxios-build/' + rootProject.name + '/' + project.name) }
```

**Pendiente.**

- Reloj en español: no se hizo, porque Codex se quedó sin cuota.
- El propietario debe habilitar Actions en el fork.
- Autorizar el push de `integracion`.
- Decidir cómo renovar la firma del iPhone (SideStore con Atajo es la opción preferida).

## 2026-12-14

**Estado.** Se hizo el fork de sherifrahim/galaxios en `be932f9` (v1.5.0). Se agregaron `AGENTS.md`, `CLAUDE.md`, `docs/CASOS.md` y este archivo en la rama `docs/agents-md`.

**Tareas en curso**

| Tarea | Responsable | Rama y worktree | Evidencia |
|---|---|---|---|
| Interfaz de iPhone en español (String Catalogs) | Codex | `i18n/es-ios` · `..\galaxios-worktrees\i18n-es-ios` | solo escrito, pendiente de CI |
| Widget de estado del reloj (prioridad 3) | Claude | `feat/widget-estado` · `..\galaxios-worktrees\widget-estado` | solo escrito, pendiente de CI |

**Pendiente del propietario**

- Fase 0: se instaló en el Watch8 nuestra compilación (código de la 1.5.0, firmada con `%USERPROFILE%\.android\debug.keystore`). Falta emparejar el iPhone, instalar el IPA y comparar con Bridge entre 24 y 72 horas: desconexiones, llamadas, notificaciones, batería y si los widgets siguen funcionando después de renovar la firma.
- Habilitar GitHub Actions en el fork (pestaña Actions, botón de habilitar workflows). Sin CI no se verifica nada de `ios/`.

**Herramientas de esta PC (2026-12-14).**

- Android Studio 2026.2 trae el JDK 25 en `jbr`, y Gradle 8.12 no corre con él. Por eso `build.ps1` falla tal cual. Compila con el mismo entorno, pero con `JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot`.
- Hay un SDK en `%LOCALAPPDATA%\Android\Sdk`. `sdkmanager` ahora redirige a `android sdk`, que nombra los paquetes con `/`, por ejemplo `platforms/android-34`.
- Las 49 pruebas del reloj se verificaron localmente.
- El Watch8 es SM-L330, con Android 17 (API 37). El proyecto apunta a API 34. `CALL_PHONE`, `RECORD_AUDIO` y los permisos de medios se aceptan en el reloj cuando la app los pide.

**Ramas.** En el fork están `docs/agents-md`, `feat/widget-estado` e `i18n/es-ios`. Sin publicar están `integracion` (las tres ramas más `feat/controles`) y `feat/controles`.

**Siguiente acción.** Con Actions habilitado, correr `ios.yml` en `integracion` (requiere autorización para subirla) y revisar las pruebas y las capturas.

### Prioridad 4 · Buscar reloj y No molestar

- Worktree `..\galaxios-worktrees\controles`, rama `feat/controles`. Base `1cab44f` de `integracion`. Commit actual `feat/controles` (`git log -1 --oneline feat/controles`).
- Se revisó Buscar reloj y se agregó No molestar en iOS 18 o superior. El control lee `dnd.json` del App Group, con la hora del reporte, y comprueba la conexión con `WatchSnapshot`. Atajos y Enfoque conservan su envío diferido.
- Evidencia **solo escrito**. Se comprobó localmente el catálogo de 11 frases en inglés, español y español de México. Las cinco pruebas de `WatchControlTests` requieren CI. Sin cambios en Kotlin ni pruebas del reloj. Sin publicación.
- Pendiente de autorización para subir la rama y revisar `ios.yml` y sus capturas. En el Watch8 y el iPhone 17, probar ambos sentidos del interruptor, cambiar el filtro desde el reloj, revocar el permiso y desconectar. Comprobar que al volver el enlace no se aplique una orden fallida del control.
- Comprobar el sonido y la vibración de Buscar reloj en el Watch8. No hay acuse del sonido. Para No molestar se esperan hasta 8 s por el enlace y el estado inicial y 2 s por el reporte posterior. El protocolo no identifica cada orden.
