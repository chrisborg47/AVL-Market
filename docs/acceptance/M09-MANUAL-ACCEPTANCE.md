# AVL Market - Aceptación manual M09

**Estado del documento:** ACEPTACIÓN MANUAL CONFIRMADA POR EL ESTUDIANTE.

## Hallazgos y hotfix M09

Durante la primera ejecución manual se identificaron dos incidencias de usabilidad en el visualizador: contenido inferior inaccesible al expandir la verificación y el inspector (BUG-M09-01), y navegación por arrastre poco fiable (BUG-M09-02). El núcleo AVL mantuvo los resultados correctos para 30, 20 y 10. El hotfix incorpora scroll vertical exterior y pan explícito condicionado a que el lienzo exceda su viewport.

La evidencia automatizada focalizada pasó 6/6 comprobaciones a 1100x700. El estudiante confirmó posteriormente la repetición satisfactoria de CP-19 y CP-23 y que ambos defectos quedaron resueltos. Esta confirmación es general; no se agregan observaciones individuales ni capturas no entregadas.

## Preparación

- Fecha real: **confirmada por el estudiante; sin fecha/hora individual proporcionada**.
- Responsable de la ejecución: **estudiante**.
- Versión a probar: `v0.9.0-rc` (`d1120fea67003c1a05119aa99d6ca35beef0430c`).
- JDK requerido: 21.0.12.1.

En PowerShell, solo si el Java global no es 21:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.12.1"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd javafx:run
```

## CP-23 - Ejecución y usabilidad

| # | Comprobación manual | Esperado | Observado | Estado | Observaciones/evidencia |
|---:|---|---|---|---|---|
| 1–9 | Bloque CP-23 completo | Comprobaciones descritas en esta tabla | Confirmación general satisfactoria | APROBADO MANUALMENTE | El estudiante confirmó la repetición; no se fabrican observaciones por paso. |

## CP-19 - Visualizador AVL

Partir de inventario vacío y registrar, por formulario, los códigos **30, 20 y 10**.

| # | Comprobación manual | Esperado | Observado | Estado | Observaciones/evidencia |
|---:|---|---|---|---|---|
| 1–8 | Bloque CP-19 completo | Comprobaciones descritas en esta tabla | Confirmación general satisfactoria | APROBADO MANUALMENTE | Incluye la revalidación de BUG-M09-01 y BUG-M09-02; no se fabrican observaciones por paso. |

## Laboratorio complementario

Ejecutar los doce escenarios y confirmar que el inventario comercial registrado antes de abrir el laboratorio conserva productos, estructura, rotaciones y estadísticas. Resultado técnico conservado: **12/12 escenarios y 288/288 comprobaciones**. No se registra una confirmación manual independiente adicional para este bloque.

## Cierre de aceptación

El estudiante confirmó explícitamente CP-19 y CP-23 después del hotfix. La aceptación corresponde a la aplicación real; no sustituye las evidencias automatizadas ni habilita todavía v1.0.0 o el ZIP definitivo.
