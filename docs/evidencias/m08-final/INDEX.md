# AVL Market · Índice de evidencias finales (M08)

Todas las capturas de esta carpeta son **finales**: proceden de ejecuciones reales de la versión actual de la aplicación JavaFX, sobre el código de M08 (commit de evidencias de M08). Las capturas **históricas** de cada milestone se conservan sin modificar en `../m07.1/` a `../m07.5/`.

**Métodos de captura:**

- **SNAP.** `Scene.snapshot` de la escena JavaFX renderizada, a 1440×900 salvo que se indique otro tamaño. La genera la clase de prueba `M08IntegrationEvidence` (o `M08Cp21Evidence` para CP-21), que maneja la aplicación con sus propios controles: campos de texto, botones, diálogos y selectores.
- **WIN.** Captura de la ventana real de Windows (`PrintWindow`), lanzada con `.\mvnw.cmd javafx:run`.

**Estado:** PASS significa que el generador comparó el valor mostrado con el esperado y coincidieron. Los registros completos están en `verificacion-m08-integral.txt` (31/31 PASS), en `cp21-procedimiento.txt` y en `regresion/`.

**Datos de prueba.** Existen solo en la ejecución del generador; la aplicación entregada inicia vacía. Inventario del flujo integral: 2050, 2030, 2010, 2070, 2090, 2060, 2080, 2040 registrados por formulario, en ese orden, y después 2020, con cantidad 0.

| ID | Archivo | Descripción | Escenario y datos | Esperado (calculado a mano) | Obtenido | Casos | Método | Estado |
|---|---|---|---|---|---|---|---|---|
| E00 | `E00-ventana-javafx-run.png` | Ventana real | `.\mvnw.cmd javafx:run` | Ventana de 1456×939 en Dashboard vacío, sin errores | Igual; BUILD SUCCESS al cerrar | CP-23, CA-18 | WIN | PASS |
| E01 | `E01-dashboard-vacio.png` | Dashboard vacío | Arranque | 0 productos · ₡0.00 · altura 0 · 0 rotaciones · aviso de memoria | Igual | CP-21, CA-17, EST-01–08 | SNAP | PASS |
| E02 | `E02-dashboard-con-productos.png` | Dashboard con productos | Tras el flujo completo | 8 productos · ₡292,607.50 · altura 4 · Balanceado · 137 unidades · 1 agotado · 4 rotaciones · raíz 2050 | Igual | CP-18, CA-10 | SNAP | PASS |
| E03 | `E03-inventario-ordenado.png` | Inventario ordenado | 9 productos registrados fuera de orden | Tabla 2010, 2020, …, 2090 (inorden) · «9 productos» | Igual | CP-01, CP-16, CA-07 | SNAP | PASS |
| E04 | `E04-registro-valido.png` | Registro válido | Producto 2040 | Aviso «Producto registrado» con 2040 | Igual | CP-01, CA-01 | SNAP | PASS |
| E05 | `E05-validacion-invalida.png` | Validación inválida | Código «20a0», nombre vacío, precio «1E+3», cantidad «-2» | 4 errores por campo; inventario sin cambios | Igual | CP-05, CA-12, RN-14 | SNAP | PASS |
| E06 | `E06-codigo-duplicado.png` | Código duplicado | Intento de registrar 2050 | Rechazado; el 2050 original («Arroz blanco 1 kg») no cambia | Igual | CP-02, CA-02, RN-01 | SNAP | PASS |
| E07 | `E07-busqueda-exitosa.png` | Búsqueda exitosa | Código 2060 | «Queso fresco 500 g» | Igual | CP-03, CA-03 | SNAP | PASS |
| E08 | `E08-busqueda-inexistente.png` | Búsqueda inexistente | Código 2100 | Aviso de inexistencia | Igual | CP-03, CA-03 | SNAP | PASS |
| E09 | `E09-actualizacion-codigo-bloqueado.png` | Actualización | 2060 → «Queso semiduro 1 kg» · Quesos · 4500.00 · 6 | Código 2060 bloqueado; estructura del AVL idéntica | Igual | CP-04, CA-06, RN-03 | SNAP | PASS |
| E10 | `E10-confirmacion-eliminacion.png` | Confirmación de eliminación | Eliminar 2040 → Cancelar | Diálogo con código y nombre; al cancelar, 2040 sigue presente | Igual | CP-10, CA-05, RN-09 | SNAP | PASS |
| E11 | `E11-inventario-despues-de-eliminar.png` | Inventario tras eliminar | Eliminar 2070 (dos hijos) → Confirmar | Sucesor 2080 en su lugar · 8 productos · 4 rotaciones | Igual | CP-09, CA-04, CA-16 | SNAP | PASS |
| E12 | `E12-visualizador-avl.png` | Visualizador AVL | Árbol final | 8 nodos · 7 conexiones · raíz 2050 (h=4, FB=+1) · 2010 (h=2, FB=−1) · 2020 (h=1, FB=0) | Igual | CP-19, CA-08 | SNAP | PASS |
| E13 | `E13-recorridos.png` | Recorridos | Paso 5 de 8 en inorden | In 2010…2090 · Pre 2050, 2030, 2010, 2020, 2040, 2080, 2060, 2090 · Post 2020, 2010, 2040, 2030, 2060, 2090, 2080, 2050 | Igual | CP-16, CA-11 | SNAP | PASS |
| E14 | `E14-verificacion-integral.png` | Verificación integral | «Verificar balance» | AVL válido · recalculado: 8 nodos, altura 4 | Igual | CP-17, CA-09 | SNAP | PASS |
| E15 | `E15-estadisticas.png` | Estadísticas | Tras el flujo | EST-01..08 = 8 · 137 · 1 · ₡292,607.50 · 4 · 8 · Balanceado · 4 | Igual | CP-18, CA-10 | SNAP | PASS |
| E16 | `E16-rotacion-ll.png` | Rotación LL | Laboratorio, 30, 20, 10 | PASS · 1 rotación | Igual | CP-12, CA-13 | SNAP | PASS |
| E17 | `E17-rotacion-rr.png` | Rotación RR | 10, 20, 30 | PASS · 1 rotación | Igual | CP-13, CA-13 | SNAP | PASS |
| E18 | `E18-rotacion-lr.png` | Rotación LR | 30, 10, 20 | PASS · 2 rotaciones | Igual | CP-14, CA-13 | SNAP | PASS |
| E19 | `E19-rotacion-rl.png` | Rotación RL | 10, 30, 20 | PASS · 2 rotaciones | Igual | CP-15, CA-13 | SNAP | PASS |
| E20 | `E20-eliminacion-dos-hijos.png` | Eliminación con dos hijos | 20, 10, 30, 25, 40 · −20 | PASS · sucesor 25 · 0 rotaciones | Igual | CP-09, CA-16 | SNAP | PASS |
| E21 | `E21-rebalanceo-eliminacion.png` | Rebalanceo por eliminación | 30, 20, 40, 10, 25 · −40 | PASS · 1 rotación | Igual | CP-22, CA-04 | SNAP | PASS |
| E22 | `E22-carga-1000.png` | Carga de 1.000 códigos | 1…1.000 | PASS · 1.000 nodos · altura 10 · 990 rotaciones | Igual | CP-20, CA-14, RNF-06 | SNAP | PASS |
| E23 | `E23-resumen-laboratorio.png` | Resumen del laboratorio | «Ejecutar todas» | 12 de 12 escenarios PASS · 288 de 288 comprobaciones | Igual | CP-12–15, 20, 22 | SNAP | PASS |
| E24 | `E24-estado-vacio-despues-de-reiniciar.png` | Estado vacío tras reiniciar | **Segundo proceso JVM** después de cerrar el primero | 0 productos · altura 0 · 0 nodos · 0 rotaciones · aviso de memoria | Igual | CP-21, CA-17, RN-11 | SNAP | PASS |
| E24a | `E24a-cp21-antes-de-cerrar.png` | CP-21 antes del cierre | Primer proceso: 3030, 3020, 3010 por formulario | 3 productos · raíz 3020 · 1 rotación | Igual | CP-21 | SNAP | PASS |
| E24b | `E24b-cp21-arbol-vacio-tras-reinicio.png` | CP-21 árbol vacío | Segundo proceso, vista Árbol | Estado vacío · 0 nodos · altura 0 · 0 rotaciones | Igual | CP-21, CP-19 | SNAP | PASS |
| X01 | `X01-inventario-1100x700.png` | Tamaño mínimo | Inventario a 1100×700 | Sin textos recortados en la interfaz ni botones fuera de la ventana. En celdas de tabla estrechas los nombres largos se acortan con «…»; es una limitación documentada | Igual | CP-23 | SNAP | PASS |
| X02 | `X02-dashboard-maximizada.png` | Ventana maximizada | `setMaximized(true)` y después restaurar | AppShell estable; auditoría visual sin problemas | Igual | CP-23 | SNAP | PASS |

**Registros:**

| Archivo | Contenido |
|---|---|
| `verificacion-m08-integral.txt` | 31 comprobaciones del flujo integral (P01–P20), laboratorio, aislamiento, auditoría visual (1440×900, 1100×700, maximizada) y ventana |
| `cp21-procedimiento.txt`, `cp21-fase-1.txt`, `cp21-fase-2.txt` | Procedimiento CP-21 con PID, código de salida y estado de cada proceso |
| `cp24-revision-estatica.txt` | Revisión estática complementaria de CP-24 |
| `regresion/` | Regresión final: `mvnw -v`, resumen de Surefire (174/174) y registros de los 5 generadores (24 + 40 + 27 + 14 + 30) ejecutados sobre el código de M08, con las capturas en `target/` |
