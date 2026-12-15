# Casos que no se deshacen

Fallos reales que ya se corrigieron. Antes de cambiar el área de un caso, lee su regla y corre la prueba que lo protege.

Formato de cada caso:

```text
## §N · Título corto
- Fecha:
- Dispositivo y versión: Watch8 / Wear OS ..., iPhone 17 / iOS ..., versión de la app
- Síntoma: lo que vio el usuario
- Causa: la primera etapa donde el dato cambió o se perdió
- Regla: lo que debe seguir siendo cierto
- Prueba: archivo y nombre de la prueba
- Evidencia: verificado en dispositivo / verificado en CI / solo escrito
```

## §1 · Mostrar No molestar antes de que responda el reloj

- Fecha: 2026-12-14.
- Dispositivo y versión: revisión de código de Galaxios 1.5.0 para Watch8 e iPhone 17, sin prueba física.
- Síntoma: el interruptor de la app podía mostrar el valor pedido aunque el reloj no hubiera aplicado el cambio.
- Causa: `Companion.setDoNotDisturb` cambiaba el valor al encolar el mensaje en `WatchLink.send`. El reloj puede rechazarlo por falta de permiso.
- Regla: mostrar el valor de `state.dnd`. El control de iOS exige un reporte posterior al envío con permiso y valor coincidente. Si falta el estado, no asumir que está desactivado.
- Prueba: `ios/Tests/WatchControlTests.swift`, `testConfirmationRequiresANewMatchingReportWithPermission` y `testMissingDisconnectedOrStaleWatchIsNotOff`.
- Evidencia: solo escrito.
