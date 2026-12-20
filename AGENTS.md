# AGENTS.md: Galaxios (fork de AngelSinAcentoo)

Reglas para Claude Code, Codex y cualquier agente que trabaje en este fork. `CLAUDE.md` importa este archivo.

Este fork adapta [sherifrahim/galaxios](https://github.com/sherifrahim/galaxios) (MIT) a un Galaxy Watch8 y un iPhone 17. Se busca una conexión reloj-iPhone que se sienta natural, una interfaz en español y widgets nativos de iOS para las funciones del reloj.

## Reglas del propietario (vigentes)

Cada regla nueva lleva fecha. Si un arreglo nace de una corrección del propietario, la regla se actualiza en el mismo commit.

- **2026-12-14 · Dispositivos objetivo.** Galaxy Watch8 (Wear OS 6, One UI Watch 8) y iPhone 17 (iOS 26). El proyecto original solo se probó en un Watch7.
- **2026-12-14 · No hay Mac.** La app de iPhone se compila y se prueba solo en GitHub Actions (`.github/workflows/ios.yml`), que deja `Galaxios.ipa` como artifact. Se instala con Impactor y se renueva con SideStore, como explica `SETUP.md`. Ningún cambio en `ios/` se da por verificado sin una corrida verde de CI.
- **2026-12-19 · Ramas en el fork.** Las ramas de trabajo se pueden subir a `origin` sin pedir permiso cada vez, después de revisar que no lleven datos personales. No incluye `main`, forzar un push, PR, tags ni releases.
- **2026-12-14 · Publicar requiere autorización.** Salvo lo anterior, hacer push, abrir un PR (también hacia upstream), crear un tag o release o cambiar la visibilidad del repo requiere permiso explícito del propietario en la conversación en curso. Una instrucción de «sigue trabajando» no autoriza publicar.
- **2026-12-14 · Idioma.** Los commits, este archivo y los documentos del fork van en español. Los PR hacia upstream van en inglés y solo llevan cambios generales (compatibilidad, reconexión, traducciones). Los cambios personales de interfaz se quedan en el fork.
- **2026-12-15 · Estilo del reloj.** La app del reloj conserva el estilo Apple Watch (Inter, colores de iOS, tarjetas e interruptores de watchOS) para combinar con el iPhone. No se migra a Wear Compose Material 3. Las mejoras visuales se hacen dentro de ese estilo.
- **2026-12-14 · Privacidad.** Contactos, notificaciones, mensajes, datos de salud, ubicación y números de teléfono nunca van a logs versionados, issues, PR, memoria de agentes ni capturas publicadas. Las pruebas usan datos inventados.
- **2026-12-14 · Identificadores.** Se mantienen `com.watchbridge.*` y `group.com.watchbridge.companion` hasta decidir la transición. Un APK firmado aquí no actualiza la instalación oficial, y cambiar los IDs obliga a emparejar e instalar de nuevo.
- **2026-12-14 · Evidencia.** Todo resultado se marca como *verificado en dispositivo*, *verificado en CI* o *solo escrito*. Una función nueva no está terminada mientras no funcione en el Watch8 y el iPhone 17.
- **2026-12-14 · Prioridades** (revisión de Claude y Codex):
  1. Reconexión y diagnóstico. Medir antes de cambiar.
  2. Interfaz en español y emparejamiento guiado.
  3. Widget de estado: batería, carga y última sincronización, en pantalla de inicio y de bloqueo.
  4. Controles Buscar reloj y No molestar, confirmando que se ejecutan en el reloj.
  5. Widget mediano interactivo: Buscar, No molestar y Sincronizar.
  6. Pasos y frecuencia cardiaca, mostrando la antigüedad de cada dato.
  7. Resumen matutino (pospuesto).
  8. Live Activity de entrenamiento (pospuesta: falta `NSSupportsLiveActivities` y un envío de datos frecuente).
  - Reconectar no será un control principal. Queda como recuperación manual dentro de la app.

## Fuentes

| Pregunta | Dónde |
|---|---|
| ¿Qué decidió el propietario? | La sección anterior. |
| ¿Qué fallos no deben volver? | `docs/CASOS.md`: síntoma, dispositivo, versión, causa y la prueba que lo protege. |
| ¿Qué quedó pendiente? | `DONDE_QUEDAMOS.md` y `work_state_read` (claude-mem). Contrástalos con `git log` y la rama. |
| ¿Cómo funciona el original? | `README.md`, `SETUP.md` y el código. Para el protocolo, `ios/App/SyncProtocol.swift`, `ios/App/Framing.swift` y `app/.../phone/Framing.kt`. |
| ¿Cómo se decidió algo antes? | `claude-mem:mem-search`. Comprueba lo que encuentres contra el código actual. |

## Estructura

- `app/`: app del reloj. Kotlin y Compose for Wear OS, paquete `com.watchbridge`. compileSdk y targetSdk 34, minSdk 31, JDK 17.
  - `ancs/` y `ams/`: notificaciones y música desde iOS.
  - `ble/`: conexión, `ConnectionStateMachine` y emparejamiento.
  - `classic/`: PBAP y MAP (contactos, llamadas y mensajes).
  - `phone/`: enlace con la app de iPhone.
  - `tile/` y `complication/`: tiles y complicaciones.
- `ios/`: app de iPhone. SwiftUI, proyecto XcodeGen `project.yml`, iOS 17 como mínimo.
  - `App/`: la app y el enlace BLE `WatchLink.swift`.
  - `Widget/`: extensión WidgetKit.
  - `Shared/`: snapshots del App Group e intents compartidos con el widget.
  - `Tests/`: pruebas.
- Scripts: `build.ps1` (pruebas y APK), `install-watch.ps1` (adb por Wi-Fi), `release.ps1`.
- Upstream va en el remoto `upstream` y el fork en `origin`.

## Primeros minutos de una sesión

Comandos de solo lectura:

```powershell
git rev-parse --show-toplevel
git status -sb
git worktree list
git log -1 --oneline
git fetch upstream; git rev-list --left-right --count HEAD...upstream/main
```

Después lee `DONDE_QUEDAMOS.md` y `docs/CASOS.md`.

## Cómo trabajar

- **Una tarea por worktree**, en `..\galaxios-worktrees\<tarea>`, con una rama propia que parte de `main`. No uses `reset --hard`, `clean` ni `checkout --` sobre un checkout compartido.
- **Pruebas primero.** Escribe una prueba que falle, haz el arreglo y prueba también una entrada parecida que no deba cambiar. Retira temporalmente tu guarda para confirmar que la prueba la detecta. Cada fallo real corregido entra en `docs/CASOS.md`.
- **Reloj:** `build.ps1` corre `gradlew testDebugUnitTest assembleRelease`. Necesita Android Studio (`jbr`) y el SDK en `%LOCALAPPDATA%\Android\Sdk`. A 2026-12-14 esta PC no tiene ninguno de los dos.
- **iPhone:** las pruebas de `ios/Tests` y el IPA solo corren en CI, porque no hay Mac. Revisa el log y las capturas del artifact `screenshots`.
- **Cambios mínimos.** Reutiliza lo que ya existe (`WatchSnapshot`, `WatchActions`, `WidgetViews`, `BatteryRing`) antes de crear abstracciones nuevas.
- **Cambios en el protocolo reloj-iPhone:** deben convivir con la versión anterior del otro lado, o declarar la incompatibilidad y cómo actualizar las dos apps.
- **Herramientas:**
  - Context7 y `source-driven-development` para WidgetKit, AppIntents, CoreBluetooth, ActivityKit, Wear OS y Tiles.
  - `superpowers:systematic-debugging` para fallos de conexión.
  - `graphify` o `rg` para encontrar quién usa qué.
  - `/code-review` y `/security-review` antes de integrar.

## Coordinación entre Claude Code y Codex

- Una sesión coordina: reparte las tareas, mantiene `DONDE_QUEDAMOS.md` e integra.
- Cada agente escribe solo en su worktree y en los archivos que se le asignaron.
- Cada encargo dice la base, el objetivo, los archivos permitidos, lo prohibido (publicar, tocar otros worktrees, IDs, datos personales), la evidencia esperada y cuándo termina.
- Quien integra revisa el diff y las pruebas en su propia base. Un parche no está aplicado solo porque aparece en el informe de otro agente.

## Límites de plataforma conocidos

- iOS suspende la app. Con `bluetooth-central` la despierta un evento BLE, pero si el usuario cierra la app a mano deja de recibir datos. Así, los widgets pueden mostrar datos viejos indefinidamente: muestra siempre su antigüedad.
- WidgetKit da un presupuesto de entre 40 y 70 recargas al día, sin garantía.
- No se pueden responder grupos ni apps distintas de Mensajes, ni cambiar el Focus del iPhone. Tampoco hay presión ni fases de sueño, porque Samsung los reserva para su app. ECG, SpO2 y los demás sensores requieren Galaxios Health, que se compila aparte con el SDK de Samsung (`health/README.md`).
- Con un Apple ID gratis hay 3 apps y 10 App IDs, y cada firma dura 7 días. SideStore ocupa una plaza, y Galaxios con su widget usa dos IDs.
- Las llamadas del reloj a veces requieren tocar el reloj en Ajustes > Bluetooth del iPhone para reconectar.

## Relevo y cierre

Antes de terminar una sesión actualiza `DONDE_QUEDAMOS.md` con:

- la tarea y el resultado;
- el worktree, la rama, el commit de partida y el actual;
- las pruebas y su nivel de evidencia;
- lo que no se hizo;
- las autorizaciones pendientes;
- la siguiente acción y cómo verificarla.
