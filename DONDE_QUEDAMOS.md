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
