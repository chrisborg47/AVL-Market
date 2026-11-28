# AVL Market - Informe M08: Pruebas integrales, auditoría final y campaña de evidencias

**Estado final:** PASS técnico. La aceptación humana del estudiante (usabilidad de CP-19 y CP-23) queda **pendiente** y se detalla en la sección 15.

**Ejecución:** Claude Code (Opus 5.5). **Revisión y aprobación:** el estudiante.

## 1. Resumen ejecutivo

| Verificación | Resultado |
|---|---|
| Suite automatizada (Surefire, JDK 21.0.12.1) | **174 pruebas · 0 fallos · 0 errores · 0 omitidas** |
| Regresión gráfica de los 5 generadores (M07.1 a M07.5) | **135/135 PASS**, sin excepciones ni errores de CSS |
| Flujo comercial integral de 20 pasos con controles reales (`M08IntegrationEvidence`) | **31/31 PASS** |
| CP-21 con dos procesos JVM independientes (`M08Cp21Evidence`) | **5/5 PASS** |
| Total de comprobaciones gráficas en M08 | **171** (135 + 31 + 5); no se cuentan como pruebas de Surefire |
| Laboratorio | 12/12 escenarios · 288/288 comprobaciones internas |
| Arquitectura (CP-24) | 11 reglas automáticas PASS y revisión estática complementaria sin hallazgos |
| Defectos encontrados en M08 | 4 defectos de presentación a 1100×700, todos corregidos (sección 12) |

## 2. Línea base y respaldo

- **Al empezar:** último commit `7ee37dd`, M07.5 sin confirmar y 174 pruebas en verde.
- **Commit local de M07.5:** `0cc5788eb149cb0fdd456fe37f7d53eaf0ee6188`, «feat: implement isolated academic AVL testing laboratory». 32 archivos; se revisaron y no incluyen `target/` ni datos sensibles. Sin push.
- **Identificadores:** se releyó el Google Docs (en modo de solo lectura). Coinciden RF-01 a 12, RNF-01 a 08, RN-01 a 14, CA-01 a 20, CU-01 a 08, CP-01 a 24 y EST-01 a 08 con los usados en el código y en los informes.
- **Enunciado:** coincide con el PDF oficial de 3 páginas (pruebas obligatorias LL, RR, LR, RL, eliminación, validaciones y carga de 1.000).

## 3. Resultados de regresión

Registros en `docs/evidencias/m08-final/regresion/`. Las capturas de esta regresión se guardaron en `target/` para no sobrescribir las históricas.

| Ejecución | Resultado |
|---|---|
| `.\mvnw.cmd -v` | Maven 3.9.11 · Java 21.0.12.1 (la ruta personal se anonimizó en el registro) |
| `.\mvnw.cmd clean test` | 174 pruebas, BUILD SUCCESS |
| `M071ShellEvidence` | 24/24 PASS |
| `M072CrudEvidence` | 40/40 PASS |
| `M073TreeEvidence` | 27/27 PASS |
| `M074StatisticsEvidence` | 14/14 PASS |
| `M075LaboratoryEvidence` | 30/30 PASS |
| `.\mvnw.cmd javafx:run` | Ventana de 1456×939 y BUILD SUCCESS (E00) |

Los registros de los generadores se filtraron buscando `FAIL`, `CSS Error`, `Exception` y `WARNING:`: **0 coincidencias**. La regresión se repitió **después** de aplicar las correcciones de M08; los registros guardados corresponden a esa ejecución.

## 4. Prueba integral del flujo comercial (20 pasos)

Todas las acciones se hicieron con los controles reales. Los valores esperados se calcularon a mano y figuran en los comentarios de `M08IntegrationEvidence`.

| Paso | Acción | Esperado | Resultado |
|---|---|---|---|
| 1 | Abrir la aplicación | Dashboard vacío: 0 · ₡0.00 · altura 0 · 0 rotaciones · aviso de memoria | PASS (E01) |
| 2–3 | Registrar por formulario 2050, 2030, 2010, 2070, 2090, 2060, 2080 y 2040 | Rotaciones: LL (1) + RR (1) + RL (2) = **4** · raíz 2050 · altura 4 | PASS (E04) |
| 4–5 | Inventario | Inorden 2010, 2020, …, 2090 | PASS (E03) |
| 6–7 | Buscar 2060 y 2100 | Encontrado e inexistente | PASS (E07, E08) |
| 8–9 | Actualizar los 4 campos de 2060 | Código bloqueado; estructura idéntica | PASS (E09) |
| 10 | Registrar el duplicado 2050 | Rechazado sin sobrescribir | PASS (E06) |
| 11 | Datos inválidos | 4 errores por campo, sin cambios | PASS (E05) |
| 12 | Registrar 2020 con cantidad 0 | Agotado; sin rotaciones nuevas | PASS |
| 13 | Cancelar la eliminación de 2040 | Sin cambios | PASS (E10) |
| 14 | Confirmar la eliminación de 2070 (dos hijos) | El sucesor 2080 ocupa su lugar | PASS (E11) |
| 15 | Visualizador | 8 nodos y 7 conexiones · 2050 h=4 FB=+1 · 2010 h=2 FB=−1 · 2020 h=1 FB=0 | PASS (E12) |
| 16 | Recorridos | In 2010…2090 · Pre 2050, 2030, 2010, 2020, 2040, 2080, 2060, 2090 · Post 2020, 2010, 2040, 2030, 2060, 2090, 2080, 2050 | PASS (E13) |
| 17 | Verificación integral | Válido · 8 nodos · altura 4 | PASS (E14) |
| 18 | Dashboard y Estadísticas | 8 · 137 · 1 · **₡292,607.50** · 4 · 8 · Balanceado · 4 | PASS (E02, E15) |
| 19 | Laboratorio completo | 12/12 · 288/288 | PASS (E16–E23) |
| 20 | Aislamiento del inventario | Productos, estructura, rotaciones y EST-01..08 idénticos tras el laboratorio | PASS |

Cálculo del valor esperado: 50,000.00 + 34,887.50 + 70,020.00 + 19,800.00 + 27,000.00 + 65,700.00 + 25,200.00 + 0 = **292,607.50**. Unidades: 40 + 25 + 18 + 12 + 6 + 30 + 6 + 0 = **137**.

## 5. Procedimiento CP-21 (almacenamiento temporal)

Se ejecutó con **dos procesos JVM independientes**, orquestados desde PowerShell. No se reinició el servicio dentro de una misma sesión. Registro en `cp21-procedimiento.txt`.

| Fase | PID | Pasos | Resultado |
|---|---|---|---|
| Primera instancia | 29460 | Inventario vacío al iniciar → registro de 3030, 3020 y 3010 con el formulario → verificación (3 productos, raíz 3020, 1 rotación) → captura E24a → cierre de la ventana y del proceso | Código de salida 0; el proceso no estaba activo después de terminar |
| Segunda instancia (proceso nuevo) | 32620 | 0 productos · altura 0 · 0 nodos · 0 rotaciones · aviso «se pierden al cerrar» · árbol vacío | PASS (E24, E24b) |

**Veredicto CP-21: aprobado.** Nota: las instancias se iniciaron con la misma composición que usa la aplicación (`AvlMarketApp.createShell` y `createScene`) desde una clase de prueba. Además, E00 muestra un arranque real con `javafx:run` que también inicia vacío.

## 6. Revisión CP-19 (visualizador)

| Aspecto | Verificación automatizada | Evidencia |
|---|---|---|
| Correspondencia con el AVL real (código, h y FB de cada nodo) | `TreeLayoutTest` (snapshot recorrido de forma independiente), M07.3 *-FIEL, M08 P15 | E12 |
| Conexiones padre-hijo, lados izquierdo y derecho, sin superposición | `TreeLayoutTest`, M07.3 | E12, `../m07.3/` |
| Raíz diferenciada | Color azul; M07.3 ROT/DEL-ROOT | E12 |
| Inspector | M07.3 INSPECT y DYN-2 | `../m07.3/02-*` |
| Zoom y desplazamiento | M07.3 BIG-3/4/5 (100 % centrado, vista general) | `../m07.3/08*` |
| Recorridos | M07.3 TRAV-* y M08 P16 | E13 |
| Estado vacío | M07.3 EMPTY-1/2 y CP-21 fase 2 | E24b |
| Actualización tras modificaciones | M07.3 ROT, DYN-1, DEL-ROOT y M08 P14/P15 | E11, E12 |
| Tamaños | 3, 4, 8, 12, 13 y 1.000 nodos (M07.3, M08 y laboratorio) | Varias |

**Veredicto CP-19:** técnicamente aprobado. La **revisión humana de usabilidad está pendiente** (sección 15). Limitación ya documentada: 1.000 nodos ocupan unos 71.000 px de ancho, y el algoritmo no se rediseñó en M08.

## 7. Revisión CP-23 (ejecución y usabilidad)

| Aspecto | Resultado |
|---|---|
| Instrucciones del README | Se siguieron: `mvnw -v`, `mvnw clean test` y `mvnw javafx:run`; los tres funcionan |
| Java 21 | `mvnw -v` informa Java 21.0.12.1 |
| Navegación | 7 vistas con sidebar único (M07.1, 24/24) y auditoría M08 en las 7 vistas |
| Mensajes de error y campos obligatorios | E05, E06 y M07.2 CP-05 |
| Diálogos | Actualización (E09), confirmación (E10) y resumen del laboratorio (E23) |
| Estados vacíos | E01, E24 y E24b; Inventario y Árbol vacíos en M07.2 y M07.3 |
| 1440×900 / 1100×700 / maximizada | **Auditoría visual automática de las 7 vistas en los tres tamaños: sin textos recortados, botones fuera de la ventana ni imágenes deformadas** (tras las correcciones de la sección 12). La ventana se maximiza y se restaura (X02) |

**Veredicto CP-23:** técnicamente aprobado. La **aceptación humana está pendiente**.

## 8. Auditoría CP-24 (arquitectura)

- **`ArchitectureRulesTest`** (11 reglas, PASS):
  - Capas obligatorias.
  - Sin JavaFX ni coma flotante en `model`, `validation`, `structure`, `service` y `laboratory`.
  - Sin `TreeMap` ni `TreeSet`.
  - La interfaz no crea ni importa `AvlTree`.
  - Un único `AvlTree` comercial, más árboles del laboratorio solo en `ScenarioContext`.
  - El laboratorio no conoce el servicio comercial.
  - Sin persistencia.
  - Sin conversiones de importes a coma flotante en la interfaz.
  - `AvlNode` de paquete.
- **Revisión estática complementaria** (`cp24-revision-estatica.txt`):
  - 47 archivos de producción.
  - 0 estructuras ordenadas de biblioteca.
  - 0 dependencias de JavaFX y 0 usos de `double`/`float` en el núcleo.
  - Precio como `BigDecimal` y suma de unidades como `long`.
  - Exactamente 2 creaciones de `AvlTree`: la comercial y la del laboratorio.
  - 6 de 6 resultados públicos como `record` inmutables.
  - 0 API de persistencia, autenticación o red.

**Veredicto CP-24: aprobado.**

## 9. Matriz CP-01 a CP-24 (estado final)

Leyenda:

- **UC:** prueba unitaria.
- **IT:** prueba de integración (Surefire).
- **GI:** ejecución gráfica automatizada.
- **RE:** revisión estática.
- **HM:** revisión humana pendiente.

| CP | Escenario | Estado final | Evidencia |
|---|---|---|---|
| CP-01 | Registro válido | UC, IT y GI aprobados | E03, E04 |
| CP-02 | Duplicado | UC, IT y GI aprobados | E06 |
| CP-03 | Búsqueda | UC, IT y GI aprobados | E07, E08 |
| CP-04 | Actualización | UC, IT y GI aprobados | E09 |
| CP-05 | Datos inválidos | UC, IT y GI aprobados | E05 |
| CP-06 | Agotado | UC, IT y GI aprobados | E03 (2020) |
| CP-07 | Eliminar hoja | UC, IT y GI aprobados | `../m07.5/06` |
| CP-08 | Eliminar con un hijo | UC, IT y GI aprobados | `../m07.5/` DEL-ONE |
| CP-09 | Eliminar con dos hijos | UC, IT y GI aprobados | E11, E20 |
| CP-10 | Cancelar eliminación | GI aprobado | E10 |
| CP-11 | Eliminar inexistente | UC, IT y GI aprobados | `../m07.2/12`, laboratorio DEL-MISSING |
| CP-12 | LL | UC y GI aprobados | E16 |
| CP-13 | RR | UC y GI aprobados | E17 |
| CP-14 | LR | UC y GI aprobados | E18 |
| CP-15 | RL | UC y GI aprobados | E19 |
| CP-16 | Recorridos | UC, IT y GI aprobados | E13 |
| CP-17 | Verificación integral | UC (positiva y negativa) y GI aprobados | E14 |
| CP-18 | Estadísticas | UC, IT y GI aprobados | E02, E15 |
| CP-19 | Visualización | UC y GI aprobados; **HM pendiente** | E12 |
| CP-20 | Carga de 1.000 | UC, IT y GI aprobados | E22 |
| CP-21 | Almacenamiento temporal | **GI aprobado con reinicio real de proceso** | E24, E24a, E24b |
| CP-22 | Rebalanceo por eliminación | UC y GI aprobados | E21 |
| CP-23 | Ejecución y usabilidad | GI aprobado; **HM pendiente** | E00, X01, X02 |
| CP-24 | Arquitectura | RE aprobada | `cp24-revision-estatica.txt` |

## 10. Matriz de trazabilidad completa

Los vínculos entre RF, CU, CA y CP son los de la sección 10 del Google Docs; aquí se añaden la implementación y la evidencia.

### 10.1 Requerimientos funcionales

| ID | Descripción | Implementación (clase o componente) | Pruebas | Evidencia | Estado |
|---|---|---|---|---|---|
| RF-01 | Registrar productos | `RegisterView`, `ProductForm`, `InventoryService.register`, `AvlTree.insert` | `InventoryServiceTest`, `AvlTreeTest`, M07.2, M08 P02 | E04 | Aprobado |
| RF-02 | Buscar por código | `SearchView`, `InventoryService.findByCode`, `AvlTree.findByCode` | `InventoryServiceTest`, M07.2 CP-03, M08 P06–07 | E07, E08 | Aprobado |
| RF-03 | Eliminar con confirmación y rebalanceo | `ProductActions.confirmDelete`, `InventoryService.remove`, `AvlTree.remove`/`rebalance` | `AvlTreeDeletionScenariosTest`, M07.2, laboratorio | E10, E11, E20, E21 | Aprobado |
| RF-04 | Actualizar sin alterar la clave | `ProductActions.openUpdate`, `InventoryService.update`, `AvlTree.updateCommercial` | `InventoryServiceTest`, M07.2 CP-04, M08 P08 | E09 | Aprobado |
| RF-05 | Inventario ordenado | `InventoryView`, `InventoryService.productsInOrder` | M07.2 INV-03, M08 P04 | E03 | Aprobado |
| RF-06 | Visualizar nodos, conexiones y FB | `TreeVisualizerView`, `TreeLayout`, `TreeCanvas` | `TreeLayoutTest`, M07.3 | E12 | Aprobado (HM pendiente) |
| RF-07 | Verificar orden, alturas, unicidad y balance | `AvlTree.verifyIntegrity`, `IndependentVerifier`, botón «Verificar balance» | `AvlTreeIntegrityCorruptionTest`, M07.3 VERIFY | E14 | Aprobado |
| RF-08 | Estadísticas | `StatisticsService`, `InventoryStatistics`, `StatisticsView`, `DashboardView` | `StatisticsServiceTest`, M07.4, M08 P18 | E02, E15 | Aprobado |
| RF-09 | Tres recorridos | `AvlTree.inOrder`/`preOrder`/`postOrder`, `TraversalPlayer` | `AvlTreeTest`, `InventoryServiceTest`, `TraversalPlayerTest`, M07.3 | E13 | Aprobado |
| RF-10 | Validar entradas | `ProductValidator`, `Product`, `ProductForm` | `ProductValidator*Test`, M07.2 CP-05 | E05, E06 | Aprobado |
| RF-11 | Rebalanceo automático | `AvlTree.rebalance`, `rotateLeft`, `rotateRight` | `AvlTreeTest`, `AvlTreeBulkLoadTest`, laboratorio | E16–E22 | Aprobado |
| RF-12 | Informar resultados, errores e inexistencias | `Toasts` (barra de resultados), avisos y diálogos | M07.2 NOTIF-01/02, CP-11 | E05, E06, E08 | Aprobado |

### 10.2 Requerimientos no funcionales

| ID | Descripción | Implementación | Prueba o verificación | Estado |
|---|---|---|---|---|
| RNF-01 | O(log n) en búsqueda, inserción y eliminación | Recorrido de un solo camino; la verificación y el dibujo nunca se ejecutan dentro de las operaciones | Revisión de código (M06.3); cota de altura h < 1,4405·log₂(n+2) en `AvlTreeRandomizedOracleTest`; altura 10 con n = 1.000 | Aprobado (análisis y evidencia empírica de altura; no es una medición de tiempos) |
| RNF-02 | FB en [−1, +1] tras cada modificación | `AvlTree.rebalance` | Verificación después de cada modificación en las pruebas y el laboratorio | Aprobado |
| RNF-03 | Interfaz legible | Tema de la opción 2, barra de resultados y diseño adaptable | Auditoría visual automática en 3 tamaños | Aprobado técnico; HM pendiente |
| RNF-04 | Separación de capas | `model` / `validation` / `structure` / `service` / `laboratory` / `ui` | `ArchitectureRulesTest` | Aprobado |
| RNF-05 | AVL propio | `AvlTree`, `AvlNode` | Reglas sin `TreeMap`/`TreeSet` y revisión estática | Aprobado |
| RNF-06 | 1.000 códigos consecutivos | — | `AvlTreeBulkLoadTest`, `StatisticsServiceTest`, laboratorio | Aprobado |
| RNF-07 | Instrucciones de ejecución | README | Ejecutadas en M08 | Aprobado técnico; HM pendiente |
| RNF-08 | Rechazos y cancelaciones sin cambios | Validación previa, actualización atómica, confirmación | `InventoryServiceTest`, `StatisticsServiceTest`, M07.2, M07.4, M08 | Aprobado |

### 10.3 Reglas de negocio

| ID | Regla | Implementación | Verificación |
|---|---|---|---|
| RN-01 | Código único | `AvlTree.insert` devuelve `false`; `DuplicateProductException` | CP-02, E06 |
| RN-02 | Entero positivo | `ProductValidator.validateCode`/`parseCode` (dígitos ASCII, sin `+`) | `ProductValidator*Test` |
| RN-03 | Código inmutable | `record Product`; campo bloqueado; `update(code, …)` | `AvlTreeImmutabilityTest`, E09 |
| RN-04 | Nombre obligatorio | `validateName` | CP-05 |
| RN-05 | Categoría obligatoria | `validateCategory` | CP-05 |
| RN-06 | Precio positivo, máximo 2 decimales | `validatePrice`/`parsePrice` (sin notación científica ni `+`) | `ProductValidatorEdgeCaseTest` |
| RN-07 | Cantidad entera ≥ 0 | `validateQuantity`/`parseQuantity` | `ProductValidatorIntegerTextTest` |
| RN-08 | Cero significa agotado | `Product.isAgotado`, badge y fila resaltada | CP-06 |
| RN-09 | Eliminación con confirmación | `ProductActions.confirmDelete` | CP-10, E10 |
| RN-10 | No actualizar ni eliminar inexistentes | `ProductNotFoundException` | CP-11 |
| RN-11 | Datos en memoria | Sin persistencia (regla de arquitectura) | CP-21, E24 |
| RN-12 | Un nodo por producto | `AvlNode` contiene un `Product`; verificación de unicidad y conteo | CP-17 |
| RN-13 | Moneda CRC | `Formats.crc` (₡) y `BigDecimal` | E02, E15 |
| RN-14 | Una operación inválida no altera nada | Validación antes de mutar; actualización atómica | `invalidCommercialUpdatesLeaveNoPartialChanges`, CP-05 |

### 10.4 Criterios de aceptación

| CA | Criterio | CP | Estado |
|---|---|---|---|
| CA-01 | Registro recuperable | CP-01 | Aprobado |
| CA-02 | Duplicado rechazado | CP-02 | Aprobado |
| CA-03 | Búsqueda o aviso de inexistencia | CP-03 | Aprobado |
| CA-04 | Eliminación conserva el AVL | CP-07–09, 22 | Aprobado |
| CA-05 | Cancelar conserva | CP-10 | Aprobado |
| CA-06 | Actualizar conserva la clave | CP-04 | Aprobado |
| CA-07 | Inorden ascendente | CP-16 | Aprobado |
| CA-08 | Gráfico = árbol real | CP-19 | Aprobado técnico; HM pendiente |
| CA-09 | Verificación de todos los nodos | CP-17 | Aprobado |
| CA-10 | Estadísticas correctas | CP-18 | Aprobado |
| CA-11 | Tres recorridos | CP-16 | Aprobado |
| CA-12 | Inválidos rechazados | CP-05 | Aprobado |
| CA-13 | Cuatro rotaciones | CP-12–15 | Aprobado |
| CA-14 | Carga de 1.000 | CP-20 | Aprobado |
| CA-15 | Cantidad 0 identificada | CP-06 | Aprobado |
| CA-16 | Eliminación de hoja, un hijo y dos hijos | CP-07–09 | Aprobado |
| CA-17 | Reinicio vacío y aviso | CP-21 | Aprobado |
| CA-18 | Ejecución según instrucciones | CP-23 | Aprobado técnico; HM pendiente |
| CA-19 | AVL propio y arquitectura separada | CP-24 | Aprobado |
| CA-20 | Operaciones desde la interfaz gráfica | CP-01–11, 16–19 | Aprobado |

### 10.5 Casos de uso

| CU | Caso | Vista o componente | Evidencia |
|---|---|---|---|
| CU-01 | Registrar producto | `RegisterView` | E04, E05, E06 |
| CU-02 | Buscar producto | `SearchView` | E07, E08 |
| CU-03 | Eliminar producto | `ProductActions` (Inventario y Buscar) | E10, E11 |
| CU-04 | Actualizar producto | `ProductActions.openUpdate` | E09 |
| CU-05 | Consultar inventario ordenado | `InventoryView` | E03 |
| CU-06 | Visualizar árbol AVL | `TreeVisualizerView` | E12, E13 |
| CU-07 | Verificar balance e integridad | `TreeVisualizerView` y laboratorio | E14, E23 |
| CU-08 | Consultar estadísticas | `StatisticsView`, `DashboardView` | E02, E15 |

### 10.6 Estadísticas

| EST | Indicador | Fuente | Tipo | Verificación |
|---|---|---|---|---|
| EST-01 | Productos | `productsInOrder().size()` | `int` | `StatisticsServiceTest`, E15 |
| EST-02 | Unidades | Σ cantidad | **`long`** | Prueba con más de `Integer.MAX_VALUE` unidades |
| EST-03 | Agotados | Productos con cantidad 0 | `int` | E15 |
| EST-04 | Valor | Σ precio × cantidad | **`BigDecimal`** | Suma exacta 0.10 + 0.20 = 0.30; E15 = ₡292,607.50 |
| EST-05 | Altura | `AvlTree.height()` | `int` | 1.000 códigos dan altura 10 |
| EST-06 | Nodos | `nodeCount()` | `int` | E15 |
| EST-07 | Balance | `verifyIntegrity().balancesValid()` | `boolean` | E15 |
| EST-08 | Rotaciones | `rotationCount()`, acumulado | `long` | Se conservan tras vaciar el inventario |

## 11. Índice de evidencias

Ver `docs/evidencias/m08-final/INDEX.md`: 29 capturas finales (E00–E24b, X01, X02) y sus registros. Las evidencias históricas de M07.1 a M07.5 se conservan sin cambios.

## 12. Defectos detectados y correcciones

Todos se reprodujeron con la nueva auditoría visual automática de `M08IntegrationEvidence` en 1100×700. Esta auditoría revisa textos recortados (`Labeled` con «...» o «…»), botones fuera de la ventana e imágenes sin proporción en las 7 vistas, y antes no existía para todas.

| # | Defecto | Causa | Corrección mínima | Componente | Regresión |
|---|---|---|---|---|---|
| D1 | Inventario a 1100×700: subtítulo y contador recortados; Editar y Eliminar fuera de la parte visible (desplazamiento horizontal de la tabla) | La suma de los anchos mínimos de las columnas superaba el ancho disponible; las acciones de la cabecera se encogían | Mínimos por columna (95/85/95/95/90/80/200 = 740 px), relleno de celda de 8 px, subtítulo más corto y acciones de cabecera con `minWidth = USE_PREF_SIZE` | `InventoryView`, `Ui.pageHeader`, `theme.css` | VISUAL-1100x700 |
| D2 | Árbol AVL a 1100×700: título «Estructura del árbol» y «Zoom» recortados | La barra de zoom compartía una sola fila con el título | La barra pasa a un `FlowPane`, que coloca el zoom en una segunda línea | `TreeVisualizerView` | VISUAL-1100x700 |
| D3 | Estadísticas a 1100×700: subtítulo y etiqueta recortados | Textos demasiado largos para la cabecera | Textos más cortos y acciones con ancho preferido | `StatisticsView`, `Ui.pageHeader` | VISUAL-1100x700 |
| D4 | Laboratorio a 1100×700: título «Carga ascendente (1.000)» y «CP-20» recortados | La cabecera del escenario compartía fila con «Ejecutar prueba». Primero se pensó que era la lista; se diagnosticó midiendo el ancho real frente al preferido (182 de 202 px) | Cabecera en `FlowPane` (el botón pasa a la siguiente línea) y ancho mínimo de la lista | `LaboratoryView` | VISUAL-1100x700 |

No se añadieron pruebas de Surefire porque los defectos son de presentación. Su regresión son las comprobaciones VISUAL-* de `M08IntegrationEvidence`, que se mantienen.

Corrección documental: el registro `mvnw -v` contenía una ruta de usuario de Windows, que se anonimizó como `%USERPROFILE%`.

## 13. Justificación técnica

La versión consolidada está en `docs/ACADEMIC-SUMMARY.md`, sección 4.

## 14. Limitaciones

- Con 1.000 nodos, el dibujo ocupa unos 71.000 px de ancho: al 100 % solo se ve la raíz centrada y la vista general es una franja. Se documentó en M07.3 y no se rediseñó.
- A 1100×700, los nombres largos se acortan con «…» dentro de las celdas de la tabla de Inventario. El nombre completo se ve en Buscar y en Editar.
- Las pruebas gráficas necesitan un escritorio con JavaFX y no forman parte de `mvn test`.
- Las instancias de CP-21 se iniciaron desde una clase de prueba con la misma composición que la aplicación. El arranque mediante `javafx:run` se verificó por separado (E00).
- Los tiempos medidos dependen del equipo.

## 15. Revisiones humanas pendientes

**El estudiante todavía no las ha realizado.** Lista breve para la aceptación final:

1. Ejecutar `.\mvnw.cmd -v` y comprobar que indica Java 21.
2. Ejecutar `.\mvnw.cmd clean test` y comprobar 174 pruebas, 0 fallos.
3. Ejecutar `.\mvnw.cmd javafx:run`: la aplicación inicia en Dashboard vacío con el aviso de memoria.
4. Registrar 3 o 4 productos en desorden, incluido uno con cantidad 0, y revisar Inventario (orden y «Agotado»).
5. Intentar un duplicado y datos inválidos, y leer los mensajes de error.
6. Buscar, actualizar (con el código bloqueado), cancelar una eliminación y confirmar otra.
7. Revisar el Árbol AVL: legibilidad, zoom, clic en un nodo, recorridos paso a paso y «Verificar balance».
8. Revisar Dashboard y Estadísticas tras las operaciones.
9. Laboratorio: «Ejecutar todas» y revisar el resumen; luego volver a Inventario y comprobar que no cambió.
10. Reducir la ventana al mínimo, maximizarla y valorar la legibilidad.
11. Cerrar la aplicación, volver a abrirla y comprobar que el inventario está vacío.
12. Decidir si se aceptan las limitaciones de la sección 14.

## 16. Estado de Git al cierre de M08

- Último commit: `0cc5788eb149cb0fdd456fe37f7d53eaf0ee6188` (M07.5). Sin push.
- Sin confirmar:
  - Las correcciones D1–D4: `InventoryView`, `StatisticsView`, `TreeVisualizerView`, `LaboratoryView`, `Ui` y `theme.css`.
  - Los generadores `M08IntegrationEvidence` y `M08Cp21Evidence`.
  - Este informe, `docs/evidencias/m08-final/` y la documentación académica.
- La organización de commits, las etiquetas y la publicación se realizan en la fase POST-M08, autorizada por separado.
