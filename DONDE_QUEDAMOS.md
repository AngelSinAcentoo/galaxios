# Dónde quedamos

## 2026-12-14

**Estado.** Se hizo el fork de sherifrahim/galaxios en `be932f9` (v1.5.0). Se agregaron `AGENTS.md`, `CLAUDE.md`, `docs/CASOS.md` y este archivo en la rama `docs/agents-md`.

**Tareas en curso**

| Tarea | Responsable | Rama y worktree | Evidencia |
|---|---|---|---|
| Interfaz de iPhone en español (String Catalogs) | Codex | `i18n/es-ios` · `..\galaxios-worktrees\i18n-es-ios` | solo escrito, pendiente de CI |
| Widget de estado del reloj (prioridad 3) | Claude | `feat/widget-estado` · `..\galaxios-worktrees\widget-estado` | solo escrito, pendiente de CI |

**Pendiente del propietario**

- Fase 0: instalar Galaxios 1.5.0 desde los releases en el Watch8 y el iPhone 17. Compararlo con Bridge entre 24 y 72 horas: desconexiones, llamadas, notificaciones, batería y si los widgets siguen funcionando después de renovar la firma.
- Instalar Android Studio, o JDK 17 con el Android SDK y adb, para compilar y probar la app del reloj en esta PC.
- Autorizar el push de las ramas al fork y habilitar GitHub Actions en el fork. Sin CI no se verifica nada de `ios/`.

**Siguiente acción.** Cuando haya autorización, hacer push de las ramas y revisar la corrida de `ios.yml` y sus capturas.

### Prioridad 4 · Buscar reloj y No molestar

- Worktree `..\galaxios-worktrees\controles`, rama `feat/controles`. Base `1cab44f` de `integracion`. Commit actual `feat/controles` (`git log -1 --oneline feat/controles`).
- Se revisó Buscar reloj y se agregó No molestar en iOS 18 o superior. El control lee `dnd.json` del App Group, con la hora del reporte, y comprueba la conexión con `WatchSnapshot`. Atajos y Enfoque conservan su envío diferido.
- Evidencia **solo escrito**. Se comprobó localmente el catálogo de 11 frases en inglés, español y español de México. Las cinco pruebas de `WatchControlTests` requieren CI. Sin cambios en Kotlin ni pruebas del reloj. Sin publicación.
- Pendiente de autorización para subir la rama y revisar `ios.yml` y sus capturas. En el Watch8 y el iPhone 17, probar ambos sentidos del interruptor, cambiar el filtro desde el reloj, revocar el permiso y desconectar. Comprobar que al volver el enlace no se aplique una orden fallida del control.
- Comprobar el sonido y la vibración de Buscar reloj en el Watch8. No hay acuse del sonido. Para No molestar se esperan hasta 8 s por el enlace y el estado inicial y 2 s por el reporte posterior. El protocolo no identifica cada orden.
