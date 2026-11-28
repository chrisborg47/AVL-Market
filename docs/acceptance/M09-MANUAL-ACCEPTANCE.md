# AVL Market - Aceptación manual M09

**Estado del documento:** PENDIENTE DE REEJECUCIÓN POR EL ESTUDIANTE. Este archivo no declara aceptación manual todavía.

## Hallazgos y hotfix M09

Durante la primera ejecución manual se identificaron dos incidencias de usabilidad en el visualizador: contenido inferior inaccesible al expandir la verificación y el inspector (BUG-M09-01), y navegación por arrastre poco fiable (BUG-M09-02). El núcleo AVL mantuvo los resultados correctos para 30, 20 y 10. El hotfix incorpora scroll vertical exterior y pan explícito condicionado a que el lienzo exceda su viewport.

La evidencia automatizada focalizada pasó 6/6 comprobaciones a 1100x700. Aun así, CP-19 y CP-23 siguen pendientes: el estudiante debe repetir los pasos de zoom, arrastre, scroll, inspector y recorridos con la aplicación real.

## Preparación

- Fecha real: **pendiente**.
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
| 1 | Abrir AVL Market | Inicia sin errores | Pendiente | PENDIENTE | |
| 2 | Pantalla inicial | Dashboard visible | Pendiente | PENDIENTE | |
| 3 | Inventario inicial | Vacío y con aviso de memoria temporal | Pendiente | PENDIENTE | |
| 4 | Navegar por siete vistas | Controles principales accesibles | Pendiente | PENDIENTE | |
| 5 | Registrar y buscar | Operaciones con controles reales | Pendiente | PENDIENTE | |
| 6 | Actualizar | Código bloqueado; datos comerciales actualizables | Pendiente | PENDIENTE | |
| 7 | Eliminar | Cancelar conserva; confirmar elimina | Pendiente | PENDIENTE | |
| 8 | Reducir a 1100×700 | Acciones, cabeceras, scroll del visualizador y barra de estado accesibles | Pendiente | PENDIENTE | Repetir tras BUG-M09-01. |
| 9 | Maximizar y restaurar | AppShell permanece estable | Pendiente | PENDIENTE | |

## CP-19 - Visualizador AVL

Partir de inventario vacío y registrar, por formulario, los códigos **30, 20 y 10**.

| # | Comprobación manual | Esperado | Observado | Estado | Observaciones/evidencia |
|---:|---|---|---|---|---|
| 1 | Estructura | Raíz 20; hijos 10 y 30 | Pendiente | PENDIENTE | |
| 2 | Métricas | Altura 2 y tres nodos | Pendiente | PENDIENTE | |
| 3 | Factores | FB 0 en los tres nodos | Pendiente | PENDIENTE | |
| 4 | Zoom y desplazamiento | A 100 % el árbol pequeño no fuerza pan; al ampliar, arrastre horizontal/vertical funciona y no selecciona accidentalmente | Pendiente | PENDIENTE | Repetir tras BUG-M09-02. |
| 5 | Inspector | Selecciona y muestra el nodo correcto | Pendiente | PENDIENTE | |
| 6 | Recorridos | Inorden 10,20,30; preorden 20,10,30; postorden 10,30,20 | Pendiente | PENDIENTE | |
| 7 | Verificación | Reporta AVL válido | Pendiente | PENDIENTE | |
| 8 | Usabilidad | Verificación, inspector y recorridos accesibles mediante scroll vertical sin ocultar encabezado, sidebar ni estado | Pendiente | PENDIENTE | Repetir tras BUG-M09-01. |

## Laboratorio complementario

Ejecutar los doce escenarios y confirmar que el inventario comercial registrado antes de abrir el laboratorio conserva productos, estructura, rotaciones y estadísticas. Resultado: **PENDIENTE DE ACEPTACIÓN HUMANA**.

## Cierre de aceptación

El estudiante debe completar resultados observados, adjuntar evidencia propia si la considera necesaria y confirmar explícitamente CP-19 y CP-23. Si aparece un problema, registrar el paso, resultado real y captura antes de solicitar cambios de código.
