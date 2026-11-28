# AVL Market · Síntesis académica (lista para incorporar al documento)

> Esta síntesis resume los resultados técnicos verificados. No contiene reflexiones personales del estudiante. Las cifras proceden de los informes `docs/auditorias/M06.1` a `M08` y de las evidencias de `docs/evidencias/`.

## 1. Implementación final

Aplicación de escritorio en JavaFX (Java 21, Maven Wrapper 3.9.11, JavaFX 21.0.6) para gestionar el inventario de un supermercado. El índice principal es un **árbol AVL propio**, ordenado por código de producto. Ofrece registro, búsqueda, actualización y eliminación con confirmación, inventario ordenado, visualización del árbol, recorridos, verificación integral, ocho estadísticas y un laboratorio académico aislado. Los datos se guardan solo en memoria, con la moneda en CRC.

## 2. Arquitectura

| Capa | Responsabilidad |
|---|---|
| `model` | `Product`, un registro inmutable con precio en `BigDecimal` |
| `validation` | `ProductValidator` |
| `structure` | `AvlTree`, más snapshots y resultados de verificación inmutables |
| `service` | `InventoryService`, que contiene el único árbol comercial, y `StatisticsService` |
| `laboratory` | Escenarios sobre árboles aislados |
| `ui` | JavaFX: AppShell, vistas, visualizador y laboratorio |

Solo la capa `ui` depende de JavaFX. Once reglas automáticas de arquitectura verifican esta separación.

## 3. Funcionamiento del AVL

- **Altura:** la de un árbol vacío es 0 y la de una hoja es 1. Cada nodo guarda `h = 1 + max(h(izq), h(der))`, que se actualiza al regresar de la recursión y en cada rotación.
- **Factor de balance:** FB = h(izq) − h(der). Los valores válidos son −1, 0 y +1.
- **Detección y corrección:**
  - FB = +2 con FB(izq) ≥ 0: caso LL, rotación derecha.
  - FB = +2 con FB(izq) < 0: caso LR, rotación izquierda sobre el hijo y luego derecha.
  - Los casos RR y RL son simétricos.
  - Una rotación doble cuenta como dos rotaciones elementales.
- **Inserción y búsqueda:** recorren un único camino desde la raíz.
- **Eliminación:**
  - Una hoja se elimina directamente.
  - Un nodo con un solo hijo se sustituye por ese hijo.
  - Un nodo con dos hijos recibe el registro completo de su **sucesor inorden** (el mínimo del subárbol derecho), y después se elimina ese sucesor.
  - El rebalanceo puede propagarse hacia la raíz; se comprobó con dos rotaciones en niveles distintos.
- **Recorridos:**
  - Inorden: códigos en orden ascendente.
  - Preorden: raíz, izquierda, derecha.
  - Postorden: izquierda, derecha, raíz.
- **Verificación integral (O(n), solo lectura):** comprueba el orden global con límites, la unicidad, las alturas recalculadas frente a las almacenadas, los factores de balance y el conteo. Detecta corrupciones inyectadas en las pruebas, y el laboratorio añade un verificador independiente.

## 4. Justificación técnica

- **Por qué un AVL.** Un ABB sin rebalanceo degenera en una lista si los códigos llegan en orden. Con los códigos 1…1.000 su altura sería 1.000; el AVL mide **10** (resultado real).
- **Complejidad:**
  - Búsqueda, inserción, eliminación y actualización: O(log n), porque la altura del AVL es como máximo ≈ 1,44·log₂(n+2). Se verificó en 60.000 operaciones aleatorias.
  - Rotación: O(1).
  - Recorridos, snapshot, verificación y estadísticas: O(n).
- **Lo que no se afirma.** Una altura menor reduce el número de comparaciones en el peor caso, pero **no garantiza** una mejora proporcional del tiempo: los tiempos medidos dependen del equipo y no son garantías universales.
- **Carga masiva.** Con 1.000 códigos, en orden ascendente o descendente, se obtienen 1.000 nodos, altura 10, **990 rotaciones** y un inorden 1…1.000. La integridad se verificó después de cada inserción.
- **Independencia del laboratorio.** Cada escenario crea su propio árbol. Se demostró que el inventario comercial, sus recorridos, sus rotaciones y sus estadísticas no cambian.
- **Limitaciones:**
  - Almacenamiento solo en memoria (requisito).
  - Con 1.000 nodos el dibujo ocupa unos 71.000 px de ancho.
  - Los nombres largos se acortan en la tabla a 1100×700.
  - Las pruebas gráficas necesitan un escritorio.

## 5. Resultados de pruebas

| Tipo | Resultado |
|---|---|
| Surefire (unitarias, de integración y de arquitectura) | **174 · 0 fallos · 0 errores · 0 omitidas** |
| Comprobaciones gráficas M07.1 a M07.5 (regresión en M08) | 135/135 |
| Flujo integral M08 | 31/31 |
| CP-21 con dos procesos | 5/5 |
| Laboratorio | 12/12 escenarios · 288/288 comprobaciones |
| Evolución de la suite | 13 (M06.1) → 27 (M06.2) → 88 (M06.3) → 120/125 (M07.A) → 148 (M07.B) → 174 (M07.5 y M08) |

## 6. Estado de los casos académicos

- CP-01 a CP-24 aprobados técnicamente. El detalle está en `docs/auditorias/M08-FINAL-INTEGRATION-REPORT.md`, sección 9.
- CP-21 se verificó con un cierre y una reapertura reales del proceso.
- CP-19 y CP-23 fueron **aprobados manualmente por el estudiante** después del hotfix M09 del visualizador. Las incidencias de scroll vertical y arrastre se documentan en `docs/auditorias/M09-VISUALIZER-HOTFIX-REPORT.md`; no se registran observaciones individuales no proporcionadas.

## 7. Evidencias

Índice: `docs/evidencias/m08-final/INDEX.md`. Ejemplos:

- `docs/evidencias/m08-final/E12-visualizador-avl.png`
- `docs/evidencias/m08-final/E22-carga-1000.png`
- `docs/evidencias/m08-final/E23-resumen-laboratorio.png`
- `docs/evidencias/m08-final/E24-estado-vacio-despues-de-reiniciar.png`

## 8. Conclusiones técnicas

El AVL mantiene el orden y el balance independientemente del orden de registro. Todas las operaciones están disponibles desde la interfaz gráfica, las estadísticas usan aritmética exacta y el laboratorio reproduce los escenarios obligatorios del enunciado con resultados calculados.
