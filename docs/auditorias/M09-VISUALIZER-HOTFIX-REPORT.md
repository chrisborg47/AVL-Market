# AVL Market - Informe M09: hotfix del visualizador AVL

**Estado:** PASS técnico; CP-19 y CP-23 continúan pendientes de repetición y aceptación manual del estudiante.

## Hallazgos y causa raíz

| Incidencia | Causa raíz | Clasificación | Corrección |
|---|---|---|---|
| BUG-M09-01: recorte vertical | El `ScrollPane` exterior de `TreeVisualizerView` tenía `fitToHeight(true)`, que comprimía el `VBox` de la página al viewport cuando la verificación y el inspector crecían. | Defecto de presentación real. | Se desactivó el ajuste vertical, se mantuvo el ajuste al ancho y se habilitó barra vertical según necesidad. |
| BUG-M09-02: arrastre del lienzo | `ScrollPane.pannable` no separaba de forma fiable clic y pan ni calculaba el exceso de contenido después de transformar el lienzo con escala. Para un árbol pequeño que cabe no existía área desplazable, comportamiento esperado. | Defecto real para contenido ampliado; comportamiento esperado sin desbordamiento. | Se implementó pan explícito solo con overflow, basado en límites escalados; un umbral evita arrastres accidentales y el clic de nodo se conserva. |
| Hallazgo durante la verificación | La fila de recorridos podía comprimir el texto al llegar al área inferior. | Regresión visual detectada por inspección de evidencia. | Los controles ahora usan `FlowPane` y se redistribuyen en líneas. |

## Archivos modificados

- `src/main/java/com/avlmarket/ui/tree/TreeCanvas.java`
- `src/main/java/com/avlmarket/ui/tree/TreeVisualizerView.java`
- `src/test/java/com/avlmarket/ui/evidence/M09VisualizerHotfixEvidence.java`
- `docs/acceptance/M09-MANUAL-ACCEPTANCE.md`
- `docs/evidencias/m09-hotfix/`

No se modificaron `AvlTree`, reglas de negocio ni dependencias.

## Comprobaciones reales

| Alcance | Resultado |
|---|---:|
| Surefire con JDK 21 | 174 pruebas, 0 fallos, 0 errores, 0 omitidas |
| Evidencia focalizada M09 | 6/6 PASS a 1100x700 |
| Regresión M07.3 | 27/27 PASS |
| Regresión M07.5 | 30/30 PASS |
| Regresión de integración M08 | 31/31 PASS |

Las tres regresiones gráficas son ejecuciones nuevas y acotadas a los generadores afectados; no se presentan como una nueva campaña completa de 171 comprobaciones.

## Evidencias

- `docs/evidencias/m09-hotfix/focused/01-tree-expanded-scroll-bottom-1100x700.png`: verificación, inspector y recorridos inferiores accesibles mediante scroll.
- `docs/evidencias/m09-hotfix/focused/02-tree-zoom-pan-1100x700.png`: lienzo ampliado con overflow y pan disponible.
- `docs/evidencias/m09-hotfix/INDEX.md`: índice de registros y capturas de regresión.

## Reaceptación manual requerida

El estudiante debe abrir la aplicación, repetir CP-19 y CP-23, comprobar específicamente el scroll con verificación e inspector expandidos y confirmar el comportamiento de zoom/pan. No se declara aprobación manual en este informe.

## Limitaciones

El visualizador de 1.000 nodos sigue pudiendo requerir un ancho aproximado de 71.000 px a escala real; la vista general y el pan permiten su exploración, pero no eliminan la limitación inherente de una representación completa.
